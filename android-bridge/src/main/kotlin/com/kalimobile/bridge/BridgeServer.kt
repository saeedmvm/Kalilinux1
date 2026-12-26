package com.kalimobile.bridge

import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/** The complete list of things Linux may ask Android. All of them only read. */
enum class BridgeCommand { BATTERY, DEVICE, MEMORY, STORAGE, CPU, SENSORS, NETWORK }

/**
 * Line protocol on 127.0.0.1: "<token> <command>\n", answered by "ok" or "error: ..." and text.
 * Other apps can reach the port, so every request needs the token, which only this app (and
 * therefore the Linux environment inside it) can read.
 */
class BridgeServer(
    private val answer: (BridgeCommand) -> String,
    private val onRequest: (String) -> Unit = {},
) : Closeable {
    val token: String = ByteArray(24).also { SecureRandom().nextBytes(it) }
        .joinToString("") { "%02x".format(it) }

    private val socket = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
    private val workers = Executors.newFixedThreadPool(4)

    val port: Int get() = socket.localPort

    init {
        Thread({
            while (!socket.isClosed) {
                try {
                    val client = socket.accept()
                    workers.execute { serve(client) }
                } catch (_: IOException) {
                    // close() ends accept().
                } catch (_: RejectedExecutionException) {
                    // Closing while a client connects.
                }
            }
        }, "kali-bridge").apply { isDaemon = true }.start()
    }

    private fun serve(client: Socket) {
        try {
            client.use {
                it.soTimeout = 3_000
                val reply = reply(readLine(it.getInputStream()))
                it.getOutputStream().write("$reply\n".toByteArray())
            }
        } catch (_: IOException) {
            // A client that disconnects or stalls only loses its own answer.
        }
    }

    private fun reply(line: String): String {
        val parts = line.split(' ')
        if (parts.size != 2 || !MessageDigest.isEqual(parts[0].toByteArray(), token.toByteArray())) {
            onRequest("rejected: wrong token")
            return "error: not authorized"
        }
        val command = BridgeCommand.entries.find { it.name.equals(parts[1], ignoreCase = true) }
        if (command == null) {
            val names = BridgeCommand.entries.joinToString(" ") { it.name.lowercase() }
            return "error: unknown command. Available: $names"
        }
        onRequest(command.name.lowercase())
        return try {
            "ok\n${answer(command)}"
        } catch (e: RuntimeException) {
            "error: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    /** Bounded, so a hostile client cannot make us buffer without limit. */
    private fun readLine(input: InputStream): String {
        val line = StringBuilder()
        while (line.length < 256) {
            val byte = input.read()
            if (byte < 0 || byte == '\n'.code) break
            line.append(byte.toChar())
        }
        return line.toString()
    }

    override fun close() {
        socket.close()
        workers.shutdown()
    }
}
