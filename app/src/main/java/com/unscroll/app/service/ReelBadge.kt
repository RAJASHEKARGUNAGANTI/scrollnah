package com.unscroll.app.service

import android.accessibilityservice.AccessibilityService
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ImageView
import android.widget.TextView
import androidx.core.animation.doOnEnd
import com.unscroll.app.R
import com.unscroll.app.data.BadgeSpot
import com.unscroll.app.data.ReelLimit
import java.text.NumberFormat
import kotlin.math.hypot

/**
 * Today's Reels/Shorts count with the mascot, over the Reels or Shorts viewer
 * (res/layout/overlay_reel_badge.xml). It starts at the top; a finger can drag it anywhere, and
 * swiping it off the screen hides it until Reels/Shorts are opened again (see [BadgeSpot]).
 *
 * It's an Accessibility overlay window, which only the tracker ([FeatureWatchService]) can add:
 * it needs no "Display over other apps" permission. Only touches on the badge itself are used;
 * everywhere else they go to the app underneath. Call from the main thread.
 */
object ReelBadge {

    /** Size of the mascot picture in the badge. */
    const val MASCOT_DP = 34

    /** Where the user put it (saved in the settings). */
    var place = BadgeSpot.DEFAULT
        set(value) {
            if (field == value) return
            field = value
            settle()
        }

    /** Dropped in a new place: save it. */
    var onMoved: (BadgeSpot.Place) -> Unit = {}

    /** Swiped off the screen: keep it away until next time. */
    var onSwipedAway: () -> Unit = {}

    private var shown: View? = null
    private var shownCount = -1
    private var params: WindowManager.LayoutParams? = null
    private var dragging = false
    private var slide: ValueAnimator? = null // going back inside, or off the screen

    /** Shows today's [count] ("32", or "32/50" with a daily reels [limit]). */
    @SuppressLint("InflateParams") // a window has no parent view
    fun show(service: AccessibilityService, count: Int, limit: Int?, mascot: Bitmap) {
        val view = shown ?: try {
            LayoutInflater.from(service).inflate(R.layout.overlay_reel_badge, null).also { fill(it, count, limit, mascot); add(service, it) }
        } catch (e: Exception) {
            return // the phone refused the window
        }
        shown = view
        fill(view, count, limit, mascot)
        // A small hop when the number goes up.
        if (count > shownCount && shownCount >= 0 && !dragging) {
            view.animate().cancel()
            view.scaleX = 1.15f
            view.scaleY = 1.15f
            view.animate().scaleX(1f).scaleY(1f).setDuration(220).start()
        }
        shownCount = count
    }

    private fun fill(view: View, count: Int, limit: Int?, mascot: Bitmap) {
        view.findViewById<ImageView>(R.id.reel_badge_mascot).setImageBitmap(mascot)
        // "1,234" with the phone's grouping (en-IN phones: "1,23,456").
        view.findViewById<TextView>(R.id.reel_badge_count).text =
            ReelLimit.progress(NumberFormat.getIntegerInstance().format(count), limit)
        view.contentDescription = (if (count == 1) "1 reel today" else "$count reels today") +
            (if (limit != null) " of $limit" else "")
    }

    fun hide() {
        val view = shown ?: return
        shown = null
        shownCount = -1
        params = null
        dragging = false
        stopSlide()
        try {
            view.context.getSystemService(WindowManager::class.java).removeView(view)
        } catch (e: Exception) {
            // Already gone.
        }
    }

    /** Puts the badge at its [place] again: after a rotation, or when the number got wider. */
    fun settle() {
        val view = shown ?: return
        if (dragging || slide != null || view.width == 0) return
        val (x, y) = BadgeSpot.corner(place, screenOf(view), view.width, view.height)
        moveTo(view, x, y)
    }

    private fun moveTo(view: View, x: Int, y: Int) {
        val p = params ?: return
        if (p.x == x && p.y == y) return
        p.x = x
        p.y = y
        try {
            view.context.getSystemService(WindowManager::class.java).updateViewLayout(view, p)
        } catch (e: Exception) {
            // The window is gone.
        }
    }

