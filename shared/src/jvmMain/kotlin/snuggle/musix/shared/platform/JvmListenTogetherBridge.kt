package snuggle.musix.shared.platform

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.*
import snuggle.musix.shared.model.*
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.WebSocket
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.concurrent.CompletionStage
import java.util.zip.GZIPInputStream

class JvmListenTogetherBridge : SnuggleListenTogetherBridge {
  companion object {
    private const val SERVER_JSON_URL =
      "https://raw.githubusercontent.com/EchoMusicApp/Echo-Music/refs/heads/main/app/server.json"
    private val DEFAULT_SERVERS = listOf(
      SnuggleListenTogetherServer("Hugging Face Sync", "wss://devilmi-vivi-music-listen-together.hf.space", "Global"),
      SnuggleListenTogetherServer("Metrolist Server", "wss://metroserverx.meowery.eu/ws", "Poland"),
    )
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val json = Json { ignoreUnknownKeys = true; isLenient = true }
  private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

  private val _state = MutableStateFlow(
    SnuggleListenTogetherState(
      serverUrl = DEFAULT_SERVERS.first().url,
      availableServers = DEFAULT_SERVERS,
      statusMessage = "Ready — create or join a room",
    ),
  )
  override val state: StateFlow<SnuggleListenTogetherState> = _state.asStateFlow()

  private var webSocket: WebSocket? = null
  private var pingJob: Job? = null
  private var reconnectJob: Job? = null
  private var sessionToken: String? = null
  private var pendingAction: (() -> Unit)? = null
  private var lastAuthAction: Pair<String, JsonObject?>? = null
  private var retriedWithProto = false
  private var onPlaybackEvent: ((String, SnuggleTrack?, Long, Boolean) -> Unit)? = null
  private var useProtobuf = false
  private val binaryAccumulator = ByteArrayOutputStream()
  private val textAccumulator = StringBuilder()

  init {
    refreshServers()
  }

  override fun refreshServers() {
    scope.launch {
      val fetched = runCatching {
        val req = HttpRequest.newBuilder(URI(SERVER_JSON_URL)).timeout(Duration.ofSeconds(8)).GET().build()
        val resp = http.send(req, HttpResponse.BodyHandlers.ofString())
        if (resp.statusCode() in 200..299) {
          val obj = json.parseToJsonElement(resp.body()).jsonObject
          val name = obj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "Hugging Face Sync"
          val url = obj["serverUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: DEFAULT_SERVERS.first().url
          val region = obj["region"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "Global"
          SnuggleListenTogetherServer(name, url, region)
        } else null
      }.getOrNull()
      val list = buildList {
        if (fetched != null) add(fetched)
        DEFAULT_SERVERS.forEach { d -> if (none { it.url == d.url }) add(d) }
      }
      _state.update {
        it.copy(
          availableServers = list,
          serverUrl = if (it.roomCode.isBlank() && fetched != null) fetched.url else it.serverUrl,
        )
      }
    }
  }

  override fun setServerUrl(url: String) {
    if (url.isBlank()) return
    _state.update { it.copy(serverUrl = url.trim()) }
  }

  override fun createRoom(username: String) {
    val cleanUser = username.trim().ifBlank { "Snuggle Desktop" }
    sessionToken = null
    useProtobuf = _state.value.serverUrl.contains("metroserverx", ignoreCase = true)
    retriedWithProto = false
    val payload = buildJsonObject { put("username", cleanUser) }
    lastAuthAction = "create_room" to payload
    pendingAction = {
      _state.update { it.copy(statusMessage = "Creating room...") }
      sendMessage("create_room", payload)
    }
    connect()
  }

  override fun joinRoom(roomCode: String, username: String) {
    val cleanCode = roomCode.trim().uppercase()
    if (cleanCode.isBlank()) {
      _state.update { it.copy(errorMessage = "Enter a valid room code") }
      return
    }
    val cleanUser = username.trim().ifBlank { "Snuggle Desktop" }
    sessionToken = null
    useProtobuf = _state.value.serverUrl.contains("metroserverx", ignoreCase = true)
    retriedWithProto = false
    val payload = buildJsonObject {
      put("room_code", cleanCode)
      put("username", cleanUser)
    }
    lastAuthAction = "join_room" to payload
    pendingAction = {
      _state.update { it.copy(statusMessage = "Joining room $cleanCode (waiting for host approval)...") }
      sendMessage("join_room", payload)
    }
    connect()
  }

  override fun approveJoin(userId: String) {
    sendMessage("approve_join", buildJsonObject { put("user_id", userId) })
    _state.update { st -> st.copy(pendingJoinRequests = st.pendingJoinRequests.filterNot { it.userId == userId }) }
  }

  override fun rejectJoin(userId: String, reason: String) {
    sendMessage("reject_join", buildJsonObject { put("user_id", userId); put("reason", reason) })
    _state.update { st -> st.copy(pendingJoinRequests = st.pendingJoinRequests.filterNot { it.userId == userId }) }
  }

  override fun leaveRoom() {
    if (webSocket != null && _state.value.roomCode.isNotBlank()) {
      runCatching { sendMessage("leave_room", null) }
    }
    cleanupConnection("Left room")
  }

  override fun requestSync() {
    if (_state.value.roomCode.isBlank()) return
    sendMessage("request_sync", null)
  }

  override fun sendPlaybackAction(action: String, track: SnuggleTrack?, positionMs: Long) {
    if (_state.value.roomCode.isBlank() || webSocket == null) return
    val payload = buildJsonObject {
      put("action", action)
      if (track != null) {
        put("track_id", track.id)
        putJsonObject("track_info") {
          put("id", track.id)
          put("title", track.title)
          put("artist", track.artist)
          track.album?.let { put("album", it) }
          put("duration", (track.durationSec ?: 0) * 1000L)
          track.thumbnailUrl?.let { put("thumbnail", it) }
        }
      }
      put("position", positionMs.coerceAtLeast(0L))
    }
    sendMessage("playback_action", payload)
  }

  override fun setOnRemotePlaybackEvent(
    listener: (action: String, track: SnuggleTrack?, positionMs: Long, isPlaying: Boolean) -> Unit,
  ) {
    onPlaybackEvent = listener
  }

  private fun connect() {
    val targetUrl = _state.value.serverUrl
    runCatching { webSocket?.abort() }
    webSocket = null
    pingJob?.cancel()
    synchronized(this) {
      textAccumulator.clear()
      binaryAccumulator.reset()
    }
    _state.update { it.copy(connectionState = "CONNECTING", errorMessage = null, statusMessage = "Connecting to $targetUrl...") }

    scope.launch {
      runCatching {
        http.newWebSocketBuilder()
          .connectTimeout(Duration.ofSeconds(15))
          .buildAsync(URI(targetUrl), object : WebSocket.Listener {
            override fun onOpen(ws: WebSocket) {
              webSocket = ws
              _state.update { it.copy(connectionState = "CONNECTED", errorMessage = null) }
              startHeartbeat()
              val tok = sessionToken
              if (!tok.isNullOrBlank()) {
                sendMessage("reconnect", buildJsonObject { put("session_token", tok) })
              } else {
                pendingAction?.invoke()
                pendingAction = null
              }
              ws.request(1)
            }

            override fun onText(ws: WebSocket, data: CharSequence, last: Boolean): CompletionStage<*>? {
              val full: String? = synchronized(this@JvmListenTogetherBridge) {
                textAccumulator.append(data)
                if (last) textAccumulator.toString().also { textAccumulator.clear() } else null
              }
              if (full != null) handleIncomingBytes(full.toByteArray(StandardCharsets.UTF_8))
              ws.request(1)
              return null
            }

            override fun onBinary(ws: WebSocket, data: ByteBuffer, last: Boolean): CompletionStage<*>? {
              val arr = ByteArray(data.remaining())
              data.get(arr)
              val full: ByteArray? = synchronized(this@JvmListenTogetherBridge) {
                binaryAccumulator.write(arr)
                if (last) binaryAccumulator.toByteArray().also { binaryAccumulator.reset() } else null
              }
              if (full != null) handleIncomingBytes(full)
              ws.request(1)
              return null
            }

            override fun onClose(ws: WebSocket, statusCode: Int, reason: String?): CompletionStage<*>? {
              handleDisconnect(reason ?: "Closed ($statusCode)")
              return null
            }

            override fun onError(ws: WebSocket, error: Throwable) {
              handleDisconnect(error.message ?: "WebSocket connection failed")
            }
          }).join()
      }.onFailure { err ->
        _state.update {
          it.copy(
            connectionState = "ERROR",
            errorMessage = "Could not connect to server: ${err.message}",
            statusMessage = "Connection failed",
          )
        }
      }
    }
  }

  private fun startHeartbeat() {
    pingJob?.cancel()
    pingJob = scope.launch {
      while (isActive && webSocket != null) {
        delay(20_000)
        runCatching { sendMessage("ping", null) }
      }
    }
  }

  private fun handleDisconnect(reason: String) {
    pingJob?.cancel()
    webSocket = null
    val tok = sessionToken
    if (!tok.isNullOrBlank() && _state.value.roomCode.isNotBlank()) {
      _state.update { it.copy(connectionState = "RECONNECTING", statusMessage = "Reconnecting ($reason)...") }
      reconnectJob?.cancel()
      reconnectJob = scope.launch {
        delay(2500)
        connect()
      }
    } else {
      _state.update { it.copy(connectionState = "DISCONNECTED", statusMessage = reason) }
    }
  }

  private fun cleanupConnection(status: String) {
    reconnectJob?.cancel()
    pingJob?.cancel()
    sessionToken = null
    pendingAction = null
    runCatching { webSocket?.sendClose(WebSocket.NORMAL_CLOSURE, "bye") }
    webSocket = null
    _state.update {
      SnuggleListenTogetherState(
        connectionState = "DISCONNECTED",
        serverUrl = it.serverUrl,
        availableServers = it.availableServers,
        statusMessage = status,
      )
    }
  }

  private fun sendMessage(type: String, payload: JsonObject?) {
    val ws = webSocket ?: return
    if (useProtobuf) {
      val payloadBytes = encodeProtoPayload(type, payload)
      val envBytes = encodeProtoEnvelope(type, payloadBytes)
      ws.sendBinary(ByteBuffer.wrap(envBytes), true)
      return
    }
    val msg = buildJsonObject {
      put("type", type)
      if (payload != null) put("payload", payload)
    }.toString()
    ws.sendText(msg, true)
  }

  private fun encodeProtoPayload(type: String, payload: JsonObject?): ByteArray {
    if (payload == null) return byteArrayOf()
    val out = ByteArrayOutputStream()
    fun writeVarint(v: Long) {
      var x = v
      while (true) {
        if ((x and 0x7FL.inv()) == 0L) {
          out.write(x.toInt()); break
        }
        out.write(((x and 0x7F) or 0x80).toInt()); x = x ushr 7
      }
    }
    fun writeStr(fieldNum: Int, s: String?) {
      if (s.isNullOrEmpty()) return
      val b = s.toByteArray(StandardCharsets.UTF_8)
      writeVarint((fieldNum shl 3 or 2).toLong()); writeVarint(b.size.toLong()); out.write(b)
    }
    fun writeBytes(fieldNum: Int, b: ByteArray) {
      if (b.isEmpty()) return
      writeVarint((fieldNum shl 3 or 2).toLong()); writeVarint(b.size.toLong()); out.write(b)
    }
    fun writeInt64(fieldNum: Int, v: Long) {
      if (v == 0L) return
      writeVarint((fieldNum shl 3).toLong()); writeVarint(v)
    }
    when (type) {
      "create_room" -> writeStr(1, payload["username"]?.jsonPrimitive?.contentOrNull)
      "join_room" -> {
        writeStr(1, payload["room_code"]?.jsonPrimitive?.contentOrNull)
        writeStr(2, payload["username"]?.jsonPrimitive?.contentOrNull)
      }
      "approve_join" -> writeStr(1, payload["user_id"]?.jsonPrimitive?.contentOrNull)
      "reject_join" -> {
        writeStr(1, payload["user_id"]?.jsonPrimitive?.contentOrNull)
        writeStr(2, payload["reason"]?.jsonPrimitive?.contentOrNull)
      }
      "reconnect" -> writeStr(1, payload["session_token"]?.jsonPrimitive?.contentOrNull)
      "playback_action" -> {
        writeStr(1, payload["action"]?.jsonPrimitive?.contentOrNull)
        writeStr(2, payload["track_id"]?.jsonPrimitive?.contentOrNull)
        writeInt64(3, payload["position"]?.jsonPrimitive?.longOrNull ?: 0L)
        payload["track_info"]?.takeIf { it !is JsonNull }?.jsonObject?.let { t ->
          val tb = ByteArrayOutputStream()
          fun wv(v: Long) {
            var x = v
            while (true) {
              if ((x and 0x7FL.inv()) == 0L) { tb.write(x.toInt()); break }
              tb.write(((x and 0x7F) or 0x80).toInt()); x = x ushr 7
            }
          }
          fun ws(fn: Int, s: String?) {
            if (s.isNullOrEmpty()) return
            val b = s.toByteArray(StandardCharsets.UTF_8)
            wv((fn shl 3 or 2).toLong()); wv(b.size.toLong()); tb.write(b)
          }
          ws(1, t["id"]?.jsonPrimitive?.contentOrNull)
          ws(2, t["title"]?.jsonPrimitive?.contentOrNull)
          ws(3, t["artist"]?.jsonPrimitive?.contentOrNull)
          ws(4, t["album"]?.jsonPrimitive?.contentOrNull)
          val dur = t["duration"]?.jsonPrimitive?.longOrNull ?: 0L
          if (dur > 0L) { wv((5 shl 3).toLong()); wv(dur) }
          ws(6, t["thumbnail"]?.jsonPrimitive?.contentOrNull)
          writeBytes(4, tb.toByteArray())
        }
      }
    }
    return out.toByteArray()
  }

  private fun handleIncomingBytes(raw: ByteArray) {
    if (raw.isEmpty()) return
    val textBytes = if (raw.size >= 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()) {
      runCatching { GZIPInputStream(ByteArrayInputStream(raw)).readBytes() }.getOrDefault(raw)
    } else {
      raw
    }
    if (textBytes.isNotEmpty() && textBytes[0] == '{'.code.toByte()) {
      runCatching {
        val root = json.parseToJsonElement(textBytes.decodeToString()).jsonObject
        val type = root["type"]?.jsonPrimitive?.contentOrNull ?: return
        val payload = root["payload"]?.takeIf { it !is JsonNull }?.jsonObject
        handleMessageJson(type, payload)
      }
      return
    }
    // Lightweight Protobuf Envelope fallback (field 1=type, field 2=payload, field 3=compressed)
    runCatching {
      val fields = readProtoFields(textBytes)
      val type = fields[1]?.firstOrNull()?.bytes?.decodeToString() ?: return
      var payloadBytes = fields[2]?.firstOrNull()?.bytes ?: byteArrayOf()
      val compressed = (fields[3]?.firstOrNull()?.varint ?: 0L) != 0L
      if (compressed && payloadBytes.isNotEmpty()) {
        payloadBytes = GZIPInputStream(ByteArrayInputStream(payloadBytes)).readBytes()
      }
      if (type == "pong") return
      if (payloadBytes.isNotEmpty() && payloadBytes[0] == '{'.code.toByte()) {
        handleMessageJson(type, json.parseToJsonElement(payloadBytes.decodeToString()).jsonObject)
      } else {
        useProtobuf = true
        handleMessageProto(type, payloadBytes)
      }
    }
  }

  private fun handleMessageJson(type: String, payload: JsonObject?) {
    when (type) {
      "room_created" -> {
        val code = payload?.get("room_code")?.jsonPrimitive?.contentOrNull.orEmpty()
        val uid = payload?.get("user_id")?.jsonPrimitive?.contentOrNull.orEmpty()
        sessionToken = payload?.get("session_token")?.jsonPrimitive?.contentOrNull
        _state.update {
          it.copy(
            roomCode = code,
            userId = uid,
            hostId = uid,
            isHost = true,
            statusMessage = "Room $code created (Host)",
            errorMessage = null,
          )
        }
      }
      "join_request" -> {
        val uid = payload?.get("user_id")?.jsonPrimitive?.contentOrNull ?: return
        val uname = payload["username"]?.jsonPrimitive?.contentOrNull ?: "Listener"
        _state.update { st ->
          if (st.pendingJoinRequests.any { it.userId == uid }) st
          else st.copy(pendingJoinRequests = st.pendingJoinRequests + SnuggleListenTogetherJoinRequest(uid, uname))
        }
      }
      "join_approved" -> {
        val code = payload?.get("room_code")?.jsonPrimitive?.contentOrNull.orEmpty()
        val uid = payload?.get("user_id")?.jsonPrimitive?.contentOrNull.orEmpty()
        sessionToken = payload?.get("session_token")?.jsonPrimitive?.contentOrNull
        _state.update { it.copy(roomCode = code, userId = uid, isHost = false, statusMessage = "Joined room $code", errorMessage = null) }
        payload?.get("state")?.takeIf { it !is JsonNull }?.jsonObject?.let(::applyRoomStateJson)
      }
      "join_rejected" -> {
        val reason = payload?.get("reason")?.jsonPrimitive?.contentOrNull ?: "Join request declined"
        cleanupConnection(reason)
        _state.update { it.copy(errorMessage = reason) }
      }
      "reconnected" -> {
        val code = payload?.get("room_code")?.jsonPrimitive?.contentOrNull.orEmpty()
        val uid = payload?.get("user_id")?.jsonPrimitive?.contentOrNull.orEmpty()
        val isH = payload?.get("is_host")?.jsonPrimitive?.booleanOrNull ?: _state.value.isHost
        _state.update { it.copy(roomCode = code, userId = uid, isHost = isH, statusMessage = "Reconnected to room $code", errorMessage = null) }
        payload?.get("state")?.takeIf { it !is JsonNull }?.jsonObject?.let(::applyRoomStateJson)
      }
      "user_joined" -> {
        val uid = payload?.get("user_id")?.jsonPrimitive?.contentOrNull ?: return
        val uname = payload["username"]?.jsonPrimitive?.contentOrNull ?: "Listener"
        _state.update { st ->
          if (st.users.any { it.userId == uid }) st
          else st.copy(users = st.users + SnuggleListenTogetherUser(uid, uname, false, true))
        }
      }
      "user_left" -> {
        val uid = payload?.get("user_id")?.jsonPrimitive?.contentOrNull ?: return
        _state.update { st -> st.copy(users = st.users.filterNot { it.userId == uid }) }
      }
      "host_changed" -> {
        val newHost = payload?.get("new_host_id")?.jsonPrimitive?.contentOrNull.orEmpty()
        _state.update { st ->
          st.copy(
            hostId = newHost,
            isHost = newHost == st.userId,
            users = st.users.map { it.copy(isHost = it.userId == newHost) },
          )
        }
      }
      "kicked" -> {
        val reason = payload?.get("reason")?.jsonPrimitive?.contentOrNull ?: "Removed from room"
        cleanupConnection(reason)
        _state.update { it.copy(errorMessage = reason) }
      }
      "sync_state" -> payload?.let(::applyRoomStateJson)
      "sync_playback" -> {
        val action = payload?.get("action")?.jsonPrimitive?.contentOrNull.orEmpty()
        val pos = payload?.get("position")?.jsonPrimitive?.longOrNull ?: 0L
        val track = payload?.get("track_info")?.takeIf { it !is JsonNull }?.jsonObject?.toRoomTrack()
        val isPlaying = when (action) {
          "play", "change_track" -> true
          "pause" -> false
          else -> _state.value.isPlaying
        }
        _state.update { it.copy(currentTrack = track ?: it.currentTrack, isPlaying = isPlaying, positionMs = pos) }
        onPlaybackEvent?.invoke(action, track, pos, isPlaying)
      }
      "error" -> {
        val msg = payload?.get("message")?.jsonPrimitive?.contentOrNull ?: "Room error"
        _state.update { it.copy(errorMessage = msg, statusMessage = msg) }
      }
    }
  }

  private fun applyRoomStateJson(st: JsonObject) {
    val users = st["users"]?.jsonArray.orEmpty().mapNotNull { el ->
      val u = el.jsonObject
      val uid = u["user_id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
      SnuggleListenTogetherUser(
        userId = uid,
        username = u["username"]?.jsonPrimitive?.contentOrNull ?: "Listener",
        isHost = u["is_host"]?.jsonPrimitive?.booleanOrNull ?: false,
        isConnected = u["is_connected"]?.jsonPrimitive?.booleanOrNull ?: true,
      )
    }
    val cur = st["current_track"]?.takeIf { it !is JsonNull }?.jsonObject?.toRoomTrack()
    val playing = st["is_playing"]?.jsonPrimitive?.booleanOrNull ?: false
    val pos = st["position"]?.jsonPrimitive?.longOrNull ?: 0L
    val hostId = st["host_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val code = st["room_code"]?.jsonPrimitive?.contentOrNull ?: _state.value.roomCode
    _state.update {
      it.copy(
        roomCode = code,
        hostId = hostId,
        isHost = hostId == it.userId,
        users = users,
        currentTrack = cur,
        isPlaying = playing,
        positionMs = pos,
        allowParticipantControl = st["allow_participant_control"]?.jsonPrimitive?.booleanOrNull ?: false,
      )
    }
    if (cur != null) {
      onPlaybackEvent?.invoke("sync_state", cur, pos, playing)
    }
  }

  private fun JsonObject.toRoomTrack(): SnuggleTrack? {
    val id = this["id"]?.jsonPrimitive?.contentOrNull ?: return null
    val durMs = this["duration"]?.jsonPrimitive?.longOrNull ?: 0L
    return SnuggleTrack(
      id = id,
      title = this["title"]?.jsonPrimitive?.contentOrNull ?: "Track",
      artist = this["artist"]?.jsonPrimitive?.contentOrNull ?: "Artist",
      album = this["album"]?.jsonPrimitive?.contentOrNull,
      durationSec = (durMs / 1000L).toInt().takeIf { it > 0 },
      thumbnailUrl = this["thumbnail"]?.jsonPrimitive?.contentOrNull,
    )
  }

  private fun handleMessageProto(type: String, payloadBytes: ByteArray) {
    val f = readProtoFields(payloadBytes)
    when (type) {
      "room_created" -> {
        val code = f[1]?.firstOrNull()?.bytes?.decodeToString().orEmpty()
        val uid = f[2]?.firstOrNull()?.bytes?.decodeToString().orEmpty()
        sessionToken = f[3]?.firstOrNull()?.bytes?.decodeToString()
        _state.update { it.copy(roomCode = code, userId = uid, hostId = uid, isHost = true, statusMessage = "Room $code created (Host)", errorMessage = null) }
      }
      "join_request" -> {
        val uid = f[1]?.firstOrNull()?.bytes?.decodeToString() ?: return
        val uname = f[2]?.firstOrNull()?.bytes?.decodeToString() ?: "Listener"
        _state.update { st ->
          if (st.pendingJoinRequests.any { it.userId == uid }) st
          else st.copy(pendingJoinRequests = st.pendingJoinRequests + SnuggleListenTogetherJoinRequest(uid, uname))
        }
      }
      "join_approved" -> {
        val code = f[1]?.firstOrNull()?.bytes?.decodeToString().orEmpty()
        val uid = f[2]?.firstOrNull()?.bytes?.decodeToString().orEmpty()
        sessionToken = f[3]?.firstOrNull()?.bytes?.decodeToString()
        _state.update { it.copy(roomCode = code, userId = uid, isHost = false, statusMessage = "Joined room $code", errorMessage = null) }
        f[4]?.firstOrNull()?.bytes?.let(::applyRoomStateProto)
      }
      "join_rejected" -> {
        val reason = f[1]?.firstOrNull()?.bytes?.decodeToString() ?: "Join request declined"
        cleanupConnection(reason)
        _state.update { it.copy(errorMessage = reason) }
      }
      "reconnected" -> {
        val code = f[1]?.firstOrNull()?.bytes?.decodeToString().orEmpty()
        val uid = f[2]?.firstOrNull()?.bytes?.decodeToString().orEmpty()
        val isH = (f[4]?.firstOrNull()?.varint ?: 0L) != 0L
        _state.update { it.copy(roomCode = code, userId = uid, isHost = isH, statusMessage = "Reconnected to room $code", errorMessage = null) }
        f[3]?.firstOrNull()?.bytes?.let(::applyRoomStateProto)
      }
      "user_joined" -> {
        val uid = f[1]?.firstOrNull()?.bytes?.decodeToString() ?: return
        val uname = f[2]?.firstOrNull()?.bytes?.decodeToString() ?: "Listener"
        _state.update { st ->
          if (st.users.any { it.userId == uid }) st
          else st.copy(users = st.users + SnuggleListenTogetherUser(uid, uname, false, true))
        }
      }
      "user_left" -> {
        val uid = f[1]?.firstOrNull()?.bytes?.decodeToString() ?: return
        _state.update { st -> st.copy(users = st.users.filterNot { it.userId == uid }) }
      }
      "host_changed" -> {
        val newHost = f[1]?.firstOrNull()?.bytes?.decodeToString().orEmpty()
        _state.update { st ->
          st.copy(
            hostId = newHost,
            isHost = newHost == st.userId,
            users = st.users.map { it.copy(isHost = it.userId == newHost) },
          )
        }
      }
      "kicked" -> {
        val reason = f[1]?.firstOrNull()?.bytes?.decodeToString() ?: "Removed from room"
        cleanupConnection(reason)
        _state.update { it.copy(errorMessage = reason) }
      }
      "sync_state" -> applyRoomStateProto(payloadBytes)
      "sync_playback" -> {
        val action = f[1]?.firstOrNull()?.bytes?.decodeToString().orEmpty()
        val pos = f[3]?.firstOrNull()?.varint ?: 0L
        val track = f[4]?.firstOrNull()?.bytes?.let(::decodeProtoTrack)
        val playing = when (action) {
          "play", "change_track" -> true
          "pause" -> false
          else -> _state.value.isPlaying
        }
        _state.update { it.copy(currentTrack = track ?: it.currentTrack, isPlaying = playing, positionMs = pos) }
        onPlaybackEvent?.invoke(action, track, pos, playing)
      }
      "error" -> {
        val code = f[1]?.firstOrNull()?.bytes?.decodeToString().orEmpty()
        val msg = f[2]?.firstOrNull()?.bytes?.decodeToString() ?: "Room error"
        if (code == "invalid_message" && !retriedWithProto && lastAuthAction != null) {
          retriedWithProto = true
          useProtobuf = true
          val (act, pl) = lastAuthAction!!
          sendMessage(act, pl)
        } else {
          _state.update { it.copy(errorMessage = msg, statusMessage = msg) }
        }
      }
    }
  }

  private fun applyRoomStateProto(bytes: ByteArray) {
    val f = readProtoFields(bytes)
    val code = f[1]?.firstOrNull()?.bytes?.decodeToString() ?: _state.value.roomCode
    val hostId = f[2]?.firstOrNull()?.bytes?.decodeToString().orEmpty()
    val users = f[3].orEmpty().mapNotNull { uf ->
      val u = readProtoFields(uf.bytes ?: return@mapNotNull null)
      val uid = u[1]?.firstOrNull()?.bytes?.decodeToString() ?: return@mapNotNull null
      SnuggleListenTogetherUser(
        userId = uid,
        username = u[2]?.firstOrNull()?.bytes?.decodeToString() ?: "Listener",
        isHost = (u[3]?.firstOrNull()?.varint ?: 0L) != 0L,
        isConnected = (u[4]?.firstOrNull()?.varint ?: 1L) != 0L,
      )
    }
    val cur = f[4]?.firstOrNull()?.bytes?.let(::decodeProtoTrack)
    val playing = (f[5]?.firstOrNull()?.varint ?: 0L) != 0L
    val pos = f[6]?.firstOrNull()?.varint ?: 0L
    val allowCtrl = (f[10]?.firstOrNull()?.varint ?: 0L) != 0L
    _state.update {
      it.copy(
        roomCode = code,
        hostId = hostId,
        isHost = hostId == it.userId,
        users = users,
        currentTrack = cur,
        isPlaying = playing,
        positionMs = pos,
        allowParticipantControl = allowCtrl,
      )
    }
    if (cur != null) {
      onPlaybackEvent?.invoke("sync_state", cur, pos, playing)
    }
  }

  private fun decodeProtoTrack(bytes: ByteArray): SnuggleTrack? {
    val f = readProtoFields(bytes)
    val id = f[1]?.firstOrNull()?.bytes?.decodeToString() ?: return null
    val durMs = f[5]?.firstOrNull()?.varint ?: 0L
    return SnuggleTrack(
      id = id,
      title = f[2]?.firstOrNull()?.bytes?.decodeToString() ?: "Track",
      artist = f[3]?.firstOrNull()?.bytes?.decodeToString() ?: "Artist",
      album = f[4]?.firstOrNull()?.bytes?.decodeToString(),
      durationSec = (durMs / 1000L).toInt().takeIf { it > 0 },
      thumbnailUrl = f[6]?.firstOrNull()?.bytes?.decodeToString(),
    )
  }

  private data class ProtoField(val varint: Long = 0L, val bytes: ByteArray? = null)

  private fun readProtoFields(data: ByteArray): Map<Int, List<ProtoField>> {
    val out = mutableMapOf<Int, MutableList<ProtoField>>()
    var idx = 0
    fun readVarint(): Long {
      var res = 0L
      var shift = 0
      while (idx < data.size) {
        val b = data[idx++].toInt() and 0xFF
        res = res or ((b and 0x7F).toLong() shl shift)
        if ((b and 0x80) == 0) break
        shift += 7
      }
      return res
    }
    while (idx < data.size) {
      val tag = readVarint()
      val fieldNum = (tag ushr 3).toInt()
      when ((tag and 0x07).toInt()) {
        0 -> out.getOrPut(fieldNum) { mutableListOf() }.add(ProtoField(varint = readVarint()))
        2 -> {
          val len = readVarint().toInt().coerceAtLeast(0)
          val end = (idx + len).coerceAtMost(data.size)
          val slice = data.copyOfRange(idx, end)
          idx = end
          out.getOrPut(fieldNum) { mutableListOf() }.add(ProtoField(bytes = slice))
        }
        5 -> idx = (idx + 4).coerceAtMost(data.size)
        1 -> idx = (idx + 8).coerceAtMost(data.size)
        else -> break
      }
    }
    return out
  }

  private fun encodeProtoEnvelope(type: String, payload: ByteArray): ByteArray {
    val out = ByteArrayOutputStream()
    fun writeVarint(v: Long) {
      var x = v
      while (true) {
        if ((x and 0x7FL.inv()) == 0L) {
          out.write(x.toInt())
          break
        }
        out.write(((x and 0x7F) or 0x80).toInt())
        x = x ushr 7
      }
    }
    val typeBytes = type.toByteArray(StandardCharsets.UTF_8)
    writeVarint((1 shl 3 or 2).toLong()); writeVarint(typeBytes.size.toLong()); out.write(typeBytes)
    if (payload.isNotEmpty()) {
      writeVarint((2 shl 3 or 2).toLong()); writeVarint(payload.size.toLong()); out.write(payload)
    }
    return out.toByteArray()
  }

  override fun release() {
    cleanupConnection("Stopped")
    scope.cancel()
  }
}
