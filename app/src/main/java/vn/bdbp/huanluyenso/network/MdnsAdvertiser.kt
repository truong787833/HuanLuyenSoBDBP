package vn.bdbp.huanluyenso.network

import android.content.Context
import android.net.wifi.WifiManager
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Bộ quảng bá tên miền nội bộ mDNS (RFC 6762) cho `huanluyenso.local`.
 * Hoạt động hoàn toàn offline trên mạng LAN / Wi-Fi / Hotspot (khi thiết bị cho phép multicast),
 * chạy song song và không ảnh hưởng tới truy cập bằng IP gốc.
 */
class MdnsAdvertiser(private val context: Context) {

    companion object {
        const val MDNS_HOSTNAME = "huanluyenso.local"
        private const val MDNS_ADDRESS = "224.0.0.251"
        private const val MDNS_PORT = 5353
        private const val DNS_TYPE_A = 1
        private const val DNS_TYPE_ANY = 255
        private const val DNS_TTL_SECONDS = 120
        private const val ANNOUNCE_INTERVAL_MS = 5000L

        fun buildFixedDomainUrl(port: Int): String =
            if (port == 80) "http://$MDNS_HOSTNAME" else "http://$MDNS_HOSTNAME:$port"
    }

    private val running = AtomicBoolean(false)
    private var socket: MulticastSocket? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var workerThread: Thread? = null

