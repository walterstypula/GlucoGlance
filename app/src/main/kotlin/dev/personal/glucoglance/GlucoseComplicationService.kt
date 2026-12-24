package dev.personal.glucoglance

import android.app.PendingIntent
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.CountUpTimeReference
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.TimeDifferenceComplicationText
import androidx.wear.watchface.complications.data.TimeDifferenceStyle
import androidx.wear.watchface.complications.datasource.ComplicationDataTimeline
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingTimelineComplicationDataSourceService
import androidx.wear.watchface.complications.datasource.TimeInterval
import androidx.wear.watchface.complications.datasource.TimelineEntry
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.util.concurrent.TimeUnit

/** Supplies the glucose number to the watch face. */
class GlucoseComplicationService : SuspendingTimelineComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? =
        build(type, "112→", plain("2m"), "Glucose 112, steady", 112f)

    override suspend fun onComplicationRequest(
        request: ComplicationRequest,
    ): ComplicationDataTimeline? {
        val type = request.complicationType
        withTimeoutOrNull(10_000) { GlucoseRepository.refresh(applicationContext) }
        Schedule.next(applicationContext)

        val store = Store(applicationContext)
        val fallback = if (store.signedIn) {
            build(type, "---", plain("no data"), "No recent glucose reading", null)
        } else {
            build(type, "---", plain("sign in"), "Glucose: tap to sign in", null)
        } ?: return null

        val reading = store.reading
        if (reading == null || !reading.isFresh(System.currentTimeMillis())) {
            return ComplicationDataTimeline(fallback, emptyList())
        }

        val taken = Instant.ofEpochMilli(reading.timeMs)
        // Counts up on the watch face by itself: "now", "3m", "7m".
        val age = TimeDifferenceComplicationText.Builder(
            TimeDifferenceStyle.SHORT_SINGLE_UNIT,
            CountUpTimeReference(taken),
        ).setMinimumTimeUnit(TimeUnit.MINUTES).build()
        val live = build(
            type,
            reading.shortText,
            age,
            "Glucose ${reading.valueText}, ${reading.trendWords}",
            reading.mgDl.toFloat(),
        ) ?: return null

        // The watch face switches to the fallback at the end time, even if this app isn't running.
        val validity = TimeInterval(
            taken.minusSeconds(60),
            Instant.ofEpochMilli(reading.expiresAtMs),
        )
        return ComplicationDataTimeline(fallback, listOf(TimelineEntry(validity, live)))
    }

    private fun build(
        type: ComplicationType,
        value: String,
        title: ComplicationText,
        description: String,
        level: Float?,
    ): ComplicationData? {
        val text = plain(value)
        val spoken = plain(description)
        return when (type) {
            ComplicationType.SHORT_TEXT ->
                ShortTextComplicationData.Builder(text, spoken)
                    .setTitle(title)
                    .setTapAction(openApp())
                    .build()
            ComplicationType.LONG_TEXT ->
                LongTextComplicationData.Builder(text, spoken)
                    .setTitle(title)
                    .setTapAction(openApp())
                    .build()
            ComplicationType.RANGED_VALUE ->
                // No age here: small round slots draw it on top of the number.
                RangedValueComplicationData.Builder(
                    (level ?: MIN).coerceIn(MIN, MAX), MIN, MAX, spoken,
                )
                    .setText(text)
                    .setTapAction(openApp())
                    .build()
            else -> null
        }
    }

    private fun plain(value: String) = PlainComplicationText.Builder(value).build()

    private fun openApp(): PendingIntent =
        PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private companion object {
        const val MIN = 40f
        const val MAX = 400f
    }
}
