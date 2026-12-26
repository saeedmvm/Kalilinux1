package com.kalimobile.security

/** Summarises authentication and web server logs. It reads text; it changes nothing. */
class LogAnalyzer {
    private var lines = 0
    private val failedLogins = mutableMapOf<String, Int>()
    private val successfulLogins = mutableMapOf<String, Int>()
    private val suspicious = mutableMapOf<String, Int>()
    private var clientErrors = 0
    private var serverErrors = 0

    fun add(line: String) {
        lines++
        if (line.length > 4_000) return
        val failed = "Failed password" in line || "authentication failure" in line
        val accepted = "Accepted password" in line || "Accepted publickey" in line
        if (failed || accepted) {
            val source = SOURCE.find(line)?.groupValues?.get(1) ?: "local"
            val counts = if (failed) failedLogins else successfulLogins
            counts[source] = (counts[source] ?: 0) + 1
        }
        STATUS.find(line)?.groupValues?.get(1)?.let {
            if (it.startsWith("4")) clientErrors++ else if (it.startsWith("5")) serverErrors++
        }
        val lower = line.lowercase()
        PATTERNS.forEach { (label, markers) ->
            if (markers.any { it in lower }) suspicious[label] = (suspicious[label] ?: 0) + 1
        }
    }

    fun report(): String = buildString {
        appendLine("Lines: $lines")
        section("Failed logins", failedLogins)
        section("Successful logins", successfulLogins)
        val both = failedLogins.filter { it.value >= 5 }.keys.intersect(successfulLogins.keys)
        if (both.isNotEmpty()) appendLine("ALERT: success after many failures from ${both.joinToString()}")
        appendLine("HTTP 4xx: $clientErrors, 5xx: $serverErrors")
        section("Suspicious requests", suspicious)
    }.trim()

    private fun StringBuilder.section(title: String, counts: Map<String, Int>) {
        appendLine("$title: ${counts.values.sum()}")
        counts.entries.sortedByDescending { it.value }.take(10).forEach { appendLine("  ${it.key}: ${it.value}") }
    }

    private companion object {
        val SOURCE = Regex("""(?:from|rhost=) ?([0-9a-fA-F.:]{3,45})""")
        val STATUS = Regex("""HTTP/[0-9.]+" (\d{3}) """)
        val PATTERNS = mapOf(
            "path traversal" to listOf("../", "..%2f", "/etc/passwd"),
            "SQL injection" to listOf("union select", "union%20select", "' or '1'='1", "%27%20or%20"),
            "script injection" to listOf("<script", "%3cscript"),
        )
    }
}
