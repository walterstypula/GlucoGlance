package dev.personal.glucoseglance

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Sign-in screen, and the current reading once signed in. */
class MainActivity : Activity() {
    private val scope = MainScope()
    private var ticker: Job? = null
    private lateinit var column: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setGravity(Gravity.CENTER_HORIZONTAL)
        }
        setContentView(
            ScrollView(this).apply {
                setBackgroundColor(Color.BLACK)
                isFillViewport = true
                addView(column)
            },
        )
    }

    override fun onStart() {
        super.onStart()
        if (Store(this).signedIn) showReading() else showSignIn(Store(this).status)
    }

    override fun onStop() {
        ticker?.cancel()
        super.onStop()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    /** Wide margins keep content clear of the round edge. */
    private fun setMargins(top: Float) {
        val metrics = resources.displayMetrics
        val side = (metrics.widthPixels * 0.12f).toInt()
        val bottom = (metrics.heightPixels * 0.2f).toInt()
        column.setPadding(side, (metrics.heightPixels * top).toInt(), side, bottom)
    }

    private fun showSignIn(message: String?) {
        ticker?.cancel()
        // Keeps the password out of screenshots and the recent-apps view.
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setMargins(top = 0.2f)
        column.removeAllViews()
        addText("Dexcom sign-in", 18f)
        val info = addText(message ?: "Use your own login, not a follower's.", 13f, GREY)
        val username = addField(
            "Username or email",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
        )
        val password = addField(
            "Password",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
        )
        lateinit var button: Button
        button = addButton("Sign in") {
            val name = username.text.toString().trim()
            val secret = password.text.toString()
            if (name.isEmpty() || secret.isEmpty()) {
                info.text = "Enter both your username and password."
                return@addButton
            }
            button.isEnabled = false
            info.text = "Signing in…"
            scope.launch {
                val error = GlucoseRepository.signIn(applicationContext, name, secret)
                if (error == null) {
                    showReading()
                } else {
                    info.text = error
                    button.isEnabled = true
                }
            }
        }
    }

    private fun showReading() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        // Starts high so the number, direction and graph fit without scrolling.
        setMargins(top = 0.08f)
        column.removeAllViews()
        val value = addText("", 36f).apply { includeFontPadding = false }
        val direction = addText("", 16f).apply { setPadding(0, 0, 0, 0) }
        val details = addText("", 13f, GREY).apply { setPadding(0, 0, 0, 0) }
        val graph = GraphView(this).also {
            val density = resources.displayMetrics.density
            val params = LinearLayout.LayoutParams(
                MATCH_PARENT, (GRAPH_HEIGHT_DP * density).toInt(),
            )
            val side = (GRAPH_SIDE_DP * density).toInt()
            params.setMargins(side, 0, side, 0)
            column.addView(it, params)
        }
        addText("Don't use this for treatment decisions. Check your Dexcom app.", 12f, GREY)
        addButton("Sign out") {
            ticker?.cancel()
            scope.launch {
                GlucoseRepository.signOut(applicationContext)
                Schedule.next(applicationContext)
                Schedule.updateWatchFace(applicationContext)
                showSignIn(null)
            }
        }

        fun render() {
            val store = Store(this)
            val now = System.currentTimeMillis()
            val reading = store.reading?.takeIf { it.isFresh(now) }
            value.text = reading?.shortText ?: "---"
            direction.text = reading?.trendWords?.replaceFirstChar { it.uppercase() }.orEmpty()
            direction.visibility = if (reading == null) View.GONE else View.VISIBLE
            graph.show(store.history, now)
            details.text = if (reading == null) {
                store.status ?: "Waiting for a reading…"
            } else {
                val minutes = ((now - reading.timeMs) / 60_000).coerceAtLeast(0)
                listOfNotNull("mg/dL, $minutes min ago", store.status).joinToString("\n")
            }
        }

        ticker?.cancel()
        ticker = scope.launch {
            var shownMs: Long? = null
            while (true) {
                render()
                GlucoseRepository.refresh(applicationContext)
                if (!Store(applicationContext).signedIn) {
                    Schedule.next(applicationContext)
                    Schedule.updateWatchFace(applicationContext)
                    showSignIn(Store(applicationContext).status)
                    return@launch
                }
                render()
                val latestMs = Store(applicationContext).reading?.timeMs
                if (latestMs != shownMs) {
                    shownMs = latestMs
                    Schedule.updateWatchFace(applicationContext)
                }
                Schedule.next(applicationContext)
                delay(15_000)
            }
        }
    }

    private fun addText(value: String, size: Float, color: Int = Color.WHITE) =
        TextView(this).also {
            it.text = value
            it.textSize = size
            it.setTextColor(color)
            it.gravity = Gravity.CENTER
            it.setPadding(0, 6, 0, 6)
            column.addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }

    private fun addField(label: String, type: Int) =
        EditText(this).also {
            it.hint = label
            it.inputType = type
            it.textSize = 15f
            it.setSingleLine()
            // setSingleLine can reset masking, so apply the type again.
            it.inputType = type
            column.addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }

    private fun addButton(label: String, onClick: () -> Unit) =
        Button(this).also {
            it.text = label
            it.setAllCaps(false)
            it.setOnClickListener { onClick() }
            column.addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }

    private companion object {
        const val GRAPH_HEIGHT_DP = 88
        const val GRAPH_SIDE_DP = 6
        val GREY = Color.rgb(190, 190, 190)
    }
}
