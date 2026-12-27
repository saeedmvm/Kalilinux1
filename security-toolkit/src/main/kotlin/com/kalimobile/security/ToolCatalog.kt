package com.kalimobile.security

/** Text in both UI languages. */
data class Localized(val en: String, val fa: String) {
    fun get(language: String) = if (language == "fa") fa else en
}

enum class Compatibility { EXPECTED, LIMITED }

/** A tool installed with apt from the official Kali repositories. Commands are fixed; nothing is typed in by the app. */
data class Tool(
    val packageName: String,
    val title: String,
    val description: Localized,
    val compatibility: Compatibility,
    val requirements: Localized,
    val guide: Localized,
    /** Shows version or help in a terminal; it contacts no host. */
    val runCommand: String,
)

object ToolCatalog {
    private val light = Localized("No special hardware.", "سخت‌افزار خاصی لازم ندارد.")

    val tools = listOf(
        Tool(
            "nmap", "Nmap",
            Localized("Port and service check for hosts you may test.", "بررسی پورت و سرویس روی دستگاه‌هایی که مجاز هستید."),
            Compatibility.LIMITED,
            Localized("Without root only TCP connect scans; no SYN or OS detection.", "بدون Root فقط اسکن اتصال TCP؛ بدون SYN و تشخیص سیستم‌عامل."),
            Localized("Your own phone: nmap --unprivileged -sT 127.0.0.1", "گوشی خودتان: nmap --unprivileged -sT 127.0.0.1"),
            "nmap --help | head -n 40",
        ),
        Tool(
            "netcat-traditional", "Netcat",
            Localized("Reads and writes TCP and UDP connections.", "خواندن و نوشتن اتصال TCP و UDP."),
            Compatibility.EXPECTED, light,
            Localized("Test a port: nc -zv 127.0.0.1 5901", "آزمایش یک پورت: nc -zv 127.0.0.1 5901"),
            "nc -h",
        ),
        Tool(
            "bind9-dnsutils", "dig / nslookup",
            Localized("DNS lookups.", "پرس‌وجوی DNS."),
            Compatibility.EXPECTED, light,
            Localized("Example: dig @1.1.1.1 kali.org", "نمونه: dig @1.1.1.1 kali.org"),
            "dig -v; dig -h | head -n 30",
        ),
        Tool(
            "traceroute", "Traceroute",
            Localized("Shows the route to a host.", "مسیر رسیدن به یک میزبان را نشان می‌دهد."),
            Compatibility.LIMITED,
            Localized("Some methods need raw sockets and fail without root.", "بعضی روش‌ها بدون Root کار نمی‌کنند."),
            Localized("Example: traceroute kali.org", "نمونه: traceroute kali.org"),
            "traceroute --help",
        ),
        Tool(
            "sslscan", "SSLScan",
            Localized("Checks the TLS settings of a server you may test.", "تنظیمات TLS سروری را که مجاز هستید بررسی می‌کند."),
            Compatibility.EXPECTED, light,
            Localized("Example: sslscan your-server:443", "نمونه: sslscan your-server:443"),
            "sslscan --help",
        ),
        Tool(
            "libimage-exiftool-perl", "ExifTool",
            Localized("Reads file and photo metadata.", "خواندن اطلاعات جانبی فایل و عکس."),
            Compatibility.EXPECTED, light,
            Localized("Example: exiftool photo.jpg", "نمونه: exiftool photo.jpg"),
            "exiftool -ver; echo 'exiftool FILE'",
        ),
        Tool(
            "binwalk", "Binwalk",
            Localized("Finds data embedded in files.", "داده‌های جاسازی‌شده در فایل را پیدا می‌کند."),
            Compatibility.EXPECTED,
            Localized("Large files need much memory.", "فایل‌های بزرگ رم زیادی می‌خواهند."),
            Localized("Example: binwalk firmware.bin", "نمونه: binwalk firmware.bin"),
            "binwalk -h | head -n 30",
        ),
        Tool(
            "john", "John the Ripper",
            Localized("Password strength practice with your own test hashes.", "تمرین سنجش قدرت رمز با هش‌های آزمایشی خودتان."),
            Compatibility.EXPECTED,
            Localized("Uses the CPU only; heats the phone.", "فقط از CPU استفاده می‌کند و گوشی را گرم می‌کند."),
            Localized("Speed test: john --test=5", "آزمون سرعت: john --test=5"),
            "john --list=build-info",
        ),
    )
}
