package com.kalimobile.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceTest {
    private val finding = Finding(
        "Old TLS <script>", "lab.local", Severity.HIGH, "خط اول\nline = two", "a\\b", "upgrade", 5L,
    )
    private val project = Project("p1", "Lab & test", "my own server", "lab only", 1L)
        .addAsset(" lab.local ")
        .addFinding(finding)

    @Test
    fun savedProjectReadsBackUnchanged() {
        assertEquals(project, ProjectCodec.decode(ProjectCodec.encode(project)))
        assertNull(ProjectCodec.decode("not a project"))
        assertNull(ProjectCodec.decode("id=\\uZZZZ"))
    }

    @Test
    fun findingsStayInsideTheListedAssets() {
        assertEquals(project, project.addFinding(finding.copy(asset = "other.host")))
        assertFalse(project.canRemove("lab.local"))
        assertEquals(project, project.removeAsset("lab.local"))
        assertEquals(project, project.addAsset("lab.local"))
    }

    @Test
    fun reportEscapesEverythingTheUserTyped() {
        val html = ReportHtml.render(project, "en", 10L)
        assertFalse("<script>" in html)
        assertTrue("Old TLS &lt;script&gt;" in html)
        assertTrue("Lab &amp; test" in html)
        assertTrue("dir=\"rtl\"" in ReportHtml.render(project, "fa", 10L))
    }
}
