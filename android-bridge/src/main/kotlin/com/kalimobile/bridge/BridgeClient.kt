package com.kalimobile.bridge

/** The `kalimobile` command installed inside Linux. Needs nothing but bash and cat. */
object BridgeClient {
    const val SCRIPT_PATH = "usr/local/bin/kalimobile"
    const val CONFIG_PATH = "etc/kalimobile.conf"

    val SCRIPT = """
        #!/usr/bin/bash
        # Read-only access to Android information, provided by KALI MOBILE.
        conf="${'$'}{KALIMOBILE_CONF:-/etc/kalimobile.conf}"
        if [ ! -r "${'$'}conf" ]; then
            echo "The Android bridge is off. Turn it on in the Hardware tab of KALI MOBILE." >&2
            exit 1
        fi
        read -r port token < "${'$'}conf"
        exec 3<>"/dev/tcp/127.0.0.1/${'$'}port" || exit 1
        printf '%s %s\n' "${'$'}token" "${'$'}{1:-help}" >&3
        IFS= read -r status <&3
        if [ "${'$'}status" != ok ]; then
            echo "${'$'}status" >&2
            exit 1
        fi
        cat <&3
    """.trimIndent() + "\n"

    fun config(server: BridgeServer): String = "${server.port} ${server.token}\n"
}
