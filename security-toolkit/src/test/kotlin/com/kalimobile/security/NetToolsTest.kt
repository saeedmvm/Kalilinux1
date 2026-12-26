package com.kalimobile.security

import java.net.InetAddress
import java.net.ServerSocket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetToolsTest {
    @Test
    fun hostInputCannotBecomeAnOption() {
        listOf("example.com", "192.168.1.1", "::1", "fe80::1", "my_pc").forEach {
            assertTrue(it, NetTools.isHost(it))
        }
        listOf("", "-f", "--help", "a b", "a;ls", "\$(id)").forEach { assertFalse(it, NetTools.isHost(it)) }
    }

    @Test
    fun readsHopsFromPingOutput() {
        assertEquals("10.0.0.1", NetTools.hopAddress("From 10.0.0.1: icmp_seq=1 Time to live exceeded"))
        assertEquals("8.8.8.8", NetTools.hopAddress("64 bytes from 8.8.8.8: icmp_seq=1 ttl=115"))
        assertNull(NetTools.hopAddress("1 packets transmitted, 0 received"))
    }

    @Test
    fun checksALocalPort() {
        val tools = NetTools()
        val port = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use {
            assertTrue("is open" in tools.tcpPort("127.0.0.1", it.localPort))
            it.localPort
        }
        assertTrue("not reachable" in tools.tcpPort("127.0.0.1", port))
        assertTrue("between" in tools.tcpPort("127.0.0.1", 0))
    }

    @Test
    fun classifiesWifiSecurity() {
        assertEquals(WifiSecurity.OPEN, WifiSecurity.from("[ESS]"))
        assertEquals(WifiSecurity.WEP, WifiSecurity.from("[WEP][ESS]"))
        assertEquals(WifiSecurity.WPA2, WifiSecurity.from("[WPA-PSK-CCMP][WPA2-PSK-CCMP][ESS]"))
        assertEquals(WifiSecurity.WPA3, WifiSecurity.from("[RSN-SAE-CCMP][ESS]"))
        assertEquals(WifiSecurity.WPA2_WPA3, WifiSecurity.from("[RSN-PSK+SAE-CCMP][ESS]"))
        assertEquals(WifiSecurity.ENTERPRISE, WifiSecurity.from("[WPA2-EAP/SHA1-CCMP][ESS]"))
    }
}
