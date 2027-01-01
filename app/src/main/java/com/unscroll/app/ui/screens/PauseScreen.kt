@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.unscroll.app.ui.screens

import androidx.compose.ui.platform.LocalContext
import com.unscroll.app.service.SoundFx
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unscroll.app.appContainer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unscroll.app.data.AskHowLong
import com.unscroll.app.data.MoodLevel
import com.unscroll.app.data.PauseSteps
import com.unscroll.app.data.PauseStyle
import com.unscroll.app.data.pauseReasons
import com.unscroll.app.service.FocusRules
import com.unscroll.app.service.PauseReason
import com.unscroll.app.ui.components.NeoButtonOutline
import com.unscroll.app.ui.components.NeoButtonPrimary
import com.unscroll.app.ui.components.NeoChip
import com.unscroll.app.ui.components.NeoPill
import com.unscroll.app.ui.components.NeoShadowSurface
import com.unscroll.app.ui.components.ordinal
import com.unscroll.app.ui.mascot.LocalMascot
import com.unscroll.app.ui.mascot.Mascot
import com.unscroll.app.ui.mascot.MascotLines
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.LightNeoColors
import com.unscroll.app.ui.theme.LocalNeoColors
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.Orange
import com.unscroll.app.ui.theme.White
import kotlinx.coroutines.delay

/**
 * The full-orange pause screen: everything on one page, or one question at a time if the user
 * chose that in Settings (PauseStepsPage.kt).
 *
 * @param maxOpens the app's daily open limit, for [PauseReason.OPENS].
 * @param groupName the shared budget that ran out ([limitMinutes] is then the group's), or null.
 * @param locked Beast mode: no reason chips and no "+5 minutes", only "Take me home".
 * @param onAllowFiveMinutes null hides the button (also used for Beast mode).
 * @param picksLeft, backAt "Ask how long" blocks: picks left, and when its 2 hours end (the app opens again).
 * @param onDecline leaving the app: the reason chip picked (or null), the idea picked with the
 *   idea machine's "I'll do it" (null for "Nah, I'm good" / "Take me home"), and the app that idea
 *   opens (null = the home screen).
 * @param appPackage the app being paused: an idea never opens it.
 */
