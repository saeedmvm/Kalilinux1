package com.kalimobile.security

import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * Basic diagnostics that need no root. All calls block; run them off the main thread.
 * [ping] is the path of the system ping program, which may send ICMP without privileges.
 */
class NetTools(
    private val ping: String = "/system/bin/ping",
    private val resolve: (String) -> List<InetAddress> = { InetAddress.getAllByName(it).toList() },
) {
    fun dns(host: String): String = guarded(host) {
        resolve(host).joinToString("\n") { it.hostAddress.orEmpty() }
    }

    fun ping(host: String): String = guarded(host) {
        execute(listOf(ping, "-c", "4", "-W", "2", host), 15)
    }

    /** One ping per hop with a growing TTL. Routers that stay silent show as "*". IPv4 only. */
    fun traceroute(host: String, maxHops: Int = 20, onHop: (String) -> Unit) {
        val report = guarded(host) {
            val target = resolve(host).firstOrNull { it is Inet4Address }?.hostAddress
                ?: return@guarded "No IPv4 address for $host"
            var silent = 0
            for (ttl in 1..maxHops) {
                if (Thread.currentThread().isInterrupted) break
                val output = execute(listOf(ping, "-n", "-c", "1", "-W", "2", "-t", "$ttl", target), 5)
                val hop = hopAddress(output)
                onHop("$ttl  ${hop ?: "*"}")
                silent = if (hop == null) silent + 1 else 0
                if (hop == target || silent == 5) break
            }
            ""
        }
        if (report.isNotEmpty()) onHop(report)
    }

    fun tcpPort(host: String, port: Int): String = guarded(host) {
        if (port !in 1..65535) return@guarded "Port must be between 1 and 65535"
        val started = System.nanoTime()
        try {
            Socket().use { it.connect(InetSocketAddress(resolve(host).first(), port), 3_000) }
            "Port $port is open (${(System.nanoTime() - started) / 1_000_000} ms)"
        } catch (e: IOException) {
            "Port $port is not reachable: ${e.message}"
        }
    }

    /** Host names and addresses only, so input can never become a command line option. */
    private fun guarded(host: String, action: () -> String): String = when {
        !isHost(host) -> "Enter a host name or IP address"
        else -> try {
            action()
        } catch (e: UnknownHostException) {
            "Unknown host: $host"
        } catch (e: IOException) {
            e.message ?: e.javaClass.simpleName
        }
    }

    private fun execute(command: List<String>, timeoutSeconds: Long): String {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        try {
            // Output is a few lines, so it cannot fill the pipe before the process ends.
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) return "Timed out"
            return process.inputStream.bufferedReader().readText().trim()
        } finally {
            if (process.isAlive) process.destroyForcibly()
        }
    }

    companion object {
        private val HOST = Regex("[A-Za-z0-9_][A-Za-z0-9._:-]{0,252}|::[0-9A-Fa-f:.]{0,45}")
        private val HOP = Regex("""(?:bytes from|From) (\d{1,3}(?:\.\d{1,3}){3})""")

        fun isHost(text: String): Boolean = HOST.matches(text)

        fun hopAddress(pingOutput: String): String? = HOP.find(pingOutput)?.groupValues?.get(1)
    }
}
