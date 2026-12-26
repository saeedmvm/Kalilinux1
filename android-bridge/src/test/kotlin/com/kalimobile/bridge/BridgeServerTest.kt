package com.kalimobile.bridge

import java.io.File
import java.net.Socket
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BridgeServerTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val log = mutableListOf<String>()

    private fun server() = BridgeServer({ "value: ${it.name}" }, { synchronized(log) { log.add(it) } })

    private fun ask(server: BridgeServer, request: String): String =
        Socket("127.0.0.1", server.port).use {
            it.getOutputStream().write("$request\n".toByteArray())
            it.getInputStream().readBytes().decodeToString().trim()
        }

    @Test
    fun answersOnlyWithTheToken() = server().use { server ->
        assertEquals("ok\nvalue: BATTERY", ask(server, "${server.token} battery"))
        assertEquals("error: not authorized", ask(server, "wrong battery"))
        assertEquals("error: not authorized", ask(server, "battery"))
        assertTrue(ask(server, "${server.token} reboot").startsWith("error: unknown command"))
        assertEquals(listOf("battery", "rejected: wrong token", "rejected: wrong token"), log)
    }

    /** Runs the very script that gets installed into Kali. */
    @Test
    fun theLinuxCommandTalksToTheServer() = server().use { server ->
        val script = temp.newFile("kalimobile").apply { writeText(BridgeClient.SCRIPT) }
        val config = temp.newFile("conf").apply { writeText(BridgeClient.config(server)) }

        fun run(argument: String, conf: File): Pair<Int, String> {
            val builder = ProcessBuilder("bash", script.path, argument).redirectErrorStream(true)
            builder.environment()["KALIMOBILE_CONF"] = conf.path
            val process = builder.start()
            val output = process.inputStream.readBytes().decodeToString().trim()
            assertTrue(process.waitFor(10, TimeUnit.SECONDS))
            return process.exitValue() to output
        }

        assertEquals(0 to "value: CPU", run("cpu", config))
        assertEquals(1, run("nonsense", config).first)
        assertTrue("bridge is off" in run("cpu", File(temp.root, "missing")).second)
    }
}
