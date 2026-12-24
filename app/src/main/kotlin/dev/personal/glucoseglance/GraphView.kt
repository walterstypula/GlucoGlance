package dev.personal.glucoseglance

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.TypedValue
import android.view.View

/**
 * The last 3 hours of glucose. The right edge is always the current time, so missing or late
 * readings show as empty space. The shaded band is 70-180 mg/dL.
 */
class GraphView(context: Context) : View(context) {
    private var points = emptyList<GraphPoint>()
    private var nowMs = 0L

    private val density = resources.displayMetrics.density
    private val band = Paint().apply { color = Color.rgb(24, 48, 42) }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(127, 227, 200)
        style = Paint.Style.STROKE
        strokeWidth = 2 * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = line.color }
    private val latestDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(190, 190, 190)
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, 11f, resources.displayMetrics,
        )
    }
    private val path = Path()

    fun show(history: List<GraphPoint>, now: Long) {
        nowMs = now
        // Allows for the watch clock running slightly behind Dexcom's.
        points = history.filter { it.timeMs in now - Reading.HISTORY_MS..now + 60_000 }
        contentDescription = if (points.isEmpty()) {
            "Glucose graph, no readings in the last 3 hours"
        } else {
            "Glucose graph, last 3 hours. Lowest ${points.minOf { it.mgDl }.coerceAtLeast(MIN)}, " +
                "highest ${points.maxOf { it.mgDl }.coerceAtMost(MAX)}"
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (points.isEmpty()) {
            label.textAlign = Paint.Align.CENTER
            canvas.drawText("No readings to graph yet", width / 2f, height / 2f, label)
            return
        }

        val inset = 5 * density
        val left = label.measureText("180") + inset
        val right = width - inset
        val top = inset
        val bottom = height - label.textSize - inset
        // Room for highs only when there are some, so normal changes stay easy to see.
        val highest = maxOf(DEFAULT_TOP, points.maxOf { it.mgDl } + 10).coerceAtMost(MAX)

        fun x(timeMs: Long) =
            right - (nowMs - timeMs).coerceAtLeast(0).toFloat() / Reading.HISTORY_MS * (right - left)
        // Dexcom sends LOW and HIGH as marker numbers, so keep those at the edges.
        fun y(mgDl: Int) =
            bottom - (mgDl.coerceIn(MIN, highest) - MIN).toFloat() / (highest - MIN) * (bottom - top)

        canvas.drawRect(left, y(BAND_HIGH), right, y(BAND_LOW), band)
        val middle = label.textSize * 0.35f
        label.textAlign = Paint.Align.RIGHT
        canvas.drawText("$BAND_HIGH", left - 3 * density, y(BAND_HIGH) + middle, label)
        canvas.drawText("$BAND_LOW", left - 3 * density, y(BAND_LOW) + middle, label)
        canvas.drawText("now", right, height - 2 * density, label)
        label.textAlign = Paint.Align.LEFT
        canvas.drawText("3h ago", left, height - 2 * density, label)

        // Break the line where readings are missing instead of guessing across the gap.
        path.rewind()
        points.forEachIndexed { index, point ->
            val joins = index > 0 && point.timeMs - points[index - 1].timeMs <= MAX_JOIN_MS
            if (joins) {
                path.lineTo(x(point.timeMs), y(point.mgDl))
            } else {
                path.moveTo(x(point.timeMs), y(point.mgDl))
                canvas.drawCircle(x(point.timeMs), y(point.mgDl), 1.5f * density, dot)
            }
        }
        canvas.drawPath(path, line)

        // Only a current reading gets the highlight.
        val latest = points.last()
        if (nowMs - latest.timeMs < Reading.STALE_AFTER_MS) {
            canvas.drawCircle(x(latest.timeMs), y(latest.mgDl), 4 * density, latestDot)
        }
    }

    private companion object {
        const val MIN = 40
        const val MAX = 400
        const val DEFAULT_TOP = 220
        const val BAND_LOW = 70
        const val BAND_HIGH = 180
        const val MAX_JOIN_MS = 11 * 60_000L
    }
}
