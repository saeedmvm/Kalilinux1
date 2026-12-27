package com.kalimobile.security

/** Reads the package database (var/lib/dpkg/status) without starting a process. */
object DpkgStatus {
    /** Versions of the fully installed packages among [wanted]. */
    fun installedVersions(lines: Sequence<String>, wanted: Set<String>): Map<String, String> {
        val found = mutableMapOf<String, String>()
        var name: String? = null
        var installed = false
        var version: String? = null
        fun flush() {
            val current = name
            val number = version
            if (installed && current != null && number != null && current in wanted) found[current] = number
            name = null
            installed = false
            version = null
        }
        for (line in lines) {
            when {
                line.isBlank() -> flush()
                line.startsWith("Package: ") -> name = line.substringAfter(": ").trim()
                line.startsWith("Status: ") -> installed = line.substringAfter(": ").trim().endsWith(" ok installed")
                line.startsWith("Version: ") -> version = line.substringAfter(": ").trim()
            }
        }
        flush()
        return found
    }
}
