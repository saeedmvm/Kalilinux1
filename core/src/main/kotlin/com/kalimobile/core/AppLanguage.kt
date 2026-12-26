package com.kalimobile.core

/** UI languages. A null tag means "follow the system". */
enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    PERSIAN("fa");

    companion object {
        /** Accepts values such as "fa" or "fa-IR"; anything unknown means SYSTEM. */
        fun fromTag(tag: String?): AppLanguage {
            val language = tag?.substringBefore(',')?.substringBefore('-')
            return entries.find { it.tag == language } ?: SYSTEM
        }
    }
}
