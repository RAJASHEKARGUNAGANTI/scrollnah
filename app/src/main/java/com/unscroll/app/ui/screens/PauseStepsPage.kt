package com.unscroll.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unscroll.app.data.PauseSteps
import com.unscroll.app.data.pauseReasons
import com.unscroll.app.ui.components.NeoButtonPrimary
import com.unscroll.app.ui.components.NeoShadowSurface
import com.unscroll.app.ui.components.Pic
import com.unscroll.app.ui.components.PicIcon
import com.unscroll.app.ui.theme.DisplayFontFamily
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.LightNeoColors
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.LocalNeoColors
import com.unscroll.app.ui.theme.Orange
import com.unscroll.app.ui.theme.White

/**
 * The Pause screen, one question at a time (PauseStyle.STEPS, chosen in Settings > Pause screen):
 * the breath, then "Why are you opening it?" (four big buttons), then one idea for that reason
 * from the idea printer. Leaving is always the biggest button; "Open for 5 minutes" is a small
 * link on the last step only. Locked screens (Beast, focus...) skip the question.
 *
 * PauseScreen works out the words and passes its own [pill], [mascot] and [breathingCircle], so
 * both styles say the same things. [planned] = the idea "My plan" has for this reason.
 */
@Composable
internal fun PauseStepsPage(
    step: PauseSteps.Step,
    title: String,
    subtitle: String,
    locked: Boolean,
    reason: String?,
    ideas: List<String>,
    ideaApps: Map<String, IdeaApp>,
    planned: String?,
    landscape: Boolean,
    compact: Boolean,
    pill: @Composable (Modifier) -> Unit,
    mascot: @Composable (Dp) -> Unit,
    breathingCircle: @Composable (Modifier) -> Unit,
    onReason: (String) -> Unit,
    onLeave: () -> Unit,
    onIdea: (String) -> Unit,
    onOpen: (() -> Unit)?
) {
    // Always the light design on orange, in dark mode too (like the classic page).
    CompositionLocalProvider(LocalNeoColors provides LightNeoColors, LocalContentColor provides Ink) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 14 }) togetherWith fadeOut(tween(140))
            },
            label = "pause step",
            modifier = Modifier
                .fillMaxSize()
                .background(Orange)
                .systemBarsPadding()
                .padding(horizontal = if (landscape) 28.dp else 22.dp)
                .padding(top = if (compact) 16.dp else 24.dp, bottom = 12.dp)
        ) { shown ->
            when (shown) {
                PauseSteps.Step.BREATHE -> BreatheStep(title, subtitle, landscape, compact, pill, mascot, breathingCircle)
                PauseSteps.Step.WHY -> WhyStep(landscape, compact, pill, mascot, onReason, onLeave)
                PauseSteps.Step.IDEA -> {
                    val heading = when {
                        locked -> title
                        ideas.isEmpty() -> "How about a little break?"
                        else -> PauseSteps.ideaTitle(reason)
                    }
                    IdeaStep(
                        heading, if (locked) subtitle else null, if (locked) "Take me home" else "Nah, I'm good",
                        landscape, mascot, onLeave, onOpen
                    ) { modifier ->
                        IdeaMachine(ideas, modifier, apps = ideaApps, wide = landscape, first = planned) { onIdea(it) }
                    }
                }
            }
        }
    }
}

/** Step 1: nothing to tap, just the mascot and 3-2-1. */
@Composable
private fun BreatheStep(
    title: String,
    subtitle: String,
    landscape: Boolean,
    compact: Boolean,
    pill: @Composable (Modifier) -> Unit,
    mascot: @Composable (Dp) -> Unit,
    breathingCircle: @Composable (Modifier) -> Unit
) {
    if (landscape) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            mascot(110.dp)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pill(Modifier)
                StepTitle(title, 30, TextAlign.Start)
                Text(subtitle, style = MaterialTheme.typography.bodyLarge)
            }
            breathingCircle(Modifier)
        }
        return
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        pill(Modifier)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            mascot(if (compact) 116.dp else 156.dp)
            StepTitle(title, if (compact) 30 else 36)
            Text(subtitle, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        breathingCircle(Modifier.padding(vertical = 12.dp))
    }
}

