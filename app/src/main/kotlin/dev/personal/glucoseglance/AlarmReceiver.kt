package dev.personal.glucoseglance

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Wakes shortly after each reading is due, fetches it, and updates the watch face. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Set a fallback first, so one failed update can't end the schedule.
                Schedule.setAlarm(app, System.currentTimeMillis() + Reading.INTERVAL_MS)
                GlucoseRepository.refresh(app)
                Schedule.next(app)
                Schedule.updateWatchFace(app)
            } finally {
                pending.finish()
            }
        }
    }
}

object Schedule {
    /** Time for a reading to go from sensor to phone to Dexcom. */
    private const val UPLOAD_DELAY_MS = 20_000L
    private const val RETRY_MS = 60_000L

    fun nextCheckMs(nowMs: Long, lastReadingMs: Long?): Long {
        val due = (lastReadingMs ?: 0L) + Reading.INTERVAL_MS + UPLOAD_DELAY_MS
        return when {
            due > nowMs -> minOf(due, nowMs + Reading.INTERVAL_MS + UPLOAD_DELAY_MS)
            nowMs - due < Reading.INTERVAL_MS -> nowMs + RETRY_MS
            else -> nowMs + Reading.INTERVAL_MS
        }
    }

    fun next(context: Context) {
        val store = Store(context)
        if (store.signedIn) {
            setAlarm(context, nextCheckMs(System.currentTimeMillis(), store.reading?.timeMs))
        } else {
            alarmManager(context).cancel(alarmIntent(context))
        }
    }

    fun setAlarm(context: Context, atMs: Long) {
        alarmManager(context)
            .setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, alarmIntent(context))
    }

    fun updateWatchFace(context: Context) {
        ComplicationDataSourceUpdateRequester
            .create(context, ComponentName(context, GlucoseComplicationService::class.java))
            .requestUpdateAll()
    }

    private fun alarmManager(context: Context) =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun alarmIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