@Composable
fun PauseScreen(
    appName: String,
    openCount: Int?,
    limitMinutes: Int?,
    maxOpens: Int? = null,
    groupName: String? = null,
    locked: Boolean = false,
    reason: PauseReason = PauseReason.LIMIT,
    picksLeft: Int? = null,
    backAt: Long? = null,
    isPreview: Boolean = false,
    appPackage: String? = null,
    onDecline: (reason: String?, idea: String?, open: IdeaApp?) -> Unit = { _, _, _ -> },
    onAllowFiveMinutes: ((reason: String?) -> Unit)? = {}
) {
    // 3, 2, 1 breathing countdown. "Open for 5 minutes" only works once it's done.
    // Saved, so turning the phone doesn't start the breath (or the steps) over.
    var secondsLeft by rememberSaveable { mutableIntStateOf(3) }
    var breathingDone by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        if (breathingDone) return@LaunchedEffect
        SoundFx.play(context, SoundFx.Sfx.SAD) // the mascot's little "uh-oh"
        while (secondsLeft > 1) {
            delay(1000)
            secondsLeft -= 1
        }
        delay(1000)
        breathingDone = true
    }

    var selectedReason by rememberSaveable { mutableStateOf<String?>(null) }
    val settings = appContainer().settings
    val insteadIdeas by settings.insteadIdeas.collectAsStateWithLifecycle(emptyList())
    // Classic (one page, the default) or step by step; null for a moment while it loads.
    val style by settings.pauseStyle.collectAsStateWithLifecycle<PauseStyle?>(null)
    val plan by settings.pausePlan.collectAsStateWithLifecycle(emptyMap())
    val ideaApps = rememberIdeaApps(insteadIdeas, paused = appPackage)

    // "Ask how long": when the app opens again, e.g. "4:35 PM".
    val backAtText = backAt?.let {
        val t = java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalTime()
        FocusRules.formatTime(t.hour * 60 + t.minute)
    } ?: "later"
    val pillText = when {
        reason == PauseReason.ASK_TIME_UP -> "Time's up"
        reason == PauseReason.ASK_BLOCKED -> "3 times in ${AskHowLong.WINDOW_TEXT}"
        reason == PauseReason.FOCUS -> "Focus mode"
        reason == PauseReason.BEDTIME -> "Bedtime"
        reason == PauseReason.WORK -> "Work hours"
        locked -> "Locked till tomorrow"
        reason == PauseReason.REELS -> if (maxOpens != null) "$maxOpens reels today" else "Reel limit reached"
        openCount == null -> "Limit reached"
        openCount <= 1 -> "1st time today"
        else -> "${ordinal(openCount)} time today"
    }
    val title = when {
        reason == PauseReason.ASK_TIME_UP -> "Time's up for $appName."
        reason == PauseReason.ASK_BLOCKED -> "That's 3 times in ${AskHowLong.WINDOW_TEXT}."
        reason == PauseReason.FOCUS -> "Focus mode is on."
        reason == PauseReason.BEDTIME -> "It's bedtime. $appName can wait."
        reason == PauseReason.WORK -> "Work time. $appName can wait."
        locked -> "That's it for $appName today."
        else -> "Woah. $appName again?"
    }
    val subtitle = when (reason) {
        PauseReason.FOCUS -> {
            val left = ((FocusRules.focusRemainingMs() + 59_999L) / 60_000L).toInt()
            "$appName is paused for $left more ${if (left == 1) "minute" else "minutes"}. I'm guarding the door."
        }
        PauseReason.WORK ->
            "I'm keeping $appName paused until ${FocusRules.formatTime(FocusRules.workHours().endMinutes)}. You've got this."
        PauseReason.BEDTIME ->
            "I'm sleepy. $appName is paused until ${FocusRules.formatTime(FocusRules.bedtime().endMinutes)}."
        PauseReason.LIMIT -> when {
            locked -> MascotLines.lockedSubtitle(appName)
            groupName != null && limitMinutes != null -> MascotLines.groupSubtitle(groupName, limitMinutes)
            else -> MascotLines.pauseSubtitle(limitMinutes)
        }
        PauseReason.OPENS ->
            if (locked) MascotLines.lockedSubtitle(appName) else MascotLines.opensSubtitle(maxOpens)
        PauseReason.REELS ->
            if (locked) MascotLines.lockedSubtitle(appName) else MascotLines.reelsSubtitle(maxOpens)
        PauseReason.ASK_TIME_UP -> {
            val picked = limitMinutes?.let { "your $it minutes" } ?: "the time you picked"
            when {
                picksLeft == null || picksLeft <= 0 ->
                    "That was $picked, and your last time for now. $appName opens again at $backAtText."
                else ->
                    "That was $picked. You can open $appName ${picksLeft} more ${if (picksLeft == 1) "time" else "times"} before $backAtText, if you really need to."
            }
        }
        PauseReason.ASK_BLOCKED -> "$appName opens again at $backAtText. Let's do something else till then."
    }

    // Layout depends on the screen: sideways phones get two columns; shorter phones
    // (e.g. 1080x1920, big text) put the mascot and the breathing circle side by side.
    val config = LocalConfiguration.current
    val landscape = config.screenWidthDp > config.screenHeightDp
    val compact = landscape || config.screenHeightDp < 820

    // ---- The pieces of the page (arranged below for portrait or landscape) ----

    val pill: @Composable (Modifier) -> Unit = { modifier ->
        NeoPill(text = if (isPreview) "Preview · $pillText" else pillText, modifier = modifier)
    }

    // The 3-2-1 circle.
    val breathingCircle: @Composable (Modifier) -> Unit = { modifier ->
        NeoShadowSurface(
            modifier = modifier
                // Step by step has the room to grow with large text, so the words stay inside.
                .size((if (compact) 104.dp else 116.dp) * (if (style == PauseStyle.STEPS) config.fontScale.coerceIn(1f, 1.3f) else 1f))
                .clearAndSetSemantics {
                    contentDescription = if (breathingDone) "Breathing done. Nice one." else "Breathe in. $secondsLeft"
                },
            shape = CircleShape,
            backgroundColor = White // the breathing circle stays white on the orange page
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(secondsLeft.toString(), style = MaterialTheme.typography.headlineLarge.copy(fontSize = 40.sp))
                Text(if (breathingDone) "nice one" else "breathe in", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }

    // The mascot with its name tag (this screen is the mascot talking to you).
    val mascotWithName: @Composable (Dp) -> Unit = { size ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Mascot(
                mood = MoodLevel.WORRIED,
                size = size,
                onOrange = true,
                contentDescription = "${LocalMascot.current.theme.mascotName} looks worried"
            )
            Text(
                LocalMascot.current.theme.mascotName,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.clearAndSetSemantics {} // the mascot's description already says the name
            )
        }
    }

    if (style == null) {
        Box(Modifier.fillMaxSize().background(Orange))
        return
    }
    if (style == PauseStyle.STEPS) {
        PauseStepsPage(
            step = PauseSteps.step(breathingDone, locked, selectedReason),
            title = title,
            subtitle = subtitle,
            locked = locked,
            reason = selectedReason,
            ideas = insteadIdeas,
            ideaApps = ideaApps,
            planned = PauseSteps.planned(selectedReason, plan, insteadIdeas),
            landscape = landscape,
            compact = compact,
            pill = pill,
            mascot = mascotWithName,
            breathingCircle = breathingCircle,
            onReason = { selectedReason = it },
            onLeave = {
                SoundFx.play(context, SoundFx.Sfx.HAPPY)
                onDecline(selectedReason, null, null)
            },
            onIdea = { idea -> onDecline(selectedReason, idea, ideaApps[idea]) },
            onOpen = if (locked) null else onAllowFiveMinutes?.let { open -> { open(selectedReason) } }
        )
        return
    }

    val titleAndSubtitle: @Composable () -> Unit = {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (compact) 28.sp else 32.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { heading() }
        )
        Text(subtitle, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    // Beside the mascot (once the idea printer is out, to make room for its ticket).
    val titleBeside: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                modifier = Modifier.semantics { heading() }
            )
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
    }

    val reasonChips: @Composable () -> Unit = {
        if (!locked) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Why are you opening it?", fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pauseReasons.forEach { reason ->
                        NeoChip(
                            text = reason,
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                    }
                }
            }
        }
    }

    // Buttons: always visible, never scrolled away.
    val buttons: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeoButtonPrimary(
                if (locked) "Take me home" else "Nah, I'm good",
                onClick = {
                    SoundFx.play(context, SoundFx.Sfx.HAPPY)
                    onDecline(selectedReason, null, null)
                },
                backgroundColor = Lime
            )
            if (!locked && onAllowFiveMinutes != null) {
                NeoButtonOutline(
                    if (breathingDone) "Open for 5 minutes" else "Breathe first...",
                    onClick = { if (breathingDone) onAllowFiveMinutes(selectedReason) },
                    modifier = Modifier.alpha(if (breathingDone) 1f else 0.5f)
                )
            }
        }
    }

    // The idea printer: pops in once the breath is done (data/IdeaSpin.kt, IdeaMachine.kt).
    // Tearing off its ticket leaves the app (opening the idea's app, if any), and the idea is
    // counted for the weekly report.
    val showMachine = breathingDone && insteadIdeas.isNotEmpty()
    val ideaMachine: @Composable (Modifier) -> Unit = { modifier ->
        IdeaMachine(insteadIdeas, modifier, apps = ideaApps) { idea -> onDecline(selectedReason, idea, ideaApps[idea]) }
    }

    // Full orange page: always drawn with the light design (ink text, borders, shadows), even in dark mode.
    CompositionLocalProvider(LocalNeoColors provides LightNeoColors, LocalContentColor provides Ink) {
        if (landscape) {
            // Sideways: who's talking and the breath on the left, the question and buttons on the right.
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Orange)
                    .systemBarsPadding()
                    .padding(horizontal = 28.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.8f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
                ) {
                    pill(Modifier)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        mascotWithName(104.dp)
                        breathingCircle(Modifier)
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1.2f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        titleAndSubtitle()
                        if (showMachine) {
                            IdeaMachine(insteadIdeas, Modifier.align(Alignment.CenterHorizontally), apps = ideaApps, wide = true) { idea ->
                                onDecline(selectedReason, idea, ideaApps[idea])
                            }
                        }
                        reasonChips()
                    }
                    buttons()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Orange)
                    .systemBarsPadding()
                    .padding(horizontal = 22.dp)
                    .padding(top = if (compact) 16.dp else 24.dp, bottom = 20.dp)
            ) {
                // Everything above the buttons scrolls, so the buttons stay visible even with huge text.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(if (compact || showMachine) 12.dp else 18.dp)
                ) {
                    pill(Modifier.align(Alignment.CenterHorizontally))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (compact) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                mascotWithName(104.dp)
                                breathingCircle(Modifier)
                            }
                            titleAndSubtitle()
                        } else {
                            // Taller phones: the mascot and the title move side by side when the
                            // printer comes out, to make room for its ticket.
                            AnimatedContent(
                                targetState = showMachine,
                                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
                                label = "header"
                            ) { beside ->
                                if (beside) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        mascotWithName(84.dp)
                                        titleBeside(Modifier.weight(1f))
                                    }
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        mascotWithName(140.dp)
                                        titleAndSubtitle()
                                    }
                                }
                            }
                        }
                    }
                    when {
                        showMachine -> ideaMachine(Modifier.align(Alignment.CenterHorizontally))
                        !compact -> breathingCircle(Modifier.align(Alignment.CenterHorizontally))
                    }
                    reasonChips()
                }
                buttons()
            }
        }
    }
}
