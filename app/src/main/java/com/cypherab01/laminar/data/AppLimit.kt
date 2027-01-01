package com.cypherab01.laminar.data

/**
 * How many times an app may be opened per day; 0 = no limit. Strict by design: a new or lower limit
 * counts at once, but raising or removing one only takes effect the next day ([next] from [nextDay]),
 * so it can't be lifted in the moment of wanting one more look.
 */
data class AppLimit(val now: Int, val next: Int? = null, val nextDay: Long = 0) {
    fun on(epochDay: Long): Int = if (next != null && epochDay >= nextDay) next else now

    /** The change still waiting on [epochDay], or null. */
    fun pendingOn(epochDay: Long): Int? = next?.takeIf { epochDay < nextDay }

    companion object {
        const val DEFAULT = 10
        val CHOICES = listOf(1, 3, 5, 10, 15, 20, 30, 50)

        /** [current] after asking for [wanted] opens a day on [today]. Null = no limit at all. */
        fun change(current: AppLimit?, wanted: Int, today: Long): AppLimit? {
            val active = current?.on(today) ?: 0
            return when {
                active == 0 -> if (wanted > 0) AppLimit(wanted) else null
                wanted in 1..active -> AppLimit(wanted)
                else -> AppLimit(active, wanted, today + 1)
            }
        }

        /** `pkg=now` or `pkg=now,next,nextDay`, joined with `|`. */
        fun encode(limits: Map<String, AppLimit>): String = limits.entries.joinToString("|") { (pkg, l) ->
            if (l.next == null) "$pkg=${l.now}" else "$pkg=${l.now},${l.next},${l.nextDay}"
        }

        fun decode(raw: String?): Map<String, AppLimit> = raw.orEmpty().split('|').mapNotNull { entry ->
            val pkg = entry.substringBefore('=', "").ifEmpty { return@mapNotNull null }
            val parts = entry.substringAfter('=').split(',')
            val now = parts[0].toIntOrNull() ?: return@mapNotNull null
            val next = parts.getOrNull(1)?.toIntOrNull()
            val day = parts.getOrNull(2)?.toLongOrNull()
            pkg to if (next != null && day != null) AppLimit(now, next, day) else AppLimit(now)
        }.toMap()
    }
}
