#!/usr/bin/env bash
# KALI MOBILE desktop preflight. Installs nothing; only runs "apt-get update" and reads.
# Run inside the KALI MOBILE terminal:  bash desktop-preflight.sh
out="${HOME:-/root}/preflight.txt"

group() { # title, packages...
    echo
    echo "== $1"
    shift
    for package in "$@"; do
        version=$(apt-cache policy "$package" 2>/dev/null | awk '/Candidate:/ {print $2}')
        if [ -z "$version" ] || [ "$version" = "(none)" ]; then
            echo "MISSING  $package"
        else
            echo "ok       $package  $version"
        fi
    done
}

size() { # title, packages...
    echo
    echo "== Size: $1"
    shift
    LC_ALL=C apt-get install --no-install-recommends --assume-no "$@" 2>&1 |
        grep -E 'Need to get|After this operation|upgraded|^E:' || echo "unknown"
}

{
    echo "KALI MOBILE desktop preflight, $(date -u '+%Y-%m-%d %H:%M UTC')"
    grep -E '^PRETTY_NAME|^VERSION=' /etc/os-release
    echo "Architecture: $(dpkg --print-architecture 2>/dev/null)"
    awk '/MemTotal|MemAvailable/ {printf "%s %d MB\n", $1, $2/1024}' /proc/meminfo
    echo "Free disk:"
    df -h / | tail -1
    if [ -d /dev/shm ] && [ -w /dev/shm ]; then echo "/dev/shm: writable"; else echo "/dev/shm: not available"; fi

    echo
    echo "== apt-get update"
    if apt-get update >/dev/null 2>&1; then echo "ok"; else echo "FAILED"; fi

    group "Display" tigervnc-standalone-server tigervnc-tools novnc websockify dbus-x11
    group "XFCE" xfce4-session xfwm4 xfce4-panel xfdesktop4 xfce4-settings thunar xfce4-terminal xfce4-taskmanager xfce4-clipman
    group "Lite" openbox tint2 pcmanfm lxterminal
    group "LXDE" lxde-core
    group "Network and web" nmap tshark tcpdump netcat-traditional traceroute mtr-tiny bind9-dnsutils zaproxy nikto whatweb sslscan testssl.sh
    group "Assessment, forensics, passwords, wireless" lynis nuclei exploitdb gvm autopsy binwalk libimage-exiftool-perl john hashcat aircrack-ng kismet

    size "XFCE desktop" tigervnc-standalone-server tigervnc-tools novnc websockify dbus-x11 \
        xfce4-session xfwm4 xfce4-panel xfdesktop4 xfce4-settings thunar xfce4-terminal xfce4-taskmanager
    size "Lite desktop" tigervnc-standalone-server tigervnc-tools novnc websockify dbus-x11 openbox tint2 pcmanfm lxterminal
} 2>&1 | tee "$out"
echo
echo "Saved to $out"
