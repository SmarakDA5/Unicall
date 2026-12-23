package com.smarak.core.rust

object UnicallNative {
    @Volatile var isNativeLoaded: Boolean = false
        private set

    init {
        isNativeLoaded = runCatching { System.loadLibrary("unicall_core"); true }.getOrDefault(false)
    }

    @JvmStatic private external fun normalizePhone(raw: String): String
    @JvmStatic private external fun toT9Digits(name: String): String
    @JvmStatic private external fun scoreContactMatch(name: String, number: String, query: String): Int
    @JvmStatic private external fun formatPhoneDisplay(raw: String): String
    @JvmStatic private external fun formatCallDuration(seconds: Long): String

    fun normalize(raw: String): String =
        if (isNativeLoaded) normalizePhone(raw) else raw.filterIndexed { i, c -> c.isDigit() || (c == '+' && i == 0) || c == '*' || c == '#' }

    fun t9(name: String): String = if (isNativeLoaded) toT9Digits(name) else name.lowercase().map {
        when (it) {
            'a', 'b', 'c' -> '2'; 'd', 'e', 'f' -> '3'; 'g', 'h', 'i' -> '4'
            'j', 'k', 'l' -> '5'; 'm', 'n', 'o' -> '6'; 'p', 'q', 'r', 's' -> '7'
            't', 'u', 'v' -> '8'; 'w', 'x', 'y', 'z' -> '9'; else -> it
        }
    }.joinToString("")

    fun matchScore(name: String, number: String, query: String): Int {
        if (isNativeLoaded) return scoreContactMatch(name, number, query)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return 0
        if (normalize(number).contains(q)) return 850
        if (name.lowercase().contains(q)) return 700
        if (t9(name).replace(" ", "").contains(q)) return 620
        return -1
    }

    fun formatPhone(raw: String): String = if (isNativeLoaded) formatPhoneDisplay(raw) else raw
    fun formatDuration(seconds: Long): String {
        if (isNativeLoaded) return formatCallDuration(seconds)
        val s = seconds.coerceAtLeast(0)
        val h = s / 3600; val m = (s % 3600) / 60; val rem = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, rem) else "%02d:%02d".format(m, rem)
    }
}
