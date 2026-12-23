package snuggle.musix.shared.platform

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.*
import snuggle.musix.shared.model.*
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.StandardProtocolFamily
import java.net.StandardSocketOptions
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.ByteBuffer
import java.nio.channels.DatagramChannel
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure-JVM Snuggle Connect LAN engine matching `internal/lansync/{mdns.go,multicast_windows.go,server.go}`
 * and Android `LanSyncManager.kt`:
 * - TCP HTTP/1.1 ServerSocket on preferred port 45871 (fallback :0) — zero external module dependencies
 * - mDNS (`224.0.0.251:5353`) PTR/SRV/TXT/A for `_echomusic._tcp.local.` (query 5s, announce 15s, expiry 45s)
 * - Secondary UDP `45679` (`snuggle-connect-v1`) compatibility + manual IP connect (`45870`/`45871`)
 * - Optional ADB `reverse`/`forward` when an authorized Android device is attached over USB
 * - Authenticated Bearer + AES-256-GCM encrypted `/v1/control`, `/v1/handoff`, `/v1/sync`, `/v1/pair/unpair`
 */
class JvmSnuggleConnectClient : SnuggleConnectBridge {
  companion object {
    private const val MDNS_GROUP = "224.0.0.251"
    private const val MDNS_PORT = 5353
    private const val SERVICE_TYPE = "_echomusic._tcp.local."
    private const val ALT_SERVICE_TYPE = "_snuggleconnect._tcp.local."
    private const val DNS_CLASS_IN = 1
    private const val DNS_TYPE_A = 1
    private const val DNS_TYPE_PTR = 12
    private const val DNS_TYPE_TXT = 16
    private const val DNS_TYPE_SRV = 33
    private const val DEFAULT_TTL = 120
    private const val PEER_EXPIRY_MS = 45_000L
    private const val ANNOUNCE_EVERY_MS = 15_000L
    private const val QUERY_EVERY_MS = 5_000L

    private const val PREFERRED_DESKTOP_PORT = 45871
    private const val PREFERRED_ANDROID_PORT = 45870
    private const val UDP_DISCOVERY_PORT = 45679
    private const val UDP_SERVICE_TYPE = "snuggle-connect-v1"

    private val VIRTUAL_PATTERNS = listOf(
      "zerotier", "tailscale", "wireguard", "vethernet", "hyper-v",
      "wsl", "vmware", "virtualbox", "vbox", "docker", "hamachi",
      "radmin", "nordlynx", "utun", "tun", "tap", "loopback",
    )
  }

  private data class PartialPeer(
    val instance: String,
    var target: String = "",
    var port: Int = 0,
    val txt: MutableMap<String, String> = mutableMapOf(),
    var seenAtMs: Long = System.currentTimeMillis(),
  )

  private val _state = MutableStateFlow(SnuggleConnectState())
  override val state: StateFlow<SnuggleConnectState> = _state.asStateFlow()

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val json = Json { ignoreUnknownKeys = true; isLenient = true }
  private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()
  private val peerMap = ConcurrentHashMap<String, SnuggleConnectPeer>()
  private val byInst = ConcurrentHashMap<String, PartialPeer>()
  private val hostIPs = ConcurrentHashMap<String, String>()

  private var serverSocket: ServerSocket? = null
  private var serverJob: Job? = null
  private var mdnsRecvJob: Job? = null
  private var mdnsLoopJob: Job? = null
  private var udpBroadcastJob: Job? = null
  private var udpListenJob: Job? = null
  private var adbJob: Job? = null
  private var mdnsSocket: MulticastSocket? = null
  private var udpSocket: DatagramSocket? = null

  @Volatile private var running = false
  @Volatile private var mdnsActive = false
  @Volatile private var localPort = PREFERRED_DESKTOP_PORT
  @Volatile private var deviceId = ""
  @Volatile private var deviceName = "Snuggle Desktop"
  @Volatile private var pairToken = ""
  @Volatile private var activeCode = ""
  @Volatile private var activeCodeExpMs = 0L
  @Volatile private var verifyFailures = 0
  @Volatile private var verifyWindowStartMs = 0L
  @Volatile private var latestPlayback = SnugglePlaybackState()
  @Volatile private var latestPlaylists: List<SnuggleUserPlaylist> = emptyList()
  @Volatile private var lastSelectedIfaceIp = ""

  private var onHandoff: ((SnuggleTrack?, List<SnuggleTrack>, Long, Boolean) -> Unit)? = null
  private var onRemoteControl: ((String, Long?, Float?) -> Unit)? = null

