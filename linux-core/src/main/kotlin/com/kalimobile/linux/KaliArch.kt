package com.kalimobile.linux

/** Maps Android ABI names to Kali/Debian architecture names, used to pick the RootFS. */
enum class KaliArch(val androidAbi: String, val debianName: String) {
    ARM64("arm64-v8a", "arm64"),
    ARMHF("armeabi-v7a", "armhf"),
    AMD64("x86_64", "amd64"),
    I386("x86", "i386");

    companion object {
        /** [supportedAbis] is ordered by preference, as in Build.SUPPORTED_ABIS. */
        fun fromAbis(supportedAbis: List<String>): KaliArch? =
            supportedAbis.firstNotNullOfOrNull { abi -> entries.find { it.androidAbi == abi } }
    }
}
