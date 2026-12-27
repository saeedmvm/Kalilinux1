package com.kalimobile.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolCatalogTest {
    @Test
    fun onlyFullyInstalledWantedPackagesAreReported() {
        val status = """
            Package: nmap
            Status: install ok installed
            Version: 7.99

            Package: john
            Status: deinstall ok config-files
            Version: 1.9

            Package: other
            Status: install ok installed
            Version: 1

            Package: sslscan
            Status: install ok half-installed
            Version: 2
        """.trimIndent()
        val versions = DpkgStatus.installedVersions(status.lineSequence(), setOf("nmap", "john", "sslscan"))
        assertEquals(mapOf("nmap" to "7.99"), versions)
    }

    @Test
    fun packageNamesAreSafeAndUnique() {
        val names = ToolCatalog.tools.map { it.packageName }
        assertEquals(names.size, names.toSet().size)
        assertTrue((names + ToolCatalog.tools.flatMap { it.extras }).all { Regex("[a-z0-9][a-z0-9+.-]+").matches(it) })
    }
}