    private fun add(service: AccessibilityService, view: View) {
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            // Not focusable: typing, the back button and every touch beside the badge stay with the app.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, // it may be dragged over the edge
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT // plain screen positions, also in right-to-left languages
            if (Build.VERSION.SDK_INT >= 30) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            else if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            if (Build.VERSION.SDK_INT >= 34) setCanPlayMoveAnimation(false) // follow the finger at once
        }
        view.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val (x, y) = BadgeSpot.corner(place, screenOf(view), view.measuredWidth, view.measuredHeight)
        p.x = x
        p.y = y
        view.setOnTouchListener(Drag(ViewConfiguration.get(service).scaledTouchSlop))
        view.accessibilityDelegate = HideAction
        view.addOnLayoutChangeListener { v, left, top, right, bottom, oldLeft, _, oldRight, _ ->
            // Parked at the side of the screen: a drag there must not become Android's "back" swipe.
            if (Build.VERSION.SDK_INT >= 29) v.systemGestureExclusionRects = listOf(Rect(0, 0, right - left, bottom - top))
            if (right - left != oldRight - oldLeft) v.post { settle() }
        }
        params = p
        service.getSystemService(WindowManager::class.java).addView(view, p)
    }

    /** The finger on the badge: a drag moves it, and letting go past the edge (or a flick) sends it away. */
    private class Drag(private val slop: Int) : View.OnTouchListener {
        private var downX = 0f
        private var downY = 0f
        private var startX = 0
        private var startY = 0
        private var speed: VelocityTracker? = null

        @SuppressLint("ClickableViewAccessibility") // a tap does nothing; TalkBack has its own way to hide it
        override fun onTouch(v: View, event: MotionEvent): Boolean {
            val p = params ?: return false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    stopSlide()
                    downX = event.rawX
                    downY = event.rawY
                    startX = p.x
                    startY = p.y
                    speed?.recycle()
                    speed = VelocityTracker.obtain()
                    track(event)
                }
                MotionEvent.ACTION_MOVE -> {
                    track(event)
                    follow(v, event, p)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val lifted = event.actionMasked == MotionEvent.ACTION_UP
                    if (lifted) follow(v, event, p) // the last bit of a quick flick comes only with the lift
                    val tracker = speed
                    speed = null
                    tracker?.computeCurrentVelocity(1000)
                    // A very short flick has too few positions to measure: then its average speed counts.
                    val (speedX, speedY) = if (lifted) BadgeSpot.flickSpeed(
                        tracker?.xVelocity ?: 0f, tracker?.yVelocity ?: 0f,
                        event.rawX - downX, event.rawY - downY, event.eventTime - event.downTime
                    ) else 0f to 0f
                    tracker?.recycle()
                    if (dragging) {
                        dragging = false
                        drop(v, p, speedX, speedY)
                    } else { // only a tap, maybe on a badge that was sliding back
                        v.alpha = 1f
                        settle()
                    }
                }
            }
            return true
        }

        private fun follow(v: View, event: MotionEvent, p: WindowManager.LayoutParams) {
            val dx = event.rawX - downX
            val dy = event.rawY - downY
            if (!dragging && hypot(dx, dy) > slop) dragging = true
            if (!dragging) return
            moveTo(v, startX + dx.toInt(), startY + dy.toInt())
            // It fades while it's past the edge: let go now and it's gone.
            v.alpha = 1f - 0.7f * BadgeSpot.outside(p.x.toFloat(), p.y.toFloat(), screenOf(v), v.width, v.height)
        }

        /** Measured on the screen, not on the badge, as the badge moves along with the finger. */
        private fun track(event: MotionEvent) {
            val onScreen = MotionEvent.obtain(event)
            onScreen.setLocation(event.rawX, event.rawY)
            speed?.addMovement(onScreen)
            onScreen.recycle()
        }
    }

    private fun drop(view: View, p: WindowManager.LayoutParams, speedX: Float, speedY: Float) {
        val screen = screenOf(view)
        val density = view.resources.displayMetrics.density
        if (BadgeSpot.swipedOff(p.x, p.y, speedX, speedY, density, screen, view.width, view.height)) {
            // Out past the nearest side it was heading for.
            val (toX, toY) = exit(p.x + speedX * 0.15f, p.y + speedY * 0.15f, screen, view)
            slideTo(view, p, toX ?: p.x, toY ?: p.y) { sendAway() }
        } else {
            val dropped = BadgeSpot.placeAt(p.x, p.y, screen, view.width, view.height)
            val (x, y) = BadgeSpot.corner(dropped, screen, view.width, view.height)
            view.animate().alpha(1f).setDuration(SLIDE_MS).start()
            slideTo(view, p, x, y) {
                place = dropped
                onMoved(dropped)
            }
        }
    }

    /** Just outside the side it's furthest over: an x or a y (the other one stays). */
    private fun exit(x: Float, y: Float, screen: BadgeSpot.Screen, view: View): Pair<Int?, Int?> {
        val overLeft = -x / view.width
        val overRight = (x + view.width - screen.width) / view.width
        val overTop = -y / view.height
        val overBottom = (y + view.height - screen.height) / view.height
        return when (maxOf(overLeft, overRight, overTop, overBottom)) {
            overLeft -> -view.width to null
            overRight -> screen.width to null
            overTop -> null to -view.height
            else -> null to screen.height
        }
    }

    private fun slideTo(view: View, p: WindowManager.LayoutParams, toX: Int, toY: Int, then: () -> Unit) {
        val fromX = p.x
        val fromY = p.y
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = SLIDE_MS
            addUpdateListener {
                val t = it.animatedValue as Float
                moveTo(view, (fromX + (toX - fromX) * t).toInt(), (fromY + (toY - fromY) * t).toInt())
            }
            doOnEnd {
                // Stopped by a new touch or by hide(): then [slide] isn't this one any more.
                if (slide === this && shown === view) {
                    slide = null
                    then()
                }
            }
        }
        slide = animator
        animator.start()
    }

    private fun stopSlide() {
        val running = slide
        slide = null // first, so its end does nothing
        running?.cancel()
    }

    private fun sendAway() {
        hide()
        onSwipedAway()
    }

    /** With TalkBack: "Hide until next time" among the badge's actions. */
    private object HideAction : View.AccessibilityDelegate() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.addAction(AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_DISMISS, "Hide until next time"))
        }

        override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
            if (action != AccessibilityNodeInfo.ACTION_DISMISS) return super.performAccessibilityAction(host, action, args)
            sendAway()
            return true
        }
    }

    /** The whole screen, and the parts the badge keeps clear of (bars, camera hole, a small margin). */
    private fun screenOf(view: View): BadgeSpot.Screen {
        val windows = view.context.getSystemService(WindowManager::class.java)
        val margin = (6 * view.resources.displayMetrics.density).toInt()
        if (Build.VERSION.SDK_INT >= 30) {
            val metrics = windows.maximumWindowMetrics
            val bars = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            return BadgeSpot.Screen(
                metrics.bounds.width(), metrics.bounds.height(),
                bars.left + margin, bars.top + margin, bars.right + margin, bars.bottom + margin
            )
        }
        @Suppress("DEPRECATION")
        val size = Point().also { windows.defaultDisplay.getRealSize(it) }
        return BadgeSpot.Screen(size.x, size.y, margin, bar(view, "status_bar_height") + margin, margin, bar(view, "navigation_bar_height") + margin)
    }

    private fun bar(view: View, name: String): Int {
        val id = view.resources.getIdentifier(name, "dimen", "android")
        return if (id > 0) view.resources.getDimensionPixelSize(id) else 0
    }

    private const val SLIDE_MS = 160L
}
