package com.kalimobile.security

import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.security.cert.X509Certificate
import java.util.Date
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/** Passive checks: one ordinary request or handshake, nothing is probed or exploited. */
object WebInspector {
    fun headers(host: String): String = guarded(host) {
        val connection = URL("https://$host/").openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            val code = connection.responseCode
            val headers = connection.headerFields.entries
                .filter { it.key != null }
                .associate { it.key.lowercase() to it.value }
            "HTTP $code\n" + assess(headers).joinToString("\n")
        } finally {
            connection.disconnect()
        }
    }

    /** [headers] has lower-case names. */
    fun assess(headers: Map<String, List<String>>): List<String> {
        val report = mutableListOf<String>()
        listOf(
            "strict-transport-security" to "HSTS",
            "content-security-policy" to "Content-Security-Policy",
            "x-content-type-options" to "X-Content-Type-Options",
            "referrer-policy" to "Referrer-Policy",
            "permissions-policy" to "Permissions-Policy",
        ).forEach { (key, label) -> report.add(if (key in headers) "OK       $label" else "MISSING  $label") }
        val framing = "x-frame-options" in headers ||
            headers["content-security-policy"].orEmpty().any { "frame-ancestors" in it }
        report.add(if (framing) "OK       Clickjacking protection" else "MISSING  Clickjacking protection")
        headers["server"]?.firstOrNull()?.takeIf { server -> server.any { it.isDigit() } }
            ?.let { report.add("WARN     Server reveals a version: $it") }
        headers["set-cookie"].orEmpty().forEach { cookie ->
            val flags = cookie.split(';').drop(1).map { it.trim().substringBefore('=').lowercase() }
            val missing = listOf("Secure", "HttpOnly", "SameSite").filter { it.lowercase() !in flags }
            if (missing.isNotEmpty()) {
                report.add("WARN     Cookie ${cookie.substringBefore('=')} lacks ${missing.joinToString()}")
            }
        }
        return report
    }

    /** Uses Android's normal certificate and host name validation; failures are the finding. */
    fun tls(host: String, port: Int = 443): String = guarded(host) {
        val plain = Socket()
        plain.use {
            it.connect(InetSocketAddress(host, port), 8_000)
            it.soTimeout = 8_000
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            (factory.createSocket(it, host, port, true) as SSLSocket).use { socket ->
                socket.sslParameters = socket.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
                socket.startHandshake()
                val session = socket.session
                val chain = session.peerCertificates.filterIsInstance<X509Certificate>()
                buildString {
                    appendLine("Certificate: trusted")
                    appendLine("Protocol: ${session.protocol}")
                    appendLine("Cipher: ${session.cipherSuite}")
                    chain.forEachIndexed { index, certificate ->
                        appendLine("[$index] ${certificate.subjectX500Principal.name}")
                        appendLine("    issuer: ${certificate.issuerX500Principal.name}")
                        appendLine("    expires: ${certificate.notAfter} (${daysLeft(certificate.notAfter)} days)")
                    }
                }.trim()
            }
        }
    }

    fun daysLeft(end: Date, now: Date = Date()): Long = (end.time - now.time) / 86_400_000

    private fun guarded(host: String, action: () -> String): String {
        if (!NetTools.isHost(host) || ':' in host) return "Enter a host name"
        return try {
            action()
        } catch (e: IOException) {
            "Failed: ${e.message ?: e.javaClass.simpleName}"
        }
    }
}