/** Step 2: "Why are you opening it?", four big buttons, or leave right away. */
@Composable
private fun WhyStep(
    landscape: Boolean,
    compact: Boolean,
    pill: @Composable (Modifier) -> Unit,
    mascot: @Composable (Dp) -> Unit,
    onReason: (String) -> Unit,
    onLeave: () -> Unit
) {
    val question = "Why are you opening it?"
    if (landscape) {
        TwoSides(pill, mascot) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StepTitle(question, 26, TextAlign.Start)
                pauseReasons.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { ReasonButton(it, Modifier.weight(1f)) { onReason(it) } }
                    }
                }
                Spacer(Modifier.height(4.dp)) // room for the last shadow
            }
            LeaveButton("Nah, I'm good", onLeave)
        }
        return
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp, Alignment.CenterVertically)
        ) {
            pill(Modifier)
            mascot(if (compact) 72.dp else 100.dp)
            StepTitle(question, if (compact) 26 else 31)
            pauseReasons.forEach { ReasonButton(it, Modifier.widthIn(max = 520.dp)) { onReason(it) } }
            Spacer(Modifier.height(2.dp))
        }
        LeaveButton("Nah, I'm good", onLeave)
        Spacer(Modifier.height(8.dp))
    }
}

/** Step 3: one idea. The [printer] shows nothing if the user has no ideas. */
@Composable
private fun IdeaStep(
    title: String,
    subtitle: String?,
    leave: String,
    landscape: Boolean,
    mascot: @Composable (Dp) -> Unit,
    onLeave: () -> Unit,
    onOpen: (() -> Unit)?,
    printer: @Composable (Modifier) -> Unit
) {
    if (landscape) {
        TwoSides(pill = null, mascot) { // no pill (like upright): more width for the ticket
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StepTitle(title, 24, TextAlign.Start)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                printer(Modifier)
                Spacer(Modifier.height(4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.weight(1f)) { LeaveButton(leave, onLeave) }
                if (onOpen != null) OpenLink(onOpen)
            }
        }
        return
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                mascot(84.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StepTitle(title, 26, TextAlign.Start)
                    if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                }
            }
            printer(Modifier)
        }
        LeaveButton(leave, onLeave)
        if (onOpen != null) OpenLink(onOpen) else Spacer(Modifier.height(8.dp))
    }
}

/** Sideways: the pill and the mascot on the left, everything to read and tap on the right. */
@Composable
private fun TwoSides(pill: (@Composable (Modifier) -> Unit)?, mascot: @Composable (Dp) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(
            Modifier
                .weight(if (pill != null) 0.5f else 0.34f)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            pill?.invoke(Modifier)
            mascot(if (pill != null) 100.dp else 88.dp)
        }
        Column(
            Modifier
                .weight(1.5f)
                .fillMaxHeight(),
            content = content
        )
    }
}

/** Each step's title. TalkBack reads it out when the step changes. */
@Composable
private fun StepTitle(text: String, size: Int, align: TextAlign = TextAlign.Center) {
    Text(
        text,
        style = MaterialTheme.typography.headlineMedium.copy(fontSize = size.sp, lineHeight = (size * 1.12f).sp),
        textAlign = align,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            }
    )
}

@Composable
private fun ReasonButton(reason: String, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    NeoShadowSurface(modifier.fillMaxWidth(), shape = shape, backgroundColor = White) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clip(shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PicIcon(reasonPic(reason), Modifier.padding(end = 14.dp), size = 26.dp)
            Text(PauseSteps.buttonText(reason), fontFamily = DisplayFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        }
    }
}

/** The little picture for a Pause screen reason (step 2, and "My plan" in Settings). */
internal fun reasonPic(reason: String): Pic = when (reason) {
    "Bored" -> Pic.HOURGLASS
    "Replying to someone" -> Pic.CHAT
    "Pure habit" -> Pic.REPEAT
    else -> Pic.BRIEFCASE
}

@Composable
private fun LeaveButton(text: String, onLeave: () -> Unit) =
    NeoButtonPrimary(
        text,
        onClick = onLeave,
        modifier = Modifier
            .widthIn(max = 520.dp)
            .padding(top = 12.dp),
        backgroundColor = Lime
    )

/** "Open for 5 minutes": always there on the last step, but the small one. */
@Composable
private fun OpenLink(onOpen: () -> Unit) {
    Box(
        Modifier
            .padding(top = 8.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("Open for 5 minutes", fontWeight = FontWeight.Bold, fontSize = 16.sp, textDecoration = TextDecoration.Underline)
    }
}