    fun start() {
        if (!running.compareAndSet(false, true)) return

        try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wm?.createMulticastLock("HuanLuyenSoBDBP::MdnsLock")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {
        }

        workerThread = Thread({
            try {
                val multicastGroup = InetAddress.getByName(MDNS_ADDRESS)
                var boundPort5353 = false
                val sock = try {
                    MulticastSocket(null).apply {
                        reuseAddress = true
                        soTimeout = 1500
                        timeToLive = 255
                        bind(InetSocketAddress(MDNS_PORT))
                        boundPort5353 = true
                    }
                } catch (_: Exception) {
                    // Nếu cổng 5353 đã bị hệ thống chiếm giữ, dùng cổng tạm để vẫn gửi quảng bá định kỳ
                    MulticastSocket(0).apply {
                        soTimeout = 1500
                        timeToLive = 255
                    }
                }
                socket = sock

                if (boundPort5353) {
                    joinActiveInterfaces(sock, multicastGroup)
                }
                sendAnnouncementsOnAllLocalInterfaces(sock, multicastGroup)

                var lastAnnounceAt = System.currentTimeMillis()
                val buffer = ByteArray(1500)
                while (running.get()) {
                    val now = System.currentTimeMillis()
                    if (now - lastAnnounceAt >= ANNOUNCE_INTERVAL_MS) {
                        sendAnnouncementsOnAllLocalInterfaces(sock, multicastGroup)
                        lastAnnounceAt = now
                    }
                    if (!boundPort5353) {
                        try {
                            Thread.sleep(1000L)
                        } catch (_: InterruptedException) {
                            break
                        }
                        continue
                    }
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        sock.receive(packet)
                        handleIncomingPacket(sock, multicastGroup, packet)
                    } catch (_: java.net.SocketTimeoutException) {
                        // Tiếp tục vòng lặp kiểm tra running & gửi quảng bá định kỳ
                    } catch (_: Exception) {
                        if (!running.get()) break
                    }
                }
            } catch (_: Exception) {
                // Một số thiết bị/ROM có thể khóa multicast — bỏ qua an toàn để không ảnh hưởng HTTP server
            } finally {
                closeSocketQuietly()
            }
        }, "HuanLuyenMdnsThread").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        closeSocketQuietly()
        try {
            workerThread?.interrupt()
        } catch (_: Exception) {
        }
        workerThread = null
        try {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        } catch (_: Exception) {
        }
        multicastLock = null
    }

    private fun closeSocketQuietly() {
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null
    }

    private fun isLocalLanOrHotspotInterface(nif: NetworkInterface): Boolean {
        if (!nif.isUp || nif.isLoopback) return false
        val name = nif.name.orEmpty().lowercase()
        // Bỏ qua cổng mạng di động (4G/5G) để không gửi nhầm mDNS ra ngoài
        if (name.startsWith("rmnet") || name.startsWith("ccmni") || name.startsWith("pdp") || name.startsWith("tun")) {
            return false
        }
        return nif.inetAddresses.toList().any { it is Inet4Address && !it.isLoopbackAddress }
    }

    private fun joinActiveInterfaces(sock: MulticastSocket, group: InetAddress) {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!isLocalLanOrHotspotInterface(nif)) continue
                try {
                    sock.joinGroup(InetSocketAddress(group, MDNS_PORT), nif)
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
            try {
                @Suppress("DEPRECATION")
                sock.joinGroup(group)
            } catch (_: Exception) {
            }
        }
    }

    private fun sendAnnouncementsOnAllLocalInterfaces(sock: MulticastSocket, group: InetAddress) {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!isLocalLanOrHotspotInterface(nif)) continue
                val ipv4 = nif.inetAddresses.toList()
                    .firstOrNull { it is Inet4Address && !it.isLoopbackAddress } as? Inet4Address
                    ?: continue
                val response = buildARecordResponse(ipv4.address)
                try {
                    sock.networkInterface = nif
                    sock.send(DatagramPacket(response, response.size, group, MDNS_PORT))
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun handleIncomingPacket(
        sock: MulticastSocket,
        group: InetAddress,
        packet: DatagramPacket
    ) {
        val data = packet.data
        val length = packet.length
        if (length < 12) return

        val flags = ((data[2].toInt() and 0xFF) shl 8) or (data[3].toInt() and 0xFF)
        if ((flags and 0x8000) != 0) return // Bỏ qua gói tin response

        val qdCount = ((data[4].toInt() and 0xFF) shl 8) or (data[5].toInt() and 0xFF)
        if (qdCount <= 0 || qdCount > 32) return

        var offset = 12
        var wantsOurHost = false

        for (i in 0 until qdCount) {
            val parsed = readDnsName(data, length, offset) ?: return
            val name = parsed.first
            offset = parsed.second
            if (offset + 4 > length) return

            val qtype = ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)
            offset += 4

            if (name.equals(MDNS_HOSTNAME, ignoreCase = true) &&
                (qtype == DNS_TYPE_A || qtype == DNS_TYPE_ANY)
            ) {
                wantsOurHost = true
            }
        }

        if (!wantsOurHost) return

        val (replyIp, replyNif) = pickBestIpAndInterfaceForRequester(packet.address) ?: return
        val response = buildARecordResponse(replyIp.address)

        if (packet.address != null && packet.port > 0) {
            try {
                sock.send(DatagramPacket(response, response.size, packet.address, packet.port))
            } catch (_: Exception) {
            }
        }
        try {
            if (replyNif != null) {
                sock.networkInterface = replyNif
            }
            sock.send(DatagramPacket(response, response.size, group, MDNS_PORT))
        } catch (_: Exception) {
        }
    }

    private fun pickBestIpAndInterfaceForRequester(requester: InetAddress?): Pair<Inet4Address, NetworkInterface?>? {
        val candidates = NetworkUtils.getAvailableIpv4Interfaces()
        if (candidates.isEmpty()) return null

        val reqBytes = (requester as? Inet4Address)?.address
        val chosenIpStr = if (reqBytes != null) {
            candidates.firstOrNull { info ->
                val ipBytes = (InetAddress.getByName(info.ipAddress) as? Inet4Address)?.address
                ipBytes != null &&
                    ipBytes[0] == reqBytes[0] &&
                    ipBytes[1] == reqBytes[1] &&
                    ipBytes[2] == reqBytes[2]
            }?.ipAddress ?: candidates.first().ipAddress
        } else {
            candidates.first().ipAddress
        }

        val chosenAddr = InetAddress.getByName(chosenIpStr) as? Inet4Address ?: return null
        val nif = try {
            NetworkInterface.getByInetAddress(chosenAddr)
        } catch (_: Exception) {
            null
        }
        return chosenAddr to nif
    }

    private fun readDnsName(data: ByteArray, length: Int, startOffset: Int): Pair<String, Int>? {
        val sb = StringBuilder()
        var pos = startOffset
        var jumped = false
        var endOffset = startOffset
        var safety = 0

        while (pos < length && safety++ < 64) {
            val len = data[pos].toInt() and 0xFF
            if (len == 0) {
                if (!jumped) endOffset = pos + 1
                return sb.toString() to endOffset
            }
            if ((len and 0xC0) == 0xC0) {
                if (pos + 1 >= length) return null
                val ptr = ((len and 0x3F) shl 8) or (data[pos + 1].toInt() and 0xFF)
                if (!jumped) endOffset = pos + 2
                jumped = true
                pos = ptr
            } else {
                pos++
                if (pos + len > length) return null
                if (sb.isNotEmpty()) sb.append('.')
                sb.append(String(data, pos, len, StandardCharsets.UTF_8))
                pos += len
            }
        }
        return null
    }

    private fun buildARecordResponse(ipv4Bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(64)
        // Header: ID=0, Flags=0x8400 (QR=1, AA=1), QD=0, AN=1, NS=0, AR=0
        out.write(0x00); out.write(0x00)
        out.write(0x84); out.write(0x00)
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x01)
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x00)

        // Answer NAME: huanluyenso.local
        MDNS_HOSTNAME.split('.').forEach { label ->
            val bytes = label.toByteArray(StandardCharsets.UTF_8)
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0x00)

        // TYPE A (0x0001)
        out.write(0x00); out.write(0x01)
        // CLASS IN + Cache Flush (0x8001)
        out.write(0x80); out.write(0x01)
        // TTL (120s)
        out.write((DNS_TTL_SECONDS ushr 24) and 0xFF)
        out.write((DNS_TTL_SECONDS ushr 16) and 0xFF)
        out.write((DNS_TTL_SECONDS ushr 8) and 0xFF)
        out.write(DNS_TTL_SECONDS and 0xFF)
        // RDLENGTH (4) + IPv4
        out.write(0x00); out.write(0x04)
        out.write(ipv4Bytes, 0, 4)

        return out.toByteArray()
    }
}
