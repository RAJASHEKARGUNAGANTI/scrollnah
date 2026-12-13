package com.unscroll.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.unscroll.app.service.FocusRules
import com.unscroll.app.ui.screens.FocusTimerScreen
import com.unscroll.app.ui.theme.AppTheme

/**
 * The full-screen focus timer (see FocusTimerScreen). Hides the status and navigation bars, keeps
 * the screen on like a desk clock and dims it after a minute without a touch (a tap brightens it).
 * Once the focus is over, the phone may sleep as usual again.
 */
class FocusTimerActivity : ComponentActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private var focusOver = false
    private val dim = Runnable { setBrightness(DIM) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Opened from an old shortcut after the focus ended: nothing to time.
        if (savedInstanceState == null && !FocusRules.focusActive()) {
            finish()
            return
        }
        // Full screen: the bars come back for a moment with a swipe from the edge.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            AppTheme {
                FocusTimerScreen(onHide = { finish() }, onDone = { onFocusOver() })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        wakeUp()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(dim) // not on screen: no dimming timer running
    }

    // Any touch brightens the screen and starts the minute again.
    override fun onUserInteraction() {
        super.onUserInteraction()
        wakeUp()
    }

    private fun wakeUp() {
        handler.removeCallbacks(dim)
        setBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)
        if (!focusOver) handler.postDelayed(dim, DIM_AFTER_MS)
    }

    /** The time is up: normal brightness, and the screen may turn off again. */
    private fun onFocusOver() {
        focusOver = true
        handler.removeCallbacks(dim)
        setBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun setBrightness(value: Float) {
        window.attributes = window.attributes.apply { screenBrightness = value }
    }

    companion object {
        private const val DIM_AFTER_MS = 60_000L
        private const val DIM = 0.08f // low, but the time can still be read

        fun open(context: Context) {
            context.startActivity(Intent(context, FocusTimerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
        }

        /** For the Quick Settings tile, which opens it from outside the app. */
        fun intent(context: Context): Intent =
            Intent(context, FocusTimerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
