package com.unscroll.app.widget

import android.content.Context
import android.provider.Settings
import android.widget.RemoteViews
import com.unscroll.app.R
import com.unscroll.app.ui.mascot.MascotBitmap

/**
 * The moving mascot in the "Mascot" widget. Widgets can't run real animations, so we
 * draw a few pictures and the home screen flips through them by itself (a ViewFlipper,
 * res/layout/widget_mascot_frames.xml): a gentle bob or sway, with one blink per loop.
 * The home screen does the flipping, so it costs ScrollNah no battery.
 */
internal object MascotFrames {

    private const val FRAME_PX = 260

    // The 4 drawings: bob up, middle, bob down, and middle with eyes shut.
    private const val UP = 0
    private const val MID = 1
    private const val DOWN = 2
    private const val BLINK = 3

    /** Which drawing each of the 12 slots shows (one slot every 260 ms, about 3 s per loop). */
    private val SEQUENCE = intArrayOf(UP, MID, DOWN, MID, UP, MID, DOWN, MID, UP, MID, DOWN, BLINK)

    private val SLOTS = intArrayOf(
        R.id.frame_0, R.id.frame_1, R.id.frame_2, R.id.frame_3, R.id.frame_4, R.id.frame_5,
        R.id.frame_6, R.id.frame_7, R.id.frame_8, R.id.frame_9, R.id.frame_10, R.id.frame_11
    )

    /** False when "Remove animations" is on in the phone's settings. */
    fun animationsOn(context: Context): Boolean =
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

    /**
     * The day after Bloomy grows a flower: the newest flower opens again and again instead of the sway
     * (closed bud, half open, open, open with big sparkles), still 4 pictures.
     */
    private val BLOOM_SEQUENCE = intArrayOf(0, 0, 1, 1, 2, 3, 2, 3, 2, 3, 3, 3)
    private val BLOOM_FRAMES = listOf(0.15f to 0.8f, 0.55f to 0.9f, 1f to 1f, 1f to 1.25f) // (opening, sparkle size)

    fun remoteViews(context: Context, state: WidgetState, motion: Boolean): RemoteViews {
        val mood = if (state.asleep) com.unscroll.app.data.MoodLevel.HAPPY else state.mood
        val blooming = state.bloomDay && !state.asleep
        val drawings = if (blooming) {
            BLOOM_FRAMES.map { (opening, sparkle) ->
                MascotBitmap.frame(
                    state.theme, mood, state.flowers, FRAME_PX, 0f, false, state.budDays, state.reward,
                    opening = opening, twinkle = sparkle
                )
            }
        } else {
            listOf(-1f to false, 0f to false, 1f to false, 0f to true).map { (bob, blink) ->
                MascotBitmap.frame(state.theme, mood, state.flowers, FRAME_PX, bob, blink, state.budDays, state.reward, asleep = state.asleep)
            }
        }
        val views = RemoteViews(context.packageName, R.layout.widget_mascot_frames)
        SLOTS.forEachIndexed { i, id ->
            // The same picture objects are reused, so Android only sends 4 pictures, not 12.
            // With animations off, every slot shows the same still picture (the open flower on a new-flower day).
            val frame = when {
                !motion -> if (blooming) 2 else MID
                blooming -> BLOOM_SEQUENCE[i]
                else -> SEQUENCE[i]
            }
            views.setImageViewBitmap(id, drawings[frame])
        }
        // The frames are hidden from TalkBack; the widget as a whole says who it is and the mood.
        views.setContentDescription(
            R.id.mascot_frames,
            if (state.asleep) "${state.theme.mascotName}, asleep" else state.theme.moodPill(state.mood).replace(" · ", ", ")
        )
        return views
    }
}
