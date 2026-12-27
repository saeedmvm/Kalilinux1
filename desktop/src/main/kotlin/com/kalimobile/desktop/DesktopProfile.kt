package com.kalimobile.desktop

/** A desktop that `kali-desktop` can install from the Kali repositories and start. */
enum class DesktopProfile(val id: String, val packages: List<String>, val session: String) {
    XFCE(
        "xfce",
        listOf(
            "xfce4-session", "xfwm4", "xfce4-panel", "xfdesktop4", "xfce4-settings", "thunar",
            "xfce4-terminal", "xfce4-taskmanager", "xfce4-clipman",
        ),
        "xfce4-session",
    ),
    LITE(
        "lite",
        listOf("openbox", "tint2", "pcmanfm", "lxterminal"),
        "bash -c 'tint2 & pcmanfm --desktop & exec openbox'",
    ),
}
