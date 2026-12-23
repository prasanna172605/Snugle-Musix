package snuggle.musix.shared.platform

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.*
import snuggle.musix.shared.model.*
import java.awt.Desktop
import java.net.InetSocketAddress
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.util.Base64

/**
 * Desktop Spotify OAuth 2.0 + PKCE authentication & Spotify Web API / Connect client.
 * Uses system browser authorization with a loopback callback (http://127.0.0.1:45890/callback)
 * and never scrapes passwords or copies browser cookies.
 */
class JvmSpotifyBridge : SnuggleSpotifyBridge {
  companion object {
    const val REDIRECT_PORT = 45890
    const val REDIRECT_URI = "http://127.0.0.1:$REDIRECT_PORT/callback"
    private const val INTERNAL_SPOTIFY_CLIENT_ID = ""
    private const val SCOPES =
      "user-read-private user-read-email playlist-read-private playlist-read-collaborative user-library-read user-read-playback-state user-modify-playback-state"

    private fun resolveClientId(explicit: String): String =
      explicit.trim()
        .ifBlank { System.getenv("SNUGGLE_SPOTIFY_CLIENT_ID").orEmpty().trim() }
        .ifBlank { System.getProperty("snuggle.spotify.clientId").orEmpty().trim() }
        .ifBlank { INTERNAL_SPOTIFY_CLIENT_ID }
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val json = Json { ignoreUnknownKeys = true; isLenient = true }
  private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

  private var session: SnuggleSpotifySession? = null
  private val _state = MutableStateFlow(SnuggleSpotifyState())
  override val state: StateFlow<SnuggleSpotifyState> = _state.asStateFlow()

  override fun restoreSession(session: SnuggleSpotifySession?) {
    this.session = session
    if (session == null || session.accessToken.isBlank()) {
      _state.value = SnuggleSpotifyState(clientId = session?.clientId.orEmpty())
      return
    }
    _state.update {
      it.copy(
        clientId = session.clientId,
        isLoggedIn = true,
        displayName = session.displayName.ifBlank { "Spotify User" },
        email = session.email,
        productType = session.productType,
        statusMessage = "Signed in as ${session.displayName.ifBlank { "Spotify User" }}",
        errorMessage = null,
      )
    }
  }

  override suspend fun signInWithPkce(clientId: String): Result<SnuggleSpotifySession> = withContext(Dispatchers.IO) {
    val cleanClientId = resolveClientId(clientId)
    if (cleanClientId.isBlank()) {
      val msg = "Spotify OAuth Client ID is not configured in this build. Set SNUGGLE_SPOTIFY_CLIENT_ID or sync via Snuggle Connect."
      _state.update { it.copy(isLoggingIn = false, errorMessage = msg, statusMessage = msg) }
      return@withContext Result.failure(IllegalStateException(msg))
    }
    _state.update { it.copy(clientId = cleanClientId, isLoggingIn = true, errorMessage = null, statusMessage = "Opening browser for Spotify login...") }
    var server: HttpServer? = null
    try {
      val codeVerifier = randomBase64Url(48)
      val codeChallenge = sha256Base64Url(codeVerifier)
      val expectedState = randomBase64Url(24)

      val deferred = CompletableDeferred<Result<String>>()
      server = HttpServer.create(InetSocketAddress("127.0.0.1", REDIRECT_PORT), 0)
      server.createContext("/callback") { exchange ->
        val query = exchange.requestURI.rawQuery.orEmpty()
        val params = parseQuery(query)
        val err = params["error"]
        val code = params["code"]
        val returnedState = params["state"]
        val html = if (err != null || code.isNullOrBlank() || returnedState != expectedState) {
          "<html><body style='font-family:sans-serif;background:#111;color:#fff;padding:40px'><h2>Spotify Login Cancelled</h2><p>${err ?: "Invalid authorization state."}</p></body></html>"
        } else {
          "<html><body style='font-family:sans-serif;background:#111;color:#fff;padding:40px'><h2>Snuggle Musix Connected</h2><p>You can close this tab and return to Snuggle Musix.</p></body></html>"
        }
        val bytes = html.toByteArray(StandardCharsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
        exchange.sendResponseHeaders(200, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }

        if (err != null) {
          deferred.complete(Result.failure(IllegalStateException("Spotify authorization error: $err")))
        } else if (returnedState != expectedState) {
          deferred.complete(Result.failure(SecurityException("OAuth state mismatch")))
        } else if (code.isNullOrBlank()) {
          deferred.complete(Result.failure(IllegalStateException("Missing authorization code")))
        } else {
          deferred.complete(Result.success(code))
        }
      }
      server.start()

      val authUrl = buildString {
        append("https://accounts.spotify.com/authorize")
        append("?client_id=").append(enc(cleanClientId))
        append("&response_type=code")
        append("&redirect_uri=").append(enc(REDIRECT_URI))
        append("&code_challenge_method=S256")
        append("&code_challenge=").append(enc(codeChallenge))
        append("&state=").append(enc(expectedState))
        append("&scope=").append(enc(SCOPES))
      }
      if (Desktop.isDesktopSupported()) {
        Desktop.getDesktop().browse(URI(authUrl))
      } else {
        openExternalUrl(authUrl)
      }

      val authCode = withTimeout(180_000L) { deferred.await() }.getOrThrow()
      val tokenForm = listOf(
        "grant_type=authorization_code",
        "code=${enc(authCode)}",
        "redirect_uri=${enc(REDIRECT_URI)}",
        "client_id=${enc(cleanClientId)}",
        "code_verifier=${enc(codeVerifier)}",
      ).joinToString("&")
      val tokReq = HttpRequest.newBuilder(URI("https://accounts.spotify.com/api/token"))
        .header("Content-Type", "application/x-www-form-urlencoded")
        .POST(HttpRequest.BodyPublishers.ofString(tokenForm))
        .build()
      val tokResp = http.send(tokReq, HttpResponse.BodyHandlers.ofString())
      if (tokResp.statusCode() !in 200..299) {
        error("Token exchange failed (${tokResp.statusCode()}): ${tokResp.body()}")
      }
      val tokObj = json.parseToJsonElement(tokResp.body()).jsonObject
      val accessToken = tokObj["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
      val refreshToken = tokObj["refresh_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
      val expiresIn = tokObj["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L

      val meReq = HttpRequest.newBuilder(URI("https://api.spotify.com/v1/me"))
        .header("Authorization", "Bearer $accessToken")
        .GET()
        .build()
      val meResp = http.send(meReq, HttpResponse.BodyHandlers.ofString())
      val meObj = if (meResp.statusCode() == 200) json.parseToJsonElement(meResp.body()).jsonObject else null
      val newSession = SnuggleSpotifySession(
        clientId = cleanClientId,
        accessToken = accessToken,
        refreshToken = refreshToken,
        expiresAtMs = System.currentTimeMillis() + expiresIn * 1000L,
        displayName = meObj?.get("display_name")?.jsonPrimitive?.contentOrNull ?: "Spotify User",
        email = meObj?.get("email")?.jsonPrimitive?.contentOrNull.orEmpty(),
        productType = meObj?.get("product")?.jsonPrimitive?.contentOrNull.orEmpty(),
      )
      restoreSession(newSession)
      Result.success(newSession)
    } catch (t: Throwable) {
      val msg = t.message ?: "Spotify login failed"
      _state.update { it.copy(isLoggingIn = false, errorMessage = msg, statusMessage = msg) }
      Result.failure(t)
    } finally {
      _state.update { it.copy(isLoggingIn = false) }
      runCatching { server?.stop(0) }
    }
  }

  override suspend fun refreshSession(): Result<SnuggleSpotifySession> = withContext(Dispatchers.IO) {
    val cur = session ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
    if (cur.refreshToken.isBlank() || cur.clientId.isBlank()) {
      return@withContext Result.failure(IllegalStateException("Session expired — please sign in again"))
    }
    runCatching {
      val form = listOf(
        "grant_type=refresh_token",
        "refresh_token=${enc(cur.refreshToken)}",
        "client_id=${enc(cur.clientId)}",
      ).joinToString("&")
      val req = HttpRequest.newBuilder(URI("https://accounts.spotify.com/api/token"))
        .header("Content-Type", "application/x-www-form-urlencoded")
        .POST(HttpRequest.BodyPublishers.ofString(form))
        .build()
      val resp = http.send(req, HttpResponse.BodyHandlers.ofString())
      if (resp.statusCode() !in 200..299) error("Refresh failed (${resp.statusCode()})")
      val obj = json.parseToJsonElement(resp.body()).jsonObject
      val next = cur.copy(
        accessToken = obj["access_token"]?.jsonPrimitive?.contentOrNull ?: cur.accessToken,
        refreshToken = obj["refresh_token"]?.jsonPrimitive?.contentOrNull ?: cur.refreshToken,
        expiresAtMs = System.currentTimeMillis() + (obj["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L) * 1000L,
      )
      restoreSession(next)
      next
    }
  }

  private suspend fun ensureValidToken(): String? {
    val cur = session ?: return null
    if (cur.accessToken.isBlank()) return null
    if (cur.expiresAtMs > 0L && System.currentTimeMillis() > cur.expiresAtMs - 60_000L) {
      refreshSession().getOrNull()?.let { return it.accessToken }
    }
    return session?.accessToken
  }

  override suspend fun fetchPlaylists(): Result<List<SnugglePlaylistSummary>> = withContext(Dispatchers.IO) {
    val token = ensureValidToken() ?: return@withContext Result.failure(IllegalStateException("Sign in to Spotify first"))
    runCatching {
      _state.update { it.copy(isLoading = true) }
      val req = HttpRequest.newBuilder(URI("https://api.spotify.com/v1/me/playlists?limit=50"))
        .header("Authorization", "Bearer $token")
        .GET()
        .build()
      val resp = http.send(req, HttpResponse.BodyHandlers.ofString())
      if (resp.statusCode() == 401) error("Spotify session expired")
      if (resp.statusCode() !in 200..299) error("Spotify playlists error (${resp.statusCode()})")
      val root = json.parseToJsonElement(resp.body()).jsonObject
      val list = root["items"]?.jsonArray.orEmpty().mapNotNull { el ->
        val p = el.jsonObject
        val pid = p["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        val name = p["name"]?.jsonPrimitive?.contentOrNull ?: "Spotify Playlist"
        val owner = p["owner"]?.jsonObject?.get("display_name")?.jsonPrimitive?.contentOrNull ?: "Spotify"
        val thumb = p["images"]?.jsonArray?.firstOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
        val count = p["tracks"]?.jsonObject?.get("total")?.jsonPrimitive?.intOrNull ?: 0
        SnugglePlaylistSummary(id = "spotify:$pid", title = name, subtitle = "$owner · $count tracks", thumbnailUrl = thumb, isOnline = true)
      }
      _state.update { it.copy(isLoading = false, playlists = list, errorMessage = null) }
      list
    }.onFailure { err ->
      _state.update { it.copy(isLoading = false, errorMessage = err.message) }
    }
  }

  override suspend fun fetchDevices(): Result<List<SnuggleSpotifyDevice>> = withContext(Dispatchers.IO) {
    val token = ensureValidToken() ?: return@withContext Result.failure(IllegalStateException("Sign in to Spotify first"))
    runCatching {
      val req = HttpRequest.newBuilder(URI("https://api.spotify.com/v1/me/player/devices"))
        .header("Authorization", "Bearer $token")
        .GET()
        .build()
      val resp = http.send(req, HttpResponse.BodyHandlers.ofString())
      if (resp.statusCode() !in 200..299) error("Spotify Connect devices error (${resp.statusCode()})")
      val root = json.parseToJsonElement(resp.body()).jsonObject
      val devices = root["devices"]?.jsonArray.orEmpty().mapNotNull { el ->
        val d = el.jsonObject
        val id = d["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        SnuggleSpotifyDevice(
          id = id,
          name = d["name"]?.jsonPrimitive?.contentOrNull ?: "Spotify Device",
          type = d["type"]?.jsonPrimitive?.contentOrNull ?: "Speaker",
          isActive = d["is_active"]?.jsonPrimitive?.booleanOrNull ?: false,
          volumePercent = d["volume_percent"]?.jsonPrimitive?.intOrNull,
          isRestricted = d["is_restricted"]?.jsonPrimitive?.booleanOrNull ?: false,
        )
      }
      _state.update {
        it.copy(
          devices = devices,
          activeDeviceId = devices.firstOrNull { d -> d.isActive }?.id,
          errorMessage = null,
        )
      }
      devices
    }.onFailure { err ->
      _state.update { it.copy(errorMessage = err.message) }
    }
  }

  override suspend fun transferPlayback(deviceId: String, play: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
    val token = ensureValidToken() ?: return@withContext Result.failure(IllegalStateException("Sign in to Spotify first"))
    runCatching {
      val body = buildJsonObject {
        putJsonArray("device_ids") { add(deviceId) }
        put("play", play)
      }.toString()
      val req = HttpRequest.newBuilder(URI("https://api.spotify.com/v1/me/player"))
        .header("Authorization", "Bearer $token")
        .header("Content-Type", "application/json")
        .PUT(HttpRequest.BodyPublishers.ofString(body))
        .build()
      val resp = http.send(req, HttpResponse.BodyHandlers.ofString())
      if (resp.statusCode() == 403) error("Spotify Premium required for Connect playback control")
      if (resp.statusCode() !in 200..299) error("Spotify Connect transfer failed (${resp.statusCode()})")
      _state.update { it.copy(activeDeviceId = deviceId) }
      Unit
    }
  }

  override suspend fun remoteControl(action: String, positionMs: Long?, volumePercent: Int?): Result<Unit> = withContext(Dispatchers.IO) {
    val token = ensureValidToken() ?: return@withContext Result.failure(IllegalStateException("Sign in to Spotify first"))
    runCatching {
      val (method, url) = when (action) {
        "play" -> "PUT" to "https://api.spotify.com/v1/me/player/play"
        "pause" -> "PUT" to "https://api.spotify.com/v1/me/player/pause"
        "next" -> "POST" to "https://api.spotify.com/v1/me/player/next"
        "previous" -> "POST" to "https://api.spotify.com/v1/me/player/previous"
        "seek" -> "PUT" to "https://api.spotify.com/v1/me/player/seek?position_ms=${positionMs ?: 0L}"
        "volume" -> "PUT" to "https://api.spotify.com/v1/me/player/volume?volume_percent=${(volumePercent ?: 80).coerceIn(0, 100)}"
        else -> error("Unsupported Spotify action: $action")
      }
      val builder = HttpRequest.newBuilder(URI(url)).header("Authorization", "Bearer $token")
      if (method == "PUT") builder.PUT(HttpRequest.BodyPublishers.noBody())
      else builder.POST(HttpRequest.BodyPublishers.noBody())
      val resp = http.send(builder.build(), HttpResponse.BodyHandlers.ofString())
      if (resp.statusCode() == 403) error("Spotify Premium required for remote playback control")
      if (resp.statusCode() == 404) error("No active Spotify Connect device found")
      if (resp.statusCode() !in 200..299) error("Spotify Connect error (${resp.statusCode()})")
      Unit
    }
  }

  override fun signOut() {
    session = null
    _state.value = SnuggleSpotifyState()
  }

  private fun enc(s: String): String = URLEncoder.encode(s, StandardCharsets.UTF_8)

  private fun parseQuery(q: String): Map<String, String> =
    q.split("&").mapNotNull { part ->
      val idx = part.indexOf('=')
      if (idx <= 0) null
      else URLDecoder.decode(part.substring(0, idx), StandardCharsets.UTF_8) to
        URLDecoder.decode(part.substring(idx + 1), StandardCharsets.UTF_8)
    }.toMap()

  private fun randomBase64Url(bytes: Int): String {
    val buf = ByteArray(bytes).also { SecureRandom().nextBytes(it) }
    return Base64.getUrlEncoder().withoutPadding().encodeToString(buf)
  }

  private fun sha256Base64Url(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.US_ASCII))
    return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
  }
}
