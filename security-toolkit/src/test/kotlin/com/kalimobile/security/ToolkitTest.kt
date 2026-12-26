package com.kalimobile.security

import java.net.InetAddress
import java.net.ServerSocket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolkitTest {
    private val scanner = LocalScanner(ping = { false })

    @Test
    fun scansOnlyPrivateTargets() {
        assertThrows(IllegalArgumentException::class.java) { scanner.scanPorts("8.8.8.8") }
        assertThrows(IllegalArgumentException::class.java) { scanner.scanPorts("example.com") }
        assertThrows(IllegalArgumentException::class.java) { scanner.discover("100.64.1.2") }
        ServerSocket(0, 5, InetAddress.getByName("127.0.0.1")).use {
            assertEquals(listOf(it.localPort), scanner.scanPorts("127.0.0.1", listOf(it.localPort)).map { p -> p.port })
        }
        assertEquals(253, LocalScanner.neighbours("192.168.1.7").size)
    }

    @Test
    fun assessesHeaders() {
        val report = WebInspector.assess(
            mapOf(
                "content-security-policy" to listOf("frame-ancestors 'none'"),
                "server" to listOf("nginx/1.2.3"),
                "set-cookie" to listOf("id=1; Secure; HttpOnly"),
            ),
        ).joinToString("\n")
        assertTrue("MISSING  HSTS" in report)
        assertTrue("OK       Clickjacking protection" in report)
        assertTrue("reveals a version" in report)
        assertTrue("Cookie id lacks SameSite" in report)
    }

    @Test
    fun analyzesLogs() {
        val analyzer = LogAnalyzer()
        repeat(5) { analyzer.add("sshd: Failed password for root from 10.0.0.9 port 1 ssh2") }
        analyzer.add("sshd: Accepted password for root from 10.0.0.9 port 1 ssh2")
        analyzer.add("""1.2.3.4 - - "GET /../../etc/passwd HTTP/1.1" 404 0""")
        val report = analyzer.report()
        assertTrue(report, "Failed logins: 5" in report)
        assertTrue(report, "ALERT: success after many failures from 10.0.0.9" in report)
        assertTrue(report, "HTTP 4xx: 1, 5xx: 0" in report)
        assertTrue(report, "path traversal: 1" in report)
    }
}
