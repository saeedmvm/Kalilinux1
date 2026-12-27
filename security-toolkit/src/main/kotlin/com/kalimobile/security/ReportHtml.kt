package com.kalimobile.security

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A self-contained report page: no scripts and nothing loaded from elsewhere. */
object ReportHtml {
    fun escape(text: String): String = buildString {
        for (c in text) {
            when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(c)
            }
        }
    }

    fun date(time: Long): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(time))

    fun render(project: Project, language: String, now: Long): String {
        fun t(en: String, fa: String) = Localized(en, fa).get(language)
        fun block(title: String, value: String) =
            if (value.isBlank()) "" else "<h3>$title</h3><pre dir=\"auto\">${escape(value)}</pre>"

        val direction = if (language == "fa") "rtl" else "ltr"
        val summary = Severity.entries.joinToString("") { severity ->
            val count = project.findings.count { it.severity == severity }
            "<tr><td>${severity.label.get(language)}</td><td>$count</td></tr>"
        }
        val assets = project.assets.joinToString("") { "<li dir=\"auto\">${escape(it)}</li>" }
        val findings = project.findings.sortedBy { it.severity }.mapIndexed { i, f ->
            val state = if (f.fixed) t("Fixed", "رفع شده") else t("Open", "باز")
            "<section class=\"${f.severity.name}\">" +
                "<h2 dir=\"auto\">${i + 1}. ${escape(f.title)}</h2>" +
                "<p>${t("Risk", "ریسک")}: <b>${f.severity.label.get(language)}</b> · " +
                "${t("Status", "وضعیت")}: $state · <span dir=\"ltr\">${date(f.created)}</span></p>" +
                "<p>${t("Asset", "دارایی")}: <code dir=\"ltr\">${escape(f.asset)}</code></p>" +
                block(t("Description", "شرح"), f.description) +
                block(t("Results / evidence", "نتایج و شواهد"), f.evidence) +
                block(t("Remediation", "راه رفع"), f.remediation) +
                "</section>"
        }.joinToString("")
        val none = "<p>${t("No findings recorded.", "یافته‌ای ثبت نشده است.")}</p>"

        return """<!DOCTYPE html>
<html lang="${if (language == "fa") "fa" else "en"}" dir="$direction">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${escape(project.name)}</title>
<style>
body { font-family: sans-serif; margin: 24px; color: #111; line-height: 1.6; }
h1 { border-bottom: 3px solid #0b6b3a; }
table { border-collapse: collapse; } td { border: 1px solid #999; padding: 4px 14px; }
section { border-inline-start: 6px solid #777; padding-inline-start: 12px; margin: 20px 0; }
section.CRITICAL { border-color: #8b0000; } section.HIGH { border-color: #d9480f; }
section.MEDIUM { border-color: #e8a200; } section.LOW { border-color: #2b8a3e; }
pre { white-space: pre-wrap; word-wrap: break-word; background: #f2f2f2; padding: 8px; }
</style>
</head>
<body>
<h1 dir="auto">${escape(project.name)}</h1>
<p>${t("Project created", "ایجاد پروژه")}: <span dir="ltr">${date(project.created)}</span><br>
${t("Report generated", "تاریخ گزارش")}: <span dir="ltr">${date(now)}</span></p>
${block(t("Authorization", "مجوز آزمایش"), project.authorization)}
${block(t("Scope", "محدوده"), project.scope)}
<h3>${t("Authorized assets", "دارایی‌های مجاز")}</h3>
<ul>$assets</ul>
<h3>${t("Summary", "خلاصه")}</h3>
<table>$summary</table>
${findings.ifEmpty { none }}
</body>
</html>
"""
    }
}
