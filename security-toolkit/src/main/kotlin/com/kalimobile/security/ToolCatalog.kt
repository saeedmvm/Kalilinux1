package com.kalimobile.security

/** Text in both UI languages. */
data class Localized(val en: String, val fa: String) {
    fun get(language: String) = if (language == "fa") fa else en
}

enum class Compatibility { EXPECTED, LIMITED, HEAVY }

enum class ToolCategory { NETWORK, WEB, FILES, ASSESSMENT }

/** A tool installed with apt from the official Kali repositories. Commands are fixed; nothing is typed in by the app. */
data class Tool(
    val packageName: String,
    val title: String,
    val description: Localized,
    val compatibility: Compatibility,
    val requirements: Localized,
    val guide: Localized,
    /** Shows version or help in a terminal; it contacts no host. Null for tools started from the desktop. */
    val runCommand: String?,
    val category: ToolCategory = ToolCategory.NETWORK,
    /** Packages the tool needs that apt would only suggest or recommend. */
    val extras: List<String> = emptyList(),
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
            ToolCategory.WEB,
        ),
        Tool(
            "libimage-exiftool-perl", "ExifTool",
            Localized("Reads file and photo metadata.", "خواندن اطلاعات جانبی فایل و عکس."),
            Compatibility.EXPECTED, light,
            Localized("Example: exiftool photo.jpg", "نمونه: exiftool photo.jpg"),
            "exiftool -ver; echo 'exiftool FILE'",
            ToolCategory.FILES,
        ),
        Tool(
            "binwalk", "Binwalk",
            Localized("Finds data embedded in files.", "داده‌های جاسازی‌شده در فایل را پیدا می‌کند."),
            Compatibility.EXPECTED,
            Localized("Large files need much memory.", "فایل‌های بزرگ رم زیادی می‌خواهند."),
            Localized("Example: binwalk firmware.bin", "نمونه: binwalk firmware.bin"),
            "binwalk -h | head -n 30",
            ToolCategory.FILES,
        ),
        Tool(
            "john", "John the Ripper",
            Localized("Password strength practice with your own test hashes.", "تمرین سنجش قدرت رمز با هش‌های آزمایشی خودتان."),
            Compatibility.EXPECTED,
            Localized("Uses the CPU only; heats the phone.", "فقط از CPU استفاده می‌کند و گوشی را گرم می‌کند."),
            Localized("Speed test: john --test=5", "آزمون سرعت: john --test=5"),
            "john --list=build-info",
            ToolCategory.FILES,
        ),
        Tool(
            "tshark", "TShark (Wireshark)",
            Localized("Analyzes saved packet capture files.", "تحلیل فایل‌های ضبط‌شده بسته‌های شبکه."),
            Compatibility.LIMITED,
            Localized("Live capture is impossible without root; files only.", "ضبط زنده بدون Root ممکن نیست؛ فقط فایل."),
            Localized("Example: tshark -r capture.pcap", "نمونه: tshark -r capture.pcap"),
            "tshark -v | head -n 20",
        ),
        Tool(
            "tcpdump", "tcpdump",
            Localized("Reads saved packet capture files.", "خواندن فایل‌های ضبط‌شده بسته‌ها."),
            Compatibility.LIMITED,
            Localized("Live capture is impossible without root; files only.", "ضبط زنده بدون Root ممکن نیست؛ فقط فایل."),
            Localized("Example: tcpdump -nn -r capture.pcap", "نمونه: tcpdump -nn -r capture.pcap"),
            "tcpdump -h",
        ),
        Tool(
            "mtr-tiny", "MTR",
            Localized("Traceroute with continuous statistics.", "مسیریابی همراه با آمار پیوسته."),
            Compatibility.LIMITED,
            Localized("Needs network access that many phones refuse without root.", "بسیاری گوشی‌ها بدون Root اجازه لازم را نمی‌دهند."),
            Localized("Example: mtr -r -c 5 kali.org", "نمونه: mtr -r -c 5 kali.org"),
            "mtr --help",
        ),
        Tool(
            "whois", "Whois (IP info)",
            Localized("Who a domain or public IP address is registered to.", "اطلاعات ثبت دامنه یا IP عمومی."),
            Compatibility.EXPECTED, light,
            Localized("Example: whois kali.org", "نمونه: whois kali.org"),
            "whois --help",
        ),
        Tool(
            "curl", "curl (HTTP analyzer)",
            Localized("Shows HTTP responses and headers.", "پاسخ و هدرهای HTTP را نشان می‌دهد."),
            Compatibility.EXPECTED, light,
            Localized("Example: curl -sSI https://kali.org", "نمونه: curl -sSI https://kali.org"),
            "curl --version; curl --help",
            ToolCategory.WEB,
            listOf("ca-certificates"),
        ),
        Tool(
            "whatweb", "WhatWeb",
            Localized("Identifies the software behind a website you may test.", "نرم‌افزار سایتی را که مجاز هستید شناسایی می‌کند."),
            Compatibility.EXPECTED, light,
            Localized("Your own server: whatweb http://127.0.0.1:8000", "سرور خودتان: whatweb http://127.0.0.1:8000"),
            "whatweb --help | head -n 40",
            ToolCategory.WEB,
        ),
        Tool(
            "nikto", "Nikto",
            Localized("Checks a web server you own for known weaknesses.", "سرور وب خودتان را برای ضعف‌های شناخته‌شده بررسی می‌کند."),
            Compatibility.EXPECTED,
            Localized("Sends thousands of requests; lab servers only.", "هزاران درخواست می‌فرستد؛ فقط سرور آزمایشی."),
            Localized("Your own server: nikto -h http://127.0.0.1:8000", "سرور خودتان: nikto -h http://127.0.0.1:8000"),
            "nikto -Help",
            ToolCategory.WEB,
        ),
        Tool(
            "testssl.sh", "testssl.sh",
            Localized("Detailed TLS check of a server you may test.", "بررسی دقیق TLS سروری که مجاز هستید."),
            Compatibility.EXPECTED,
            Localized("Slow on a phone.", "روی گوشی کند است."),
            Localized("Example: testssl your-server:443", "نمونه: testssl your-server:443"),
            "testssl --help 2>/dev/null | head -n 40 || testssl.sh --help | head -n 40",
            ToolCategory.WEB,
            listOf("bind9-dnsutils", "bsdextrautils", "procps", "openssl"),
        ),
        Tool(
            "zaproxy", "OWASP ZAP",
            Localized("Graphical web application testing proxy.", "ابزار گرافیکی آزمون برنامه‌های وب."),
            Compatibility.HEAVY,
            Localized(
                "Needs Java, much storage and about 1 GB of free memory. Android may close it.",
                "جاوا، فضای زیاد و حدود ۱ گیگابایت رم آزاد می‌خواهد. ممکن است اندروید آن را ببندد.",
            ),
            Localized("Start the desktop, open its terminal and type: zaproxy", "دسکتاپ را باز کنید و در ترمینال آن بنویسید: zaproxy"),
            null,
            ToolCategory.WEB,
        ),
        Tool(
            "file", "file",
            Localized("Identifies what a file really is.", "نوع واقعی فایل را تشخیص می‌دهد."),
            Compatibility.EXPECTED, light,
            Localized("Example: file suspicious.bin", "نمونه: file suspicious.bin"),
            "file --version; echo 'file NAME'",
            ToolCategory.FILES,
        ),
        Tool(
            "hashdeep", "hashdeep",
            Localized("Computes and compares file hashes.", "هش فایل‌ها را محاسبه و مقایسه می‌کند."),
            Compatibility.EXPECTED, light,
            Localized("Example: hashdeep -r folder", "نمونه: hashdeep -r folder"),
            "hashdeep -h",
            ToolCategory.FILES,
        ),
        Tool(
            "autopsy", "Autopsy",
            Localized("Browser-based examination of disk images.", "بررسی ایمیج دیسک از طریق مرورگر."),
            Compatibility.LIMITED,
            Localized(
                "Disk image files only; it cannot read the phone's own disk. Large storage use.",
                "فقط فایل ایمیج دیسک؛ دیسک خود گوشی را نمی‌خواند. فضای زیادی می‌خواهد.",
            ),
            Localized(
                "Run it, open the printed localhost address in your browser. Ctrl+C stops it.",
                "اجرا کنید و آدرس localhost چاپ‌شده را در مرورگر باز کنید. با Ctrl+C بسته می‌شود.",
            ),
            "mkdir -p /var/lib/autopsy; autopsy",
            ToolCategory.FILES,
        ),
        Tool(
            "lynis", "Lynis",
            Localized("Configuration audit of this Kali system.", "ممیزی تنظیمات همین سیستم Kali."),
            Compatibility.LIMITED,
            Localized("Checks Kali inside the app, not Android; many tests are skipped.", "Kali داخل برنامه را بررسی می‌کند نه اندروید؛ بسیاری آزمون‌ها رد می‌شوند."),
            Localized("Audit: lynis audit system --quick", "ممیزی: lynis audit system --quick"),
            "lynis show help",
            ToolCategory.ASSESSMENT,
        ),
        Tool(
            "nuclei", "Nuclei",
            Localized("Template-based checks of a web server you may test.", "بررسی قالب‌محور سرور وبی که مجاز هستید."),
            Compatibility.EXPECTED,
            Localized("Downloads its templates on first use. Uses much data.", "در اولین اجرا قالب‌ها را دانلود می‌کند و حجم زیادی مصرف می‌کند."),
            Localized(
                "Safe checks, your own server: nuclei -u http://127.0.0.1:8000 -etags dos,intrusive,fuzz",
                "بررسی امن روی سرور خودتان: nuclei -u http://127.0.0.1:8000 -etags dos,intrusive,fuzz",
            ),
            "nuclei -h | head -n 40",
            ToolCategory.ASSESSMENT,
            listOf("ca-certificates"),
        ),
        Tool(
            "exploitdb", "SearchSploit",
            Localized(
                "Offline search of published advisories, to know what needs patching.",
                "جست‌وجوی آفلاین آسیب‌پذیری‌های منتشرشده، برای دانستن اینکه چه چیزی باید به‌روز شود.",
            ),
            Compatibility.EXPECTED,
            Localized("Large download and storage.", "دانلود و فضای زیاد."),
            Localized("Example: searchsploit openssl 3.0", "نمونه: searchsploit openssl 3.0"),
            "searchsploit -h | head -n 40",
            ToolCategory.ASSESSMENT,
        ),
    )
}
