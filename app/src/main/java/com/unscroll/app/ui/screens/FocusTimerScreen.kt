package com.unscroll.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.unscroll.app.appContainer
import com.unscroll.app.data.MoodLevel
import com.unscroll.app.data.ParentLock
import com.unscroll.app.data.Strictness
import com.unscroll.app.service.FocusRules
import com.unscroll.app.service.SoundFx
import com.unscroll.app.ui.components.Confetti
import com.unscroll.app.ui.components.ConfettiBurst
import com.unscroll.app.ui.components.NeoButtonOutline
import com.unscroll.app.ui.components.NeoButtonPrimary
import com.unscroll.app.ui.components.NeoPill
import com.unscroll.app.ui.components.UnlockDialog
import com.unscroll.app.ui.components.duration
import com.unscroll.app.ui.components.spokenDuration
import com.unscroll.app.ui.mascot.LocalMascot
import com.unscroll.app.ui.mascot.Mascot
import com.unscroll.app.ui.theme.DisplayFontFamily
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.LightNeoColors
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.LocalNeoColors
import com.unscroll.app.ui.theme.Orange
import com.unscroll.app.ui.theme.PillShape
import com.unscroll.app.ui.theme.White
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId

/**
 * The full-screen focus timer (opened from Home, see FocusTimerActivity): the mascot inside a ring
 * that empties as the focus runs, a big countdown and the end time. When the time is up: confetti,
 * the happy sound and "30 minutes of focus done!". [onDone] tells the window it may sleep again.
 */
@Composable
fun FocusTimerScreen(onHide: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val container = appContainer()
    val strictness by container.settings.strictness.collectAsStateWithLifecycle(initialValue = Strictness.FIRM)
    val mascotName = LocalMascot.current.theme.mascotName

    // The focus as it was when the timer opened: its end and length (for the ring).
    val endsAt = remember { FocusRules.focusEndsAt() }
    val totalMs = remember {
        val length = FocusRules.focusLengthMinutes() * 60_000L
        if (length > 0) length else (endsAt - System.currentTimeMillis()).coerceAtLeast(1L)
    }

    // A tick every second, only while the screen is visible (no work in the background).
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(Unit) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = System.currentTimeMillis()
                delay(1_000L - now % 1_000L) // on the second, so the digits change evenly
            }
        }
    }
    val leftMs = (endsAt - now).coerceAtLeast(0L)
    // Ended early somewhere else (Settings or the Quick Settings tile): nothing to show.
    val endedElsewhere = !FocusRules.focusActive() && leftMs > 0
    LaunchedEffect(endedElsewhere) { if (endedElsewhere) onHide() }
    val done = leftMs == 0L

    // Celebrate once: [celebrated] survives turning the phone, [burst] doesn't (no second burst then).
    var celebrated by rememberSaveable { mutableStateOf(false) }
    var burst by remember { mutableStateOf(false) }
    LaunchedEffect(done) {
        if (done) {
            onDone()
            if (!celebrated) {
                celebrated = true
                burst = true
                SoundFx.play(context, SoundFx.Sfx.HAPPY)
            }
        }
    }

    var askingParent by remember { mutableStateOf(false) }
    fun endEarly() {
        FocusRules.endFocus()
        com.unscroll.app.service.FocusTileService.refresh(context)
        onHide()
    }

    // Lime page, ink text (never white on lime), light colours even in dark mode.
    CompositionLocalProvider(LocalNeoColors provides LightNeoColors, LocalContentColor provides Ink) {
        var burstFrom by remember { mutableStateOf<Offset?>(null) }
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(Lime)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val landscape = maxWidth > maxHeight
            // The ring fits the space: smaller on short phones and sideways.
            val short = maxHeight < 700.dp // e.g. 360x640 phones: a smaller ring so the buttons fit too
            val ring = if (landscape) minOf(maxHeight * 0.8f, maxWidth * 0.45f) else minOf(maxWidth * 0.78f, maxHeight * (if (short) 0.32f else 0.42f))
            val clockWidth = if (landscape) maxWidth * 0.45f else maxWidth - 48.dp

            val picture: @Composable () -> Unit = {
                TimerRing(
                    size = ring,
                    left = if (done) 1f else leftMs.toFloat() / totalMs,
                    mood = if (done) MoodLevel.THRIVING else MoodLevel.HAPPY,
                    mascotName = mascotName,
                    modifier = Modifier.onGloballyPositioned { burstFrom = it.boundsInRoot().center }
                )
            }
            val words: @Composable () -> Unit = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(max = 480.dp)
                ) {
                    if (done) {
                        val minutes = (totalMs / 60_000L).toInt()
                        Text(
                            "${duration(minutes)} of focus done!",
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() }
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Nice one. Your apps are open again, and I'm proud of you. – $mascotName",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        NeoButtonPrimary("Back to ScrollNah", onClick = onHide, backgroundColor = White)
                    } else {
                        Countdown(leftMs, clockWidth)
                        Text(
                            "Your time-sinks are locked until ${clock(endsAt)}.",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("I'm guarding the door. – $mascotName", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(20.dp))
                        NeoButtonOutline("Hide timer", onClick = onHide)
                        if (strictness == Strictness.BEAST) {
                            Text(
                                "Beast mode: no ending early.",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 14.dp)
                            )
                        } else {
                            Text(
                                "End early",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .clip(PillShape)
                                    .clickable(role = Role.Button) { if (ParentLock.isLocked) askingParent = true else endEarly() }
                                    .semantics { contentDescription = "End focus early" }
                                    .heightIn(min = 44.dp)
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }

            // Scrolls if it doesn't fit (small phones with big text), so the buttons are never cut off.
            if (landscape) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)
                ) {
                    picture()
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        NeoPill(if (done) "Focus done" else "Focus mode")
                        Spacer(Modifier.height(12.dp))
                        words()
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (short) 10.dp else 16.dp, Alignment.CenterVertically)
                ) {
                    NeoPill(if (done) "Focus done" else "Focus mode")
                    picture()
                    words()
                }
            }
            if (burst) ConfettiBurst(Confetti.STREAK, burstFrom, Modifier.matchParentSize())
        }
    }

    if (askingParent) {
        UnlockDialog(
            subtitle = "Ending focus early needs the parent PIN or pattern.",
            onUnlocked = {
                askingParent = false
                ParentLock.lock() // just this once
                endEarly()
            },
            onDismiss = { askingParent = false }
        )
    }
}

