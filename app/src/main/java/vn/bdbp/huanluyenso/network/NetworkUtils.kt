package vn.bdbp.huanluyenso.network

import vn.bdbp.huanluyenso.data.NetworkInterfaceInfo
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object NetworkUtils {

    private val PRIORITY_MAP = mapOf(
        "ap0" to 1,
        "swlan0" to 2,
        "wlan0" to 3,
        "rndis0" to 4,
        "wlan1" to 5,
        "eth0" to 6
    )

    fun getAvailableIpv4Interfaces(): List<NetworkInterfaceInfo> {
        val result = mutableListOf<NetworkInterfaceInfo>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (!networkInterface.isUp || networkInterface.isLoopback) continue

                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (address is Inet4Address && !address.isLoopbackAddress) {
                        val ip = address.hostAddress ?: continue
                        if (ip == "127.0.0.1") continue
                        val name = networkInterface.name ?: "unknown"
                        val priority = PRIORITY_MAP[name.lowercase()]
                            ?: if (name.lowercase().startsWith("ap") || name.lowercase().contains("wlan")) 7 else 20
                        result.add(NetworkInterfaceInfo(name = name, ipAddress = ip, priority = priority))
                    }
                }
            }
        } catch (_: Exception) {
        }
        return result.sortedWith(compareBy<NetworkInterfaceInfo> { it.priority }.thenBy { it.name })
    }

    fun buildFileUrl(baseUrl: String, relativePath: String, isDirectory: Boolean): String {
        val cleanBase = baseUrl.trimEnd('/')
        if (relativePath.isBlank()) return "$cleanBase/"
        val encodedSegments = relativePath
            .replace('\\', '/')
            .split('/')
            .filter { it.isNotEmpty() }
            .joinToString("/") { segment ->
                URLEncoder.encode(segment, StandardCharsets.UTF_8.name()).replace("+", "%20")
            }
        val suffix = if (isDirectory) "/" else ""
        return "$cleanBase/$encodedSegments$suffix"
    }
}
