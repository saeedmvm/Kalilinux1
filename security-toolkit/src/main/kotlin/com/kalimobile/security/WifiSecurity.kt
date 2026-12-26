package com.kalimobile.security

/** Judges a network from the capability string Android reports, e.g. "[WPA2-PSK-CCMP][ESS]". */
enum class WifiSecurity(val label: String, val weak: Boolean) {
    OPEN("Open", true),
    WEP("WEP", true),
    WPA("WPA (TKIP era)", true),
    WPA2("WPA2", false),
    WPA2_WPA3("WPA2/WPA3", false),
    WPA3("WPA3", false),
    OWE("Enhanced Open (OWE)", false),
    ENTERPRISE("Enterprise (802.1X)", false);

    companion object {
        fun from(capabilities: String): WifiSecurity {
            val text = capabilities.uppercase()
            return when {
                "EAP" in text -> ENTERPRISE
                "SAE" in text && "PSK" in text -> WPA2_WPA3
                "SAE" in text -> WPA3
                "OWE" in text -> OWE
                "WPA2" in text || "RSN" in text -> WPA2
                "WPA" in text -> WPA
                "WEP" in text -> WEP
                else -> OPEN
            }
        }
    }
}
