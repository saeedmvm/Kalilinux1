package com.kalimobile.desktop

/**
 * The `kali-desktop` command inside Kali. `start` stays in the foreground of its terminal session:
 * that PRoot process owns the display server, and Ctrl+C or closing the session stops it.
 */
object DesktopScript {
    const val PATH = "usr/local/bin/kali-desktop"
    const val PORT = 5901
    const val WEB_PORT = 6080

    /** Set when the app, not a person in a terminal, runs the script. */
    const val APP_FLAG = "KALIMOBILE_APP"
    private const val READY = "KALIMOBILE_READY"

    /** The noVNC page, once the script reports ready. The password stays in the fragment, which is never sent. */
    fun pageUrl(line: String): String? {
        val password = Regex("^$READY ([a-z0-9]{8})$").find(line.trim())?.groupValues?.get(1) ?: return null
        return "http://127.0.0.1:$WEB_PORT/vnc.html#autoconnect=true&resize=scale&reconnect=true&password=$password"
    }

    /** Files inside Kali that must exist before [profile] can start in the app. */
    fun requiredFiles(profile: DesktopProfile): List<String> = listOf(
        "usr/bin/Xtigervnc", "usr/bin/tigervncpasswd", "usr/bin/dbus-launch", "usr/bin/websockify",
        "usr/share/novnc/vnc.html", "usr/bin/${profile.packages.first()}",
    )

    private val base = listOf(
        "tigervnc-standalone-server", "tigervnc-tools", "novnc", "websockify", "dbus-x11",
        "adwaita-icon-theme", "fonts-dejavu-core", "xfonts-base",
    )

    private val installCases = DesktopProfile.values().joinToString("\n") {
        "        ${it.id}) packages=\"${it.packages.joinToString(" ")}\"; program=${it.packages.first()} ;;"
    }

    private val sessionCases = DesktopProfile.values().joinToString("\n") {
        "        ${it.id}) dbus-launch --exit-with-session ${it.session} >>\"\$log\" 2>&1 ;;"
    }

