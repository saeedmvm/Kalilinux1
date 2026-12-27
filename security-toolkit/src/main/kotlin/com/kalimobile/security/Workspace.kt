package com.kalimobile.security

import java.io.StringReader
import java.io.StringWriter
import java.util.Properties

enum class Severity(val label: Localized) {
    CRITICAL(Localized("Critical", "بحرانی")),
    HIGH(Localized("High", "زیاد")),
    MEDIUM(Localized("Medium", "متوسط")),
    LOW(Localized("Low", "کم")),
    INFO(Localized("Info", "اطلاعاتی")),
}

data class Finding(
    val title: String,
    val asset: String,
    val severity: Severity,
    val description: String,
    val evidence: String,
    val remediation: String,
    val created: Long,
    val fixed: Boolean = false,
)

/** An authorized test: who permitted it, what is in scope, and what was found. */
data class Project(
    val id: String,
    val name: String,
    val authorization: String,
    val scope: String,
    val created: Long,
    val assets: List<String> = emptyList(),
    val findings: List<Finding> = emptyList(),
) {
    fun addAsset(asset: String): Project {
        val value = asset.trim()
        return if (value.isEmpty() || value in assets) this else copy(assets = assets + value)
    }

    /** An asset with findings stays, so every finding remains inside the recorded scope. */
    fun canRemove(asset: String): Boolean = findings.none { it.asset == asset }

    fun removeAsset(asset: String): Project = if (canRemove(asset)) copy(assets = assets - asset) else this

    /** Findings may only be recorded against listed assets. */
    fun addFinding(finding: Finding): Project =
        if (finding.title.isBlank() || finding.asset !in assets) this else copy(findings = findings + finding)
}

/** One project per file, in the JDK's properties format, which handles all escaping. */
object ProjectCodec {
    fun encode(project: Project): String {
        val p = Properties()
        p["id"] = project.id
        p["name"] = project.name
        p["authorization"] = project.authorization
        p["scope"] = project.scope
        p["created"] = project.created.toString()
        project.assets.forEachIndexed { i, asset -> p["asset.$i"] = asset }
        project.findings.forEachIndexed { i, f ->
            p["finding.$i.title"] = f.title
            p["finding.$i.asset"] = f.asset
            p["finding.$i.severity"] = f.severity.name
            p["finding.$i.description"] = f.description
            p["finding.$i.evidence"] = f.evidence
            p["finding.$i.remediation"] = f.remediation
            p["finding.$i.created"] = f.created.toString()
            p["finding.$i.fixed"] = f.fixed.toString()
        }
        return StringWriter().also { p.store(it, null) }.toString()
    }

    /** Null if the text is not a project file. */
    fun decode(text: String): Project? {
        val p = Properties()
        try {
            p.load(StringReader(text))
        } catch (_: IllegalArgumentException) {
            return null
        }
        fun get(key: String): String? = p.getProperty(key)
        val assets = generateSequence(0) { it + 1 }.map { get("asset.$it") }.takeWhile { it != null }.filterNotNull()
        val findings = generateSequence(0) { it + 1 }.takeWhile { get("finding.$it.title") != null }.map { i ->
            fun field(name: String) = get("finding.$i.$name").orEmpty()
            Finding(
                field("title"),
                field("asset"),
                Severity.entries.find { it.name == field("severity") } ?: Severity.INFO,
                field("description"),
                field("evidence"),
                field("remediation"),
                field("created").toLongOrNull() ?: 0,
                field("fixed") == "true",
            )
        }
        return Project(
            id = get("id") ?: return null,
            name = get("name") ?: return null,
            authorization = get("authorization").orEmpty(),
            scope = get("scope").orEmpty(),
            created = get("created")?.toLongOrNull() ?: 0,
            assets = assets.toList(),
            findings = findings.toList(),
        )
    }
}
