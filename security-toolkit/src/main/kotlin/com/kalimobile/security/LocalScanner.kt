package com.kalimobile.security

import java.io.IOException
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

data class OpenPort(val port: Int, val service: String, val advice: String?)

/** TCP connect checks for private addresses only ([TargetPolicy]). Blocking; interruptible. */
class LocalScanner(
    private val timeoutMs: Int = 700,
    private val ping: (String) -> Boolean = ::systemPing,
) {
    fun scanPorts(address: String, ports: List<Int> = COMMON_PORTS.keys.toList()): List<OpenPort> {
        require(TargetPolicy.isLocalTarget(address)) { "Only private IPv4 addresses can be scanned" }
        require(ports.size <= MAX_PORTS && ports.all { it in 1..65535 }) { "Invalid port list" }
        return parallel(ports) { port ->
            if (connect(address, port) == true) {
                OpenPort(port, COMMON_PORTS[port]?.first ?: "unknown", COMMON_PORTS[port]?.second)
            } else {
                null
            }
        }.sortedBy { it.port }
    }

    /** Looks for devices in the /24 around this phone's own private address. */
    fun discover(ownAddress: String): List<String> {
        require(TargetPolicy.isLocalTarget(ownAddress) && !ownAddress.startsWith("127.")) {
            "Connect to your own Wi-Fi or LAN first"
        }
        return parallel(neighbours(ownAddress)) { host ->
            // A refused connection also proves that a device is there.
            if (ping(host) || listOf(80, 443, 22, 445).any { connect(host, it) != null }) host else null
        }.sortedBy { it.substringAfterLast('.').toInt() }
    }

    /** true: open, false: refused (host is up), null: no answer. */
    private fun connect(address: String, port: Int): Boolean? = try {
        Socket().use { it.connect(InetSocketAddress(address, port), timeoutMs) }
        true
    } catch (e: ConnectException) {
        if (e.message?.contains("refused", ignoreCase = true) == true) false else null
    } catch (e: IOException) {
        null
    }

    private fun <I, O : Any> parallel(items: List<I>, work: (I) -> O?): List<O> {
        val pool = Executors.newFixedThreadPool(32)
        try {
            return pool.invokeAll(items.map { Callable { work(it) } }).mapNotNull { it.get() }
        } finally {
            pool.shutdownNow()
        }
    }

    companion object {
        const val MAX_PORTS = 1024

        fun neighbours(address: String): List<String> {
            val prefix = address.substringBeforeLast('.')
            return (1..254).map { "$prefix.$it" }.filter { it != address }
        }

        /** Common services, with advice where an open port deserves attention. */
        val COMMON_PORTS: Map<Int, Pair<String, String?>> = mapOf(
            21 to ("FTP" to "Passwords travel unencrypted. Prefer SFTP."),
            22 to ("SSH" to "Use keys, disable password and root login."),
            23 to ("Telnet" to "Unencrypted remote access. Disable it."),
            25 to ("SMTP" to null),
            53 to ("DNS" to null),
            80 to ("HTTP" to "Admin pages here are unencrypted."),
            110 to ("POP3" to "Use the TLS variant."),
            139 to ("NetBIOS" to "Disable if file sharing is not needed."),
            143 to ("IMAP" to "Use the TLS variant."),
            443 to ("HTTPS" to null),
            445 to ("SMB" to "Disable SMBv1 and guest access."),
            554 to ("RTSP camera" to "Change default camera credentials."),
            1883 to ("MQTT" to "Require authentication and TLS."),
            3306 to ("MySQL" to "Databases should not be open to the whole LAN."),
            3389 to ("RDP" to "Restrict access and keep patched."),
            5432 to ("PostgreSQL" to "Databases should not be open to the whole LAN."),
            5555 to ("Android ADB" to "Turn off wireless debugging."),
            5900 to ("VNC" to "Require a strong password or tunnel through SSH."),
            6379 to ("Redis" to "Often unauthenticated. Bind to localhost."),
            8080 to ("HTTP alternate" to "Check for unprotected admin panels."),
            8443 to ("HTTPS alternate" to null),
            9100 to ("Printer" to "Restrict who can print."),
        )

        private fun systemPing(host: String): Boolean = try {
            val process = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "1", host)
                .redirectErrorStream(true).start()
            try {
                process.waitFor(3, TimeUnit.SECONDS) && process.exitValue() == 0
            } finally {
                if (process.isAlive) process.destroyForcibly()
            }
        } catch (e: IOException) {
            false
        }
    }
}