    val text: String = """#!/bin/bash
# Written by KALI MOBILE each time a terminal opens; edits here are overwritten.
set -u
port=$PORT
web_port=$WEB_PORT
state="${'$'}HOME/.vnc"
log="${'$'}state/desktop.log"
lock=/tmp/.X1-lock

usage() {
    echo "kali-desktop install [xfce|lite]"
    echo "kali-desktop start   [xfce|lite] [WIDTHxHEIGHT]"
    echo "kali-desktop status"
}

running() {
    [ -f "${'$'}lock" ] && kill -0 "${'$'}(tr -d ' ' <"${'$'}lock")" 2>/dev/null
}

command_name=${'$'}{1:-}
profile=${'$'}{2:-xfce}
size=${'$'}{3:-720x1440}

case ${'$'}command_name in
    install | start) ;;
    status) if running; then echo "running on 127.0.0.1:${'$'}port"; else echo "stopped"; fi; exit 0 ;;
    *) usage; exit 2 ;;
esac

case ${'$'}profile in
$installCases
    *) usage; exit 2 ;;
esac

if [ "${'$'}command_name" = install ]; then
    export DEBIAN_FRONTEND=noninteractive
    dpkg --configure -a || exit 1 # finishes an install that was interrupted
    apt-get update || exit 1
    apt-get install -y --no-install-recommends ${base.joinToString(" ")} ${'$'}packages || exit 1
    echo
    echo "Installed. Now run: kali-desktop start ${'$'}profile"
    exit 0
fi

if ! [[ ${'$'}size =~ ^[1-9][0-9]{2,3}x[1-9][0-9]{2,3}${'$'} ]]; then
    echo "Bad size: ${'$'}size (example: 720x1440)"; exit 2
fi
for needed in Xtigervnc tigervncpasswd dbus-launch websockify "${'$'}program"; do
    command -v "${'$'}needed" >/dev/null || { echo "Not installed. Run: kali-desktop install ${'$'}profile"; exit 1; }
done
[ -f /usr/share/novnc/vnc.html ] || { echo "Not installed. Run: kali-desktop install ${'$'}profile"; exit 1; }
if running; then echo "A desktop is already running. Stop it with Ctrl+C in its session."; exit 1; fi

mkdir -p "${'$'}state" /tmp/.X11-unix /tmp/runtime-root
chmod 700 "${'$'}state" /tmp/runtime-root
chmod 1777 /tmp/.X11-unix
rm -f "${'$'}lock" /tmp/.X11-unix/X1
dbus-uuidgen --ensure 2>/dev/null

# Compositing costs memory and gains nothing over VNC. An existing user setting is kept.
xfwm="${'$'}HOME/.config/xfce4/xfconf/xfce-perchannel-xml/xfwm4.xml"
if [ "${'$'}profile" = xfce ] && [ ! -e "${'$'}xfwm" ]; then
    mkdir -p "${'$'}(dirname "${'$'}xfwm")"
    cat >"${'$'}xfwm" <<'XML'
<?xml version="1.0" encoding="UTF-8"?>
<channel name="xfwm4" version="1.0">
  <property name="general" type="empty">
    <property name="use_compositing" type="bool" value="false"/>
  </property>
</channel>
XML
fi

# Other apps on the phone can reach the port, so every start gets a new password (VNC uses 8 characters).
password=${'$'}(LC_ALL=C tr -dc 'a-z0-9' </dev/urandom 2>/dev/null | head -c 8)
(umask 077; printf '%s\n' "${'$'}password" | tigervncpasswd -f >"${'$'}state/passwd") || exit 1

Xtigervnc :1 -geometry "${'$'}size" -depth 24 -rfbport "${'$'}port" -localhost=1 \
    -SecurityTypes VncAuth -rfbauth "${'$'}state/passwd" -desktop "KALI MOBILE" -AlwaysShared >"${'$'}log" 2>&1 &
server=${'$'}!

web=
cleanup() {
    kill "${'$'}server" ${'$'}web 2>/dev/null
    rm -f "${'$'}state/passwd"
    echo
    echo "Desktop stopped."
}
trap cleanup EXIT
trap 'exit 130' INT TERM HUP

for _ in ${'$'}(seq 1 60); do
    [ -S /tmp/.X11-unix/X1 ] && break
    kill -0 "${'$'}server" 2>/dev/null || break
    sleep 0.5
done
if ! [ -S /tmp/.X11-unix/X1 ] || ! kill -0 "${'$'}server" 2>/dev/null; then
    echo "The display server did not start:"; tail -n 20 "${'$'}log"; exit 1
fi

# The in-app viewer: noVNC pages plus a WebSocket bridge to the VNC port.
websockify --web /usr/share/novnc 127.0.0.1:"${'$'}web_port" 127.0.0.1:"${'$'}port" >>"${'$'}log" 2>&1 &
web=${'$'}!
sleep 2
if ! kill -0 "${'$'}web" 2>/dev/null; then
    echo "The in-app viewer service did not start:"; tail -n 20 "${'$'}log"; exit 1
fi

if [ -n "${'$'}{$APP_FLAG:-}" ]; then
    echo "$READY ${'$'}password"
    echo "Desktop is running. Log: ${'$'}log"
else
    echo
    echo "  VNC address : 127.0.0.1:${'$'}port"
    echo "  Password    : ${'$'}password"
    echo "  Keep this session open. Ctrl+C stops the desktop. Log: ${'$'}log"
    echo
fi

export DISPLAY=:1 XDG_RUNTIME_DIR=/tmp/runtime-root
started=${'$'}SECONDS
case ${'$'}profile in
$sessionCases
esac
code=${'$'}?
if [ ${'$'}code -ne 0 ]; then
    echo "The desktop session crashed (exit ${'$'}code). Last lines of the log:"
    grep -v 'atspi-WARNING' "${'$'}log" | grep . | tail -n 12
    exit 1
fi
if [ ${'$'}((SECONDS - started)) -lt 15 ]; then
    echo "The desktop session ended at once:"; tail -n 20 "${'$'}log"; exit 1
fi
"""
}
