package dev.personal.glucoseglance

/** A past value on the graph. */
data class GraphPoint(val timeMs: Long, val mgDl: Int)

/** One CGM reading in mg/dL. */
data class Reading(val mgDl: Int, val arrow: String, val trendWords: String, val timeMs: Long) {

    /** Dexcom reports values outside 40-400 as a marker number, not a measurement. */
    val valueText: String
        get() = when {
            mgDl < 40 -> "LOW"
            mgDl > 400 -> "HIGH"
            else -> mgDl.toString()
        }

    val shortText: String get() = valueText + arrow

    val expiresAtMs: Long get() = timeMs + STALE_AFTER_MS

    fun isFresh(nowMs: Long): Boolean = nowMs < expiresAtMs

    companion object {
        /** After this long the number is hidden, so an old value can't pass for a current one. */
        const val STALE_AFTER_MS = 15 * 60_000L
        const val INTERVAL_MS = 5 * 60_000L

        /** How far back the graph goes. */
        const val HISTORY_MS = 3 * 60 * 60_000L

        private val TRENDS = listOf(
            Triple("None", "", "direction not available"),
            Triple("DoubleUp", "↑↑", "going up quickly"),
            Triple("SingleUp", "↑", "going up"),
            Triple("FortyFiveUp", "↗", "going up"),
            Triple("Flat", "→", "steady"),
            Triple("FortyFiveDown", "↘", "going down"),
            Triple("SingleDown", "↓", "going down"),
            Triple("DoubleDown", "↓↓", "going down quickly"),
        )

        /** Dexcom has sent trends both as names and as index numbers. */
        fun create(mgDl: Int, trend: String, timeMs: Long): Reading {
            val match = TRENDS.firstOrNull { it.first == trend }
                ?: trend.toIntOrNull()?.let { TRENDS.getOrNull(it) }
                ?: TRENDS[0]
            return Reading(mgDl, match.second, match.third, timeMs)
        }
    }
}