  private val persistFile: File by lazy {
    val base = System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() } ?: System.getProperty("user.home")
    File(File(base, "SnuggleMusix"), "snuggle_connect.json").also { it.parentFile?.mkdirs() }
  }

  override fun start(deviceName: String) {
    if (running) return
    running = true
    this.deviceName = deviceName.ifBlank { "Snuggle Desktop" }
    killStaleConnectHelpers()
    loadPersisted()

    val ss = runCatching {
      ServerSocket().apply {
        reuseAddress = true
        bind(InetSocketAddress("0.0.0.0", PREFERRED_DESKTOP_PORT))
      }
    }.getOrNull() ?: runCatching {
      ServerSocket().apply {
        reuseAddress = true
        bind(InetSocketAddress("0.0.0.0", 0))
      }
    }.getOrElse { err ->
      running = false
      val msg = "TCP listener bind failed: ${err.message}"
      println("[SnuggleConnect] $msg")
      _state.update { it.copy(adapterRunning = false, statusMessage = msg) }
      return
    }

    serverSocket = ss
    localPort = ss.localPort
    serverJob = scope.launch {
      while (isActive && running) {
        val sock = runCatching { ss.accept() }.getOrNull() ?: break
        launch { handleHttpClient(sock) }
      }
    }

    val mdnsErr = startMdnsDiscovery()
    startUdpDiscovery()
    startAdbBridge()

    val wifiInfo = primaryWifiOrPhysicalInterface()
    val ips = collectAllValidLanIPv4s().map { it.first.hostAddress }
    lastSelectedIfaceIp = wifiInfo?.first?.hostAddress.orEmpty()
    val status = when {
      _state.value.paired -> "Paired with ${_state.value.pairedPeerName}"
      !mdnsActive && mdnsErr != null -> "TCP:$localPort ready (mDNS error: $mdnsErr)"
      ips.isEmpty() -> "TCP:$localPort listening (no Wi-Fi IPv4 detected)"
      else -> "Discovering via mDNS 5353 on ${ips.first()}:$localPort"
    }
    _state.update {
      it.copy(
        adapterRunning = true,
        deviceId = deviceId,
        deviceName = this.deviceName,
        lanPort = localPort,
        localIps = ips,
        statusMessage = status,
      )
    }
    println("[SnuggleConnect] Started HTTP TCP:$localPort mDNS=$mdnsActive iface=${wifiInfo?.second?.name ?: "none"} ip=$lastSelectedIfaceIp id=$deviceId")
  }

  override fun refreshDiscovery() {
    if (!running) return
    val now = System.currentTimeMillis()
    peerMap.entries.removeIf { now - it.value.lastSeenMs > PEER_EXPIRY_MS }
    publishPeers()
    scope.launch {
      val currentIp = primaryWifiOrPhysicalInterface()?.first?.hostAddress.orEmpty()
      if (currentIp.isNotBlank() && currentIp != lastSelectedIfaceIp) {
        lastSelectedIfaceIp = currentIp
        println("[SnuggleConnect] Network interface changed to $currentIp; rejoining mDNS multicast")
        rejoinMdnsMulticast()
      }
      sendMdnsAnnounce()
      sendMdnsQuery()
      sendUdpBeaconOnce()
    }
  }

  override suspend fun connectByIp(host: String, port: Int): Result<SnuggleConnectPeer> = withContext(Dispatchers.IO) {
    val cleanHost = host.trim()
    if (cleanHost.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter a valid IP address"))
    val portsToTry = listOf(port, PREFERRED_ANDROID_PORT, PREFERRED_DESKTOP_PORT).distinct()
    for (p in portsToTry) {
      val probe = runCatching {
        val req = HttpRequest.newBuilder(URI("http://$cleanHost:$p/v1/state")).timeout(Duration.ofSeconds(2)).GET().build()
        val resp = http.send(req, HttpResponse.BodyHandlers.ofString())
        if (resp.statusCode() == 200) {
          val obj = json.parseToJsonElement(resp.body()).jsonObject
          val id = obj["deviceId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "$cleanHost:$p"
          val name = obj["deviceName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "Snuggle Device"
          val platform = obj["platform"]?.jsonPrimitive?.contentOrNull ?: "android"
          SnuggleConnectPeer(id = id, name = name, platform = platform, host = cleanHost, port = p, lastSeenMs = System.currentTimeMillis())
        } else null
      }.getOrNull()
      if (probe != null) {
        peerMap[probe.id] = probe
        publishPeers()
        return@withContext Result.success(probe)
      }
    }
    Result.failure(IllegalStateException("No Snuggle device responded at $cleanHost (tried ports ${portsToTry.joinToString()})"))
  }

  private fun killStaleConnectHelpers() {
    runCatching {
      ProcessHandle.allProcesses().forEach { ph ->
        val cmd = ph.info().command().orElse("")
        if (cmd.endsWith("snuggle-connect.exe", ignoreCase = true)) {
          ph.destroyForcibly()
        }
      }
    }
  }

  private fun loadPersisted() {
    val loaded = runCatching {
      if (!persistFile.isFile) null
      else json.parseToJsonElement(persistFile.readText(StandardCharsets.UTF_8)).jsonObject
    }.getOrNull()
    deviceId = loaded?.get("deviceId")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
      ?: UUID.randomUUID().toString().replace("-", "").take(12)
    val pId = loaded?.get("pairedPeerId")?.jsonPrimitive?.contentOrNull.orEmpty()
    val pName = loaded?.get("pairedPeerName")?.jsonPrimitive?.contentOrNull.orEmpty()
    val pHost = loaded?.get("pairedPeerHost")?.jsonPrimitive?.contentOrNull.orEmpty()
    val pPort = loaded?.get("pairedPeerPort")?.jsonPrimitive?.intOrNull ?: 0
    val tok = loaded?.get("pairToken")?.jsonPrimitive?.contentOrNull.orEmpty()
    pairToken = tok
    _state.update {
      it.copy(
        deviceId = deviceId,
        paired = pId.isNotBlank() && tok.isNotBlank(),
        pairedPeerId = pId,
        pairedPeerName = pName,
        pairedPeerHost = pHost,
        pairedPeerPort = pPort,
      )
    }
    savePersisted()
  }

  private fun savePersisted() {
    runCatching {
      val st = _state.value
      val obj = buildJsonObject {
        put("deviceId", deviceId)
        put("pairedPeerId", st.pairedPeerId)
        put("pairedPeerName", st.pairedPeerName)
        put("pairedPeerHost", st.pairedPeerHost)
        put("pairedPeerPort", st.pairedPeerPort)
        put("pairToken", pairToken)
      }
      persistFile.writeText(obj.toString(), StandardCharsets.UTF_8)
    }
  }

  private fun isVirtualInterface(iface: NetworkInterface): Boolean {
    val label = "${iface.name} ${iface.displayName}".lowercase()
    return VIRTUAL_PATTERNS.any { label.contains(it) }
  }

  private fun isWifiInterface(iface: NetworkInterface): Boolean {
    val label = "${iface.name} ${iface.displayName}".lowercase()
    return label.contains("wi-fi") || label.contains("wifi") || label.contains("wlan") || label.contains("wireless")
  }

  private fun isValidLanIPv4(addr: Inet4Address): Boolean {
    if (addr.isLoopbackAddress || addr.isLinkLocalAddress) return false
    val b = addr.address
    val f = b[0].toInt() and 0xFF
    val s = b[1].toInt() and 0xFF
    val t = b[2].toInt() and 0xFF
    val fo = b[3].toInt() and 0xFF
    if (f == 192 && s == 0 && t == 0 && fo <= 7) return false
    if (f == 100 && s in 64..127) return false
    return true
  }

  private fun collectAllValidLanIPv4s(): List<Triple<Inet4Address, NetworkInterface, InetAddress?>> {
    val wifi = mutableListOf<Triple<Inet4Address, NetworkInterface, InetAddress?>>()
    val physical = mutableListOf<Triple<Inet4Address, NetworkInterface, InetAddress?>>()
    runCatching {
      for (iface in NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()) {
        if (!iface.isUp || iface.isLoopback || iface.isPointToPoint || iface.isVirtual) continue
        if (isVirtualInterface(iface)) continue
        for (ia in iface.interfaceAddresses) {
          val addr = ia.address as? Inet4Address ?: continue
          if (!isValidLanIPv4(addr)) continue
          val entry = Triple(addr, iface, ia.broadcast)
          if (isWifiInterface(iface)) wifi.add(entry) else physical.add(entry)
        }
      }
    }
    return wifi + physical
  }

  private fun primaryWifiOrPhysicalInterface(): Triple<Inet4Address, NetworkInterface, InetAddress?>? =
    collectAllValidLanIPv4s().firstOrNull()

  // --- mDNS (`224.0.0.251:5353`, `_echomusic._tcp.local.`) ---

  private fun startMdnsDiscovery(): String? {
    mdnsRecvJob?.cancel()
    mdnsLoopJob?.cancel()
    runCatching { mdnsSocket?.close() }
    mdnsActive = false

    val sock: MulticastSocket = runCatching {
      MulticastSocket(null).apply {
        reuseAddress = true
        soTimeout = 2000
        bind(InetSocketAddress("0.0.0.0", MDNS_PORT))
      }
    }.getOrElse { err5353 ->
      println("[SnuggleConnect] UDP 5353 bind failed (${err5353.message}); trying ephemeral mDNS port")
      runCatching {
        MulticastSocket(null).apply {
          reuseAddress = true
          soTimeout = 2000
          bind(InetSocketAddress("0.0.0.0", 0))
        }
      }.getOrElse { err0 ->
        val msg = "mDNS bind failed: ${err0.message}"
        println("[SnuggleConnect] $msg")
        return msg
      }
    }
    mdnsSocket = sock

    val joinErr = joinMulticastOnValidInterfaces(sock)
    if (joinErr != null) {
      println("[SnuggleConnect] mDNS multicast join warning: $joinErr")
    }
    mdnsActive = true

    mdnsRecvJob = scope.launch {
      val buf = ByteArray(8192)
      while (isActive && running) {
        val pkt = DatagramPacket(buf, buf.size)
        val ok = runCatching { sock.receive(pkt); true }.getOrElse { false }
        if (!ok) continue
        handleMdnsPacket(pkt.address, pkt.data.copyOfRange(pkt.offset, pkt.offset + pkt.length))
      }
    }

    mdnsLoopJob = scope.launch {
      sendMdnsAnnounce()
      sendMdnsQuery()
      var elapsedMs = 0L
      while (isActive && running) {
        delay(QUERY_EVERY_MS)
        elapsedMs += QUERY_EVERY_MS
        val curIp = primaryWifiOrPhysicalInterface()?.first?.hostAddress.orEmpty()
        if (curIp.isNotBlank() && curIp != lastSelectedIfaceIp) {
          lastSelectedIfaceIp = curIp
          println("[SnuggleConnect] Network changed -> $curIp; rejoining mDNS multicast")
          rejoinMdnsMulticast()
        }
        sendMdnsQuery()
        pruneExpiredPeers()
        if (elapsedMs >= ANNOUNCE_EVERY_MS) {
          elapsedMs = 0L
          sendMdnsAnnounce()
        }
      }
    }
    return joinErr
  }

  private fun joinMulticastOnValidInterfaces(sock: MulticastSocket): String? {
    val group = InetSocketAddress(InetAddress.getByName(MDNS_GROUP), MDNS_PORT)
    var joined = 0
    var lastErr: String? = null
    for ((addr, iface, _) in collectAllValidLanIPv4s()) {
      runCatching {
        sock.setNetworkInterface(iface)
        sock.joinGroup(group, iface)
        joined++
        println("[SnuggleConnect] Joined mDNS 224.0.0.251:5353 on ${iface.name} (${addr.hostAddress})")
      }.onFailure { err ->
        lastErr = "${iface.name}: ${err.message}"
        println("[SnuggleConnect] mDNS join failed on ${iface.name}: ${err.message}")
      }
    }
    if (joined == 0) {
      runCatching {
        sock.joinGroup(InetAddress.getByName(MDNS_GROUP))
        joined++
      }.onFailure { err ->
        lastErr = err.message
      }
    }
    return if (joined > 0) null else (lastErr ?: "No multicast-capable LAN interface")
  }

  private fun rejoinMdnsMulticast() {
    val sock = mdnsSocket ?: return
    joinMulticastOnValidInterfaces(sock)
  }

  private fun mdnsInstanceName(service: String = SERVICE_TYPE): String {
    val clean = deviceId.replace(".", "").take(12)
    return "SnuggleMusix-$clean.$service"
  }

  private fun mdnsHostName(): String {
    val clean = deviceId.replace(".", "").take(12)
    return "snugglemusix-$clean.local."
  }

  private fun sendMdnsQuery() {
    val sock = mdnsSocket ?: return
    val maddr = InetAddress.getByName(MDNS_GROUP)
    for (svc in listOf(SERVICE_TYPE, ALT_SERVICE_TYPE)) {
      val pkt = buildPtrQuery(svc)
      sendMulticastPacket(sock, pkt, maddr, MDNS_PORT)
    }
  }

  private fun sendMdnsAnnounce() {
    val sock = mdnsSocket ?: return
    val primary = primaryWifiOrPhysicalInterface() ?: return
    val ip = primary.first
    val maddr = InetAddress.getByName(MDNS_GROUP)
    val txt = mapOf(
      "id" to deviceId,
      "name" to deviceName,
      "platform" to "desktop",
      "ip" to ip.hostAddress,
      "version" to "1",
    )
    val pkt = buildServiceResponse(SERVICE_TYPE, mdnsInstanceName(SERVICE_TYPE), mdnsHostName(), localPort, ip, txt)
    sendMulticastPacket(sock, pkt, maddr, MDNS_PORT)
  }

  private fun sendMulticastPacket(sock: MulticastSocket, bytes: ByteArray, dst: InetAddress, port: Int) {
    val primary = primaryWifiOrPhysicalInterface()
    runCatching {
      if (primary != null) sock.setNetworkInterface(primary.second)
      sock.timeToLive = 255
      sock.send(DatagramPacket(bytes, bytes.size, dst, port))
    }.onFailure { err ->
      println("[SnuggleConnect] mDNS send failed: ${err.message}")
    }
  }

  private fun pruneExpiredPeers() {
    val now = System.currentTimeMillis()
    val removed = peerMap.entries.removeIf { now - it.value.lastSeenMs > PEER_EXPIRY_MS }
    if (removed) publishPeers()
  }

  private fun handleMdnsPacket(src: InetAddress?, data: ByteArray) {
    if (data.size < 12) return
    val flags = ((data[2].toInt() and 0xFF) shl 8) or (data[3].toInt() and 0xFF)
    val isResponse = (flags and 0x8000) != 0
    val qd = ((data[4].toInt() and 0xFF) shl 8) or (data[5].toInt() and 0xFF)
    val an = ((data[6].toInt() and 0xFF) shl 8) or (data[7].toInt() and 0xFF)
    val ns = ((data[8].toInt() and 0xFF) shl 8) or (data[9].toInt() and 0xFF)
    val ar = ((data[10].toInt() and 0xFF) shl 8) or (data[11].toInt() and 0xFF)

    var off = 12
    val questions = mutableListOf<String>()
    for (i in 0 until qd) {
      val (name, next) = decodeDnsName(data, off) ?: return
      if (next + 4 > data.size) return
      questions.add(name.lowercase())
      off = next + 4
    }

    if (!isResponse) {
      if (questions.any { it == SERVICE_TYPE || it == ALT_SERVICE_TYPE || it == mdnsInstanceName().lowercase() || it == mdnsHostName().lowercase() }) {
        scope.launch { sendMdnsAnnounce() }
      }
      return
    }

    val now = System.currentTimeMillis()
    val selfIp = primaryWifiOrPhysicalInterface()?.first?.hostAddress

    fun readRRs(count: Int) {
      for (i in 0 until count) {
        val (name, next) = decodeDnsName(data, off) ?: return
        if (next + 10 > data.size) return
        val rtype = ((data[next].toInt() and 0xFF) shl 8) or (data[next + 1].toInt() and 0xFF)
        val rdlen = ((data[next + 8].toInt() and 0xFF) shl 8) or (data[next + 9].toInt() and 0xFF)
        val rstart = next + 10
        val rend = rstart + rdlen
        if (rend > data.size) return
        val lowName = name.lowercase()
        when (rtype) {
          DNS_TYPE_A -> if (rdlen == 4) {
            val ipStr = InetAddress.getByAddress(data.copyOfRange(rstart, rend)).hostAddress
            hostIPs[lowName] = ipStr
          }
          DNS_TYPE_PTR -> if (lowName == SERVICE_TYPE || lowName == ALT_SERVICE_TYPE) {
            val (target, _) = decodeDnsName(data, rstart) ?: (null to 0)
            if (!target.isNullOrBlank()) {
              val key = target.lowercase()
              val pp = byInst.getOrPut(key) { PartialPeer(target) }
              pp.seenAtMs = now
            }
          }
          DNS_TYPE_SRV -> if ((lowName.endsWith(SERVICE_TYPE) || lowName.endsWith(ALT_SERVICE_TYPE)) && rdlen >= 6) {
            val port = ((data[rstart + 4].toInt() and 0xFF) shl 8) or (data[rstart + 5].toInt() and 0xFF)
            val (target, _) = decodeDnsName(data, rstart + 6) ?: (null to 0)
            val pp = byInst.getOrPut(lowName) { PartialPeer(name) }
            if (!target.isNullOrBlank()) pp.target = target.lowercase()
            pp.port = port
            pp.seenAtMs = now
          }
          DNS_TYPE_TXT -> if (lowName.endsWith(SERVICE_TYPE) || lowName.endsWith(ALT_SERVICE_TYPE)) {
            val pp = byInst.getOrPut(lowName) { PartialPeer(name) }
            var ti = rstart
            while (ti < rend) {
              val l = data[ti].toInt() and 0xFF
              ti++
              if (l == 0 || ti + l > rend) break
              val kv = String(data, ti, l, StandardCharsets.UTF_8)
              ti += l
              val eq = kv.indexOf('=')
              if (eq > 0) pp.txt[kv.substring(0, eq)] = kv.substring(eq + 1)
            }
            pp.seenAtMs = now
          }
        }
        off = rend
      }
    }

    if (an > 0) readRRs(an)
    if (ns > 0) readRRs(ns)
    if (ar > 0) readRRs(ar)

    var changed = false
    for (pp in byInst.values) {
      if (pp.port <= 0) continue
      val host = pp.txt["ip"]?.takeIf { it.isNotBlank() }
        ?: hostIPs[pp.target]?.takeIf { it.isNotBlank() }
        ?: (src as? Inet4Address)?.hostAddress?.takeIf { it != selfIp }
        ?: continue
      val id = pp.txt["id"]?.takeIf { it.isNotBlank() } ?: pp.instance
      if (id == deviceId) continue
      val name = pp.txt["name"]?.takeIf { it.isNotBlank() } ?: pp.instance.removeSuffix(".$SERVICE_TYPE").removeSuffix(".$ALT_SERVICE_TYPE")
      val platform = pp.txt["platform"]?.takeIf { it.isNotBlank() } ?: "android"
      val prev = peerMap[id]
      val peer = SnuggleConnectPeer(id, name, platform, host, pp.port, now)
      if (prev == null || prev.host != peer.host || prev.port != peer.port || prev.name != peer.name) {
        changed = true
        println("[SnuggleConnect] mDNS resolved peer '$name' ($id, $platform) -> $host:${pp.port}")
      }
      peerMap[id] = peer
    }
    if (changed) publishPeers()
  }

  private fun encodeDnsName(out: ByteArrayOutputStream, rawName: String) {
    val clean = rawName.trimEnd('.')
    if (clean.isEmpty()) {
      out.write(0); return
    }
    for (label in clean.split('.')) {
      val b = label.toByteArray(StandardCharsets.UTF_8).let { if (it.size > 63) it.copyOf(63) else it }
      out.write(b.size)
      out.write(b)
    }
    out.write(0)
  }

  private fun decodeDnsName(data: ByteArray, startOff: Int): Pair<String, Int>? {
    val labels = mutableListOf<String>()
    var cur = startOff
    var jumped = false
    var nextOff = startOff
    var guard = 0
    while (cur < data.size && guard++ < 64) {
      val b = data[cur].toInt() and 0xFF
      if (b == 0) {
        if (!jumped) nextOff = cur + 1
        break
      }
      if ((b and 0xC0) == 0xC0) {
        if (cur + 1 >= data.size) return null
        val ptr = ((b and 0x3F) shl 8) or (data[cur + 1].toInt() and 0xFF)
        if (!jumped) {
          nextOff = cur + 2
          jumped = true
        }
        cur = ptr
        continue
      }
      cur++
      if (cur + b > data.size) return null
      labels.add(String(data, cur, b, StandardCharsets.UTF_8))
      cur += b
    }
    val res = if (labels.isEmpty()) "." else labels.joinToString(".") + "."
    return res to nextOff
  }

  private fun writeU16(out: ByteArrayOutputStream, v: Int) {
    out.write((v ushr 8) and 0xFF)
    out.write(v and 0xFF)
  }

  private fun writeU32(out: ByteArrayOutputStream, v: Int) {
    out.write((v ushr 24) and 0xFF)
    out.write((v ushr 16) and 0xFF)
    out.write((v ushr 8) and 0xFF)
    out.write(v and 0xFF)
  }

  private fun buildPtrQuery(service: String): ByteArray {
    val out = ByteArrayOutputStream()
    writeU16(out, 0); writeU16(out, 0); writeU16(out, 1); writeU16(out, 0); writeU16(out, 0); writeU16(out, 0)
    encodeDnsName(out, service)
    writeU16(out, DNS_TYPE_PTR)
    writeU16(out, DNS_CLASS_IN)
    return out.toByteArray()
  }

  private fun buildServiceResponse(service: String, instance: String, host: String, port: Int, ip: Inet4Address, txt: Map<String, String>): ByteArray {
    val out = ByteArrayOutputStream()
    writeU16(out, 0); writeU16(out, 0x8400); writeU16(out, 0); writeU16(out, 4); writeU16(out, 0); writeU16(out, 0)

    fun writeRR(name: String, rtype: Int, rclass: Int, ttl: Int, rdata: ByteArray) {
      encodeDnsName(out, name)
      writeU16(out, rtype); writeU16(out, rclass); writeU32(out, ttl); writeU16(out, rdata.size)
      out.write(rdata)
    }

    val ptr = ByteArrayOutputStream().also { encodeDnsName(it, instance) }.toByteArray()
    writeRR(service, DNS_TYPE_PTR, DNS_CLASS_IN, DEFAULT_TTL, ptr)

    val srv = ByteArrayOutputStream().apply {
      writeU16(this, 0); writeU16(this, 0); writeU16(this, port)
      encodeDnsName(this, host)
    }.toByteArray()
    writeRR(instance, DNS_TYPE_SRV, DNS_CLASS_IN or 0x8000, DEFAULT_TTL, srv)

    val txtBuf = ByteArrayOutputStream()
    for ((k, v) in txt) {
      val entry = "$k=$v".toByteArray(StandardCharsets.UTF_8).let { if (it.size > 255) it.copyOf(255) else it }
      txtBuf.write(entry.size)
      txtBuf.write(entry)
    }
    if (txtBuf.size() == 0) txtBuf.write(0)
    writeRR(instance, DNS_TYPE_TXT, DNS_CLASS_IN or 0x8000, DEFAULT_TTL, txtBuf.toByteArray())

    writeRR(host, DNS_TYPE_A, DNS_CLASS_IN or 0x8000, DEFAULT_TTL, ip.address)
    return out.toByteArray()
  }

  // --- Secondary UDP 45679 Discovery ---

  private fun startUdpDiscovery() {
    udpBroadcastJob?.cancel()
    udpListenJob?.cancel()
    udpBroadcastJob = scope.launch {
      while (isActive && running) {
        sendUdpBeaconOnce()
        val ips = collectAllValidLanIPv4s().map { it.first.hostAddress }
        if (ips.isNotEmpty()) _state.update { it.copy(localIps = ips) }
        delay(2500L)
      }
    }
    udpListenJob = scope.launch {
      runCatching {
        val sock = DatagramSocket(null).apply {
          reuseAddress = true
          soTimeout = 2000
          bind(InetSocketAddress("0.0.0.0", UDP_DISCOVERY_PORT))
        }
        udpSocket = sock
        val buf = ByteArray(2048)
        while (isActive && running) {
          val pkt = DatagramPacket(buf, buf.size)
          val ok = runCatching { sock.receive(pkt); true }.getOrDefault(false)
          if (!ok) continue
          runCatching {
            val raw = String(pkt.data, pkt.offset, pkt.length, StandardCharsets.UTF_8)
            val obj = json.parseToJsonElement(raw).jsonObject
            if (obj["type"]?.jsonPrimitive?.contentOrNull != UDP_SERVICE_TYPE) return@runCatching
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@runCatching
            if (id == deviceId) return@runCatching
            val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: "Snuggle Device"
            val platform = obj["platform"]?.jsonPrimitive?.contentOrNull ?: "android"
            val port = obj["port"]?.jsonPrimitive?.intOrNull ?: PREFERRED_ANDROID_PORT
            val host = pkt.address?.hostAddress ?: return@runCatching
            peerMap[id] = SnuggleConnectPeer(id, name, platform, host, port, System.currentTimeMillis())
            publishPeers()
          }
        }
      }
    }
  }

  private fun sendUdpBeaconOnce() {
    runCatching {
      val payload = buildJsonObject {
        put("type", UDP_SERVICE_TYPE)
        put("id", deviceId)
        put("name", deviceName)
        put("platform", "desktop")
        put("port", localPort)
      }.toString().toByteArray(StandardCharsets.UTF_8)
      DatagramSocket().use { sock ->
        sock.broadcast = true
        val targets = buildSet {
          add(InetAddress.getByName("255.255.255.255"))
          collectAllValidLanIPv4s().forEach { (_, _, bcast) -> if (bcast != null) add(bcast) }
        }
        targets.forEach { addr ->
          runCatching { sock.send(DatagramPacket(payload, payload.size, addr, UDP_DISCOVERY_PORT)) }
        }
      }
    }
  }

  // --- Optional Authorized ADB Bridge ---

  private fun startAdbBridge() {
    adbJob?.cancel()
    adbJob = scope.launch {
      val localApp = System.getenv("LOCALAPPDATA").orEmpty()
      val adbFile = listOf(
        File(localApp, "Android\\Sdk\\platform-tools\\adb.exe"),
      ).firstOrNull { it.isFile } ?: return@launch

      while (isActive && running) {
        runCatching {
          val devProc = ProcessBuilder(adbFile.absolutePath, "devices").redirectErrorStream(true).start()
          val out = devProc.inputStream.bufferedReader().readText()
          devProc.waitFor()
          val hasAuthorized = out.lines().any { it.trim().endsWith("\tdevice") || it.contains(" device") && !it.startsWith("List") }
          if (hasAuthorized) {
            ProcessBuilder(adbFile.absolutePath, "reverse", "tcp:$localPort", "tcp:$localPort").start().waitFor()
            ProcessBuilder(adbFile.absolutePath, "forward", "tcp:$PREFERRED_ANDROID_PORT", "tcp:$PREFERRED_ANDROID_PORT").start().waitFor()
          }
        }
        delay(12_000L)
      }
    }
  }

  private fun publishPeers() {
    val now = System.currentTimeMillis()
    val list = peerMap.values.filter { now - it.lastSeenMs <= PEER_EXPIRY_MS }.sortedBy { it.name.lowercase() }
    _state.update { st ->
      st.copy(
        peers = list,
        statusMessage = when {
          st.paired -> "Paired with ${st.pairedPeerName}"
          list.isNotEmpty() -> "${list.size} Snuggle device(s) discovered"
          else -> "Discovering via mDNS 5353 (${st.localIps.firstOrNull() ?: "local"}:$localPort)"
        },
      )
    }
  }

  // --- Raw ServerSocket HTTP/1.1 Server (`45871` preferred) ---

  private suspend fun handleHttpClient(socket: Socket) {
    try {
      socket.use { sock ->
        sock.soTimeout = 5000
        val input = BufferedInputStream(sock.getInputStream())
        val requestLine = readHttpLine(input) ?: return
        val parts = requestLine.split(" ")
        if (parts.size < 2) return
        val method = parts[0].uppercase()
        val path = parts[1].substringBefore("?")
        var contentLength = 0
        var authHeader: String? = null
        var encHeader: String? = null
        while (true) {
          val h = readHttpLine(input) ?: break
          if (h.isEmpty()) break
          when {
            h.startsWith("Content-Length:", ignoreCase = true) ->
              contentLength = h.substringAfter(":").trim().toIntOrNull() ?: 0
            h.startsWith("Authorization:", ignoreCase = true) ->
              authHeader = h.substringAfter(":").trim()
            h.startsWith("X-Snuggle-Enc:", ignoreCase = true) ->
              encHeader = h.substringAfter(":").trim()
          }
        }
        val rawBytes = if (contentLength in 1..4_194_304) {
          ByteArray(contentLength).also { buf ->
            var read = 0
            while (read < contentLength) {
              val n = input.read(buf, read, contentLength - read)
              if (n <= 0) break
              read += n
            }
          }
        } else ByteArray(0)
        val rawBody = String(rawBytes, StandardCharsets.UTF_8)

        val isOpenEndpoint = path == "/v1/state" || path == "/v1/pair/start" || path == "/v1/pair/verify"
        if (!isOpenEndpoint) {
          val tok = pairToken
          val provided = authHeader?.removePrefix("Bearer ")?.trim().orEmpty()
          if (tok.isBlank() || !MessageDigest.isEqual(provided.toByteArray(StandardCharsets.UTF_8), tok.toByteArray(StandardCharsets.UTF_8))) {
            writeHttpResponse(sock, 401, "Unauthorized", """{"error":"unauthorized"}""")
            return
          }
        }

        val bodyStr = if (!isOpenEndpoint && encHeader == "aes-256-gcm" && pairToken.isNotBlank() && rawBody.isNotBlank()) {
          decryptEnvelope(rawBody, pairToken) ?: rawBody
        } else rawBody

        val respJson: String = when {
          method == "GET" && path == "/v1/state" -> localStateJson()
          method == "POST" && path == "/v1/pair/start" -> {
            val obj = json.parseToJsonElement(bodyStr).jsonObject
            val id = obj["deviceId"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val name = obj["deviceName"]?.jsonPrimitive?.contentOrNull ?: "Snuggle Device"
            val plat = obj["platform"]?.jsonPrimitive?.contentOrNull ?: "android"
            val host = obj["host"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
              ?: sock.inetAddress?.hostAddress ?: "127.0.0.1"
            val port = obj["port"]?.jsonPrimitive?.intOrNull ?: PREFERRED_ANDROID_PORT
            if (id.isNotBlank()) {
              peerMap[id] = SnuggleConnectPeer(id, name, plat, host, port, System.currentTimeMillis())
              publishPeers()
            }
            """{"ok":true}"""
          }
          method == "POST" && path == "/v1/pair/verify" -> handleIncomingPairVerify(bodyStr, sock.inetAddress?.hostAddress ?: "127.0.0.1")
          method == "POST" && path == "/v1/pair/unpair" -> {
            clearPairing("Unpaired by remote device")
            """{"ok":true}"""
          }
          method == "POST" && path == "/v1/control" -> {
            val obj = json.parseToJsonElement(bodyStr).jsonObject
            val action = obj["action"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val pos = obj["positionMs"]?.jsonPrimitive?.longOrNull
            val vol = obj["volume"]?.jsonPrimitive?.floatOrNull
            withContext(Dispatchers.Main.immediate) { onRemoteControl?.invoke(action, pos, vol) }
            localStateJson()
          }
          method == "POST" && path == "/v1/handoff" -> {
            val obj = json.parseToJsonElement(bodyStr).jsonObject
            val arr = obj["items"]?.jsonArray ?: obj["queue"]?.jsonArray ?: JsonArray(emptyList())
            val queue = arr.mapNotNull { it.jsonObject.toTrack() }
            val idx = obj["index"]?.jsonPrimitive?.intOrNull ?: 0
            val pos = obj["positionMs"]?.jsonPrimitive?.longOrNull ?: 0L
            val playing = obj["playImmediately"]?.jsonPrimitive?.booleanOrNull
              ?: obj["playing"]?.jsonPrimitive?.booleanOrNull ?: true
            val cur = queue.getOrNull(idx) ?: queue.firstOrNull()
            withContext(Dispatchers.Main.immediate) { onHandoff?.invoke(cur, queue, pos, playing) }
            localStateJson()
          }
          method == "POST" && path == "/v1/sync" -> buildLocalSyncReplyJson()
          method == "POST" && path == "/v1/episodes/sync" -> """{"episodes":[]}"""
          else -> {
            writeHttpResponse(sock, 404, "Not Found", """{"error":"not found"}""")
            return
          }
        }

        val encryptOut = !isOpenEndpoint && encHeader == "aes-256-gcm" && pairToken.isNotBlank()
        val finalOut = if (encryptOut) encryptEnvelope(respJson, pairToken) else respJson
        writeHttpResponse(sock, 200, "OK", finalOut, encrypted = encryptOut)
      }
    } catch (_: Exception) {
    }
  }

  private fun handleIncomingPairVerify(bodyStr: String, remoteIp: String): String {
    val now = System.currentTimeMillis()
    if (now - verifyWindowStartMs > 60_000L) {
      verifyWindowStartMs = now
      verifyFailures = 0
    }
    if (verifyFailures >= 5) {
      return """{"ok":false,"error":"Too many pairing attempts. Wait 60 seconds."}"""
    }
    val obj = json.parseToJsonElement(bodyStr).jsonObject
    val pId = obj["deviceId"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val pName = obj["deviceName"]?.jsonPrimitive?.contentOrNull ?: "Snuggle Device"
    val code = obj["code"]?.jsonPrimitive?.contentOrNull.orEmpty()
    if (activeCode.isBlank() || now > activeCodeExpMs) {
      verifyFailures++
      return """{"ok":false,"error":"Code expired. Generate a new code on Desktop."}"""
    }
    if (code.trim() != activeCode) {
      verifyFailures++
      return """{"ok":false,"error":"Incorrect 6-digit code."}"""
    }
    verifyFailures = 0
    val tok = UUID.randomUUID().toString().replace("-", "")
    pairToken = tok
    val p = peerMap[pId]
    val pHost = p?.host ?: remoteIp
    val pPort = p?.port ?: PREFERRED_ANDROID_PORT
    activeCode = ""
    activeCodeExpMs = 0L
    _state.update {
      it.copy(
        pairingCode = "",
        pairingExpiresAtMs = 0L,
        paired = true,
        pairedPeerId = pId,
        pairedPeerName = pName,
        pairedPeerHost = pHost,
        pairedPeerPort = pPort,
        statusMessage = "Paired with $pName",
      )
    }
    savePersisted()
    return buildJsonObject { put("ok", true); put("pairToken", tok) }.toString()
  }

  private fun readHttpLine(input: BufferedInputStream): String? {
    val out = ByteArrayOutputStream()
    while (true) {
      val b = input.read()
      if (b == -1) return if (out.size() == 0) null else out.toString(StandardCharsets.UTF_8.name())
      if (b == '\n'.code) break
      if (b != '\r'.code) out.write(b)
    }
    return out.toString(StandardCharsets.UTF_8.name())
  }

  private fun writeHttpResponse(socket: Socket, code: Int, status: String, body: String, encrypted: Boolean = false) {
    val bytes = body.toByteArray(StandardCharsets.UTF_8)
    val encLine = if (encrypted) "X-Snuggle-Enc: aes-256-gcm\r\n" else ""
    val header =
      "HTTP/1.1 $code $status\r\n" +
        "Content-Type: application/json\r\n" +
        encLine +
        "Content-Length: ${bytes.size}\r\n" +
        "Connection: close\r\n\r\n"
    val out = BufferedOutputStream(socket.getOutputStream())
    out.write(header.toByteArray(StandardCharsets.US_ASCII))
    out.write(bytes)
    out.flush()
  }

  private fun JsonObject.toTrack(): SnuggleTrack? {
    val id = (this["videoId"] ?: this["id"])?.jsonPrimitive?.contentOrNull ?: return null
    return SnuggleTrack(
      id = id,
      title = this["title"]?.jsonPrimitive?.contentOrNull ?: "Track",
      artist = this["artist"]?.jsonPrimitive?.contentOrNull ?: "Artist",
      album = this["album"]?.jsonPrimitive?.contentOrNull,
      durationSec = this["durationSec"]?.jsonPrimitive?.intOrNull,
      thumbnailUrl = (this["thumbnail"] ?: this["thumbnailUrl"])?.jsonPrimitive?.contentOrNull,
    )
  }

  private fun localStateJson(): String {
    val pb = latestPlayback
    return buildJsonObject {
      put("deviceId", deviceId)
      put("deviceName", deviceName)
      put("platform", "desktop")
      put("playing", pb.isPlaying)
      put("volume", pb.volume.toDouble())
      put("positionMs", pb.positionMs)
      put("durationMs", pb.durationMs)
      put("index", pb.currentIndex.coerceAtLeast(0))
      put("shuffle", pb.shuffleEnabled)
      put("repeat", pb.repeatMode.name.lowercase())
      pb.currentTrack?.let { t ->
        putJsonObject("current") {
          put("videoId", t.id); put("title", t.title); put("artist", t.artist)
          put("durationSec", t.durationSec ?: 0)
          t.thumbnailUrl?.let { put("thumbnail", it) }
        }
      }
      putJsonArray("queue") {
        pb.queue.take(50).forEach { t ->
          addJsonObject {
            put("videoId", t.id); put("title", t.title); put("artist", t.artist)
            put("durationSec", t.durationSec ?: 0)
            t.thumbnailUrl?.let { put("thumbnail", it) }
          }
        }
      }
      putJsonArray("episodes") {}
      put("updatedAt", System.currentTimeMillis())
    }.toString()
  }

  private fun buildLocalSyncReplyJson(): String = buildJsonObject {
    put("senderId", deviceId)
    put("senderName", deviceName)
    put("sentAtMs", System.currentTimeMillis())
    putJsonArray("localPlaylists") {
      latestPlaylists.forEach { pl ->
        addJsonObject {
          put("syncId", "local:${pl.id}")
          put("title", pl.name)
          putJsonArray("tracks") {
            pl.tracks.forEach { t ->
              addJsonObject {
                put("videoId", t.id); put("title", t.title); put("artist", t.artist)
                put("durationSec", t.durationSec ?: 0)
                t.thumbnailUrl?.let { put("thumbnail", it) }
              }
            }
          }
        }
      }
    }
  }.toString()

  override suspend fun generatePairingCode(): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
    val code = (100_000 + SecureRandom().nextInt(900_000)).toString()
    val exp = System.currentTimeMillis() + 60_000L
    activeCode = code
    activeCodeExpMs = exp
    _state.update { it.copy(pairingCode = code, pairingExpiresAtMs = exp, statusMessage = "Enter code $code on your phone") }
    Result.success(code to exp)
  }

  override suspend fun pairWithPeer(peer: SnuggleConnectPeer, code: String): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      val payload = buildJsonObject {
        put("deviceId", deviceId)
        put("deviceName", deviceName)
        put("code", code.trim())
      }.toString()
      val req = HttpRequest.newBuilder(URI("http://${peer.host}:${peer.port}/v1/pair/verify"))
        .header("Content-Type", "application/json")
        .timeout(Duration.ofSeconds(4))
        .POST(HttpRequest.BodyPublishers.ofString(payload))
        .build()
      val resp = http.send(req, HttpResponse.BodyHandlers.ofString())
      if (resp.statusCode() !in 200..299) error("Pairing rejected (${resp.statusCode()})")
      val obj = json.parseToJsonElement(resp.body()).jsonObject
      val ok = obj["ok"]?.jsonPrimitive?.booleanOrNull == true || obj["paired"]?.jsonPrimitive?.booleanOrNull == true
      if (!ok) error(obj["error"]?.jsonPrimitive?.contentOrNull ?: "Invalid or expired code")
      val tok = obj["pairToken"]?.jsonPrimitive?.contentOrNull ?: obj["token"]?.jsonPrimitive?.contentOrNull.orEmpty()
      if (tok.isBlank()) error("Peer did not issue a pairing token")
      pairToken = tok
      _state.update {
        it.copy(
          paired = true,
          pairedPeerId = peer.id,
          pairedPeerName = peer.name,
          pairedPeerHost = peer.host,
          pairedPeerPort = peer.port,
          statusMessage = "Paired with ${peer.name}",
        )
      }
      savePersisted()
      Unit
    }
  }

  override suspend fun unpair(): Unit = withContext(Dispatchers.IO) {
    val st = _state.value
    if (st.pairedPeerHost.isNotBlank() && st.pairedPeerPort > 0) {
      runCatching {
        postToPeer(st.pairedPeerHost, st.pairedPeerPort, "/v1/pair/unpair", buildJsonObject { put("deviceId", deviceId) }.toString())
      }
    }
    clearPairing("Unpaired — access revoked")
  }

  private fun clearPairing(msg: String) {
    pairToken = ""
    _state.update {
      it.copy(
        paired = false,
        pairedPeerId = "",
        pairedPeerName = "",
        pairedPeerHost = "",
        pairedPeerPort = 0,
        activeOutputIsRemote = false,
        statusMessage = msg,
      )
    }
    savePersisted()
  }

  override suspend fun syncPlaylists(playlists: List<SnuggleUserPlaylist>): Result<List<SnuggleUserPlaylist>> = withContext(Dispatchers.IO) {
    latestPlaylists = playlists
    val st = _state.value
    if (!st.paired || st.pairedPeerHost.isBlank()) return@withContext Result.failure(IllegalStateException("Not paired"))
    runCatching {
      val respStr = postToPeer(st.pairedPeerHost, st.pairedPeerPort, "/v1/sync", buildLocalSyncReplyJson())
      val obj = json.parseToJsonElement(respStr).jsonObject
      val arr = obj["localPlaylists"]?.jsonArray ?: obj["playlists"]?.jsonArray ?: JsonArray(emptyList())
      arr.map { el ->
        val p = el.jsonObject
        SnuggleUserPlaylist(
          id = p["syncId"]?.jsonPrimitive?.contentOrNull?.removePrefix("local:") ?: "sync_${System.currentTimeMillis()}",
          name = (p["title"] ?: p["name"])?.jsonPrimitive?.contentOrNull ?: "Playlist",
          tracks = p["tracks"]?.jsonArray.orEmpty().mapNotNull { it.jsonObject.toTrack() },
        )
      }
    }
  }

  override suspend fun handoffPlayback(playback: SnugglePlaybackState): Result<Unit> = withContext(Dispatchers.IO) {
    val st = _state.value
    if (!st.paired || st.pairedPeerHost.isBlank()) return@withContext Result.failure(IllegalStateException("Not paired"))
    runCatching {
      val body = buildJsonObject {
        put("index", playback.currentIndex.coerceAtLeast(0))
        put("positionMs", playback.positionMs.coerceAtLeast(0L))
        put("playImmediately", true)
        putJsonArray("items") {
          playback.queue.take(50).forEach { t ->
            addJsonObject {
              put("videoId", t.id); put("title", t.title); put("artist", t.artist)
              put("durationSec", t.durationSec ?: 0)
              t.thumbnailUrl?.let { put("thumbnail", it) }
            }
          }
        }
      }.toString()
      postToPeer(st.pairedPeerHost, st.pairedPeerPort, "/v1/handoff", body)
      _state.update { it.copy(activeOutputIsRemote = true, statusMessage = "Playing on ${it.pairedPeerName}") }
      Unit
    }
  }

  override suspend fun sendRemoteControl(action: String, positionMs: Long?, volume: Float?): Result<Unit> =
    withContext(Dispatchers.IO) {
      val st = _state.value
      if (!st.paired || st.pairedPeerHost.isBlank()) return@withContext Result.failure(IllegalStateException("Not paired"))
      runCatching {
        val body = buildJsonObject {
          put("action", action)
          put("controllerPeerId", deviceId)
          positionMs?.let { put("positionMs", it) }
          volume?.let { put("volume", it.toDouble()) }
        }.toString()
        postToPeer(st.pairedPeerHost, st.pairedPeerPort, "/v1/control", body)
        Unit
      }
    }

  private fun postToPeer(host: String, port: Int, path: String, plainJson: String): String {
    val tok = pairToken
    val useEnc = tok.isNotBlank()
    val payload = if (useEnc) encryptEnvelope(plainJson, tok) else plainJson
    val builder = HttpRequest.newBuilder(URI("http://$host:$port$path"))
      .header("Content-Type", "application/json")
      .timeout(Duration.ofSeconds(4))
      .POST(HttpRequest.BodyPublishers.ofString(payload))
    if (useEnc) {
      builder.header("Authorization", "Bearer $tok")
      builder.header("X-Snuggle-Enc", "aes-256-gcm")
    }
    val resp = http.send(builder.build(), HttpResponse.BodyHandlers.ofString())
    if (resp.statusCode() !in 200..299) error("HTTP ${resp.statusCode()}")
    val raw = resp.body()
    val enc = resp.headers().firstValue("X-Snuggle-Enc").orElse("")
    return if (enc == "aes-256-gcm" && tok.isNotBlank()) decryptEnvelope(raw, tok) ?: raw else raw
  }

  private fun deriveAesKey(token: String): SecretKeySpec {
    val hash = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(StandardCharsets.UTF_8))
    return SecretKeySpec(hash, "AES")
  }

  private fun encryptEnvelope(plain: String, token: String): String {
    val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, deriveAesKey(token), GCMParameterSpec(128, iv))
    val ct = cipher.doFinal(plain.toByteArray(StandardCharsets.UTF_8))
    return buildJsonObject {
      put("iv", Base64.getEncoder().encodeToString(iv))
      put("ct", Base64.getEncoder().encodeToString(ct))
    }.toString()
  }

  private fun decryptEnvelope(raw: String, token: String): String? = runCatching {
    val obj = json.parseToJsonElement(raw).jsonObject
    val iv = Base64.getDecoder().decode(obj["iv"]!!.jsonPrimitive.content)
    val ct = Base64.getDecoder().decode(obj["ct"]!!.jsonPrimitive.content)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, deriveAesKey(token), GCMParameterSpec(128, iv))
    String(cipher.doFinal(ct), StandardCharsets.UTF_8)
  }.getOrNull()

  override fun setOutputRemote(remote: Boolean) {
    _state.update {
      it.copy(
        activeOutputIsRemote = remote && it.paired,
        statusMessage = if (remote && it.paired) "Controlling ${it.pairedPeerName}" else "Playing on This Device",
      )
    }
  }

  override fun updateLocalState(playback: SnugglePlaybackState) {
    latestPlayback = playback
  }

  override fun setOnIncomingHandoff(listener: (SnuggleTrack?, List<SnuggleTrack>, Long, Boolean) -> Unit) {
    onHandoff = listener
  }

  override fun setOnRemoteControl(listener: (action: String, positionMs: Long?, volume: Float?) -> Unit) {
    onRemoteControl = listener
  }

  override fun stop() {
    running = false
    mdnsActive = false
    mdnsRecvJob?.cancel()
    mdnsLoopJob?.cancel()
    udpBroadcastJob?.cancel()
    udpListenJob?.cancel()
    adbJob?.cancel()
    serverJob?.cancel()
    runCatching { mdnsSocket?.close() }
    runCatching { udpSocket?.close() }
    runCatching { serverSocket?.close() }
  }
}
