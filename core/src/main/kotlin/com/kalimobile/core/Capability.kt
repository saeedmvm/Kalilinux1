package com.kalimobile.core

/** What a feature really needs on a stock (non-rooted) Android phone. */
enum class Support { AVAILABLE, NEEDS_PERMISSION, NEEDS_ROOT }

enum class Capability(val support: Support) {
    DEVICE_INFO(Support.AVAILABLE),
    FILES_VIA_SAF(Support.AVAILABLE),
    CAMERA(Support.NEEDS_PERMISSION),
    MICROPHONE(Support.NEEDS_PERMISSION),
    WIFI_INFO(Support.NEEDS_PERMISSION),
    WIFI_SCAN(Support.NEEDS_PERMISSION),
    MONITOR_MODE(Support.NEEDS_ROOT),
    PACKET_INJECTION(Support.NEEDS_ROOT),
    RAW_SOCKETS(Support.NEEDS_ROOT),
}