/** The mascot inside a thick ring; the orange part is the time [left] (1 = all of it), emptying clockwise. */
@Composable
private fun TimerRing(size: Dp, left: Float, mood: MoodLevel, mascotName: String, modifier: Modifier = Modifier) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = 18.dp.toPx()
            val edge = 2.dp.toPx()
            val shadow = 4.dp.toPx()
            val inset = stroke / 2 + edge + shadow
            val arcSize = Size(this.size.width - 2 * inset, this.size.height - 2 * inset)
            val topLeft = Offset(inset, inset)
            // Neo-brutalist: a hard ink shadow down-right, an ink outline, then the white track.
            drawArc(Ink, 0f, 360f, false, topLeft + Offset(shadow, shadow), arcSize, style = Stroke(stroke + 2 * edge))
            drawArc(Ink, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke + 2 * edge))
            drawArc(White, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            if (left > 0f) {
                drawArc(Orange, -90f, 360f * left.coerceIn(0f, 1f), false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        val about = if (mood == MoodLevel.THRIVING) "cheering" else "focusing with you"
        Mascot(mood = mood, size = size * 0.52f, contentDescription = "$mascotName, $about")
    }
}

/** "24:13" (or "1:24:13"), as big as fits [width]; read out by the minute, not every second. */
@Composable
private fun Countdown(leftMs: Long, width: Dp) {
    val seconds = (leftMs + 999L) / 1_000L
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    val text = if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    val minutesLeft = ((leftMs + 59_999L) / 60_000L).toInt()
    // About 0.62 of the font size per character; never bigger than 76 sp, whatever the phone's text size.
    val fontScale = LocalDensity.current.fontScale
    val fontSize = (minOf(76f, width.value / (text.length * 0.62f)) / fontScale).sp
    Text(
        text,
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = fontSize,
        maxLines = 1,
        modifier = Modifier.clearAndSetSemantics { contentDescription = "${spokenDuration(minutesLeft)} of focus left" }
    )
}

/** "3:45 PM" for a time in milliseconds. */
private fun clock(ms: Long): String {
    val t = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime()
    return FocusRules.formatTime(t.hour * 60 + t.minute)
}
