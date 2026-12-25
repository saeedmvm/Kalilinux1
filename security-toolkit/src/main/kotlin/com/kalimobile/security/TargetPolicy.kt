package com.kalimobile.security

/**
 * First guard for scanning tools (used from Phase 10): only loopback and private IPv4.
 * A private address is not proof of authorization; the UI must also ask the user to confirm it.
 * Host names and IPv6 are rejected until they are handled explicitly.
 */
object TargetPolicy {
    fun isLocalTarget(address: String): Boolean {
        val parts = address.split(".")
        if (parts.size != 4) return false
        val o = parts.map { parseOctet(it) ?: return false }
        return o[0] == 127 ||
            o[0] == 10 ||
            (o[0] == 172 && o[1] in 16..31) ||
            (o[0] == 192 && o[1] == 168) ||
            (o[0] == 169 && o[1] == 254)
    }

    /** ASCII digits only, no leading zeros (some resolvers read them as octal). */
    private fun parseOctet(text: String): Int? {
        if (text.length !in 1..3 || text.any { it !in '0'..'9' }) return null
        if (text.length > 1 && text[0] == '0') return null
        return text.toInt().takeIf { it <= 255 }
    }
}
