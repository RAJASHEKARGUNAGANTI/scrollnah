package com.unscroll.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unscroll.app.data.AskHowLong
import com.unscroll.app.data.IdeaFirst
import com.unscroll.app.data.IdeaKind
import com.unscroll.app.data.IdeaSpin
import com.unscroll.app.data.MoodLevel
import com.unscroll.app.service.SoundFx
import com.unscroll.app.ui.components.AppTile
import com.unscroll.app.ui.components.IdeaIcon
import com.unscroll.app.ui.components.NeoButtonOutline
import com.unscroll.app.ui.components.NeoButtonPrimary
import com.unscroll.app.ui.components.NeoPill
import com.unscroll.app.ui.components.NeoShadowSurface
import com.unscroll.app.ui.mascot.LocalMascot
import com.unscroll.app.ui.mascot.Mascot
import com.unscroll.app.ui.theme.BorderWidth
import com.unscroll.app.ui.theme.DisplayFontFamily
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.LightNeoColors
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.LocalNeoColors
import com.unscroll.app.ui.theme.Orange
import com.unscroll.app.ui.theme.Sky
import com.unscroll.app.ui.theme.White
import kotlinx.coroutines.delay

/** The "Ask how long" part of the page, when both switches are on. */
data class AskTimes(val choices: List<Int>, val picksLeft: Int)

/**
 * "Show an idea first" (data/IdeaFirst.kt): a lime page before [appName] opens, with one of the
 * user's "Do this instead" ideas. Lime because it isn't a block (the orange Pause screen is).
 *
 * Without [times], "Open" becomes tappable after 3 seconds, and "Another idea" gives up to 3 more.
 * With [times] ("Ask how long" is on too) the 5 and 10 minute buttons take their place, so it
 * stays one page with four things to tap. With no ideas left in Settings it still asks.
 *
 * @param onIdea "I'll do it": the idea, and the app it opens (null = the home screen).
 */
@Composable
fun IdeaFirstScreen(
    appName: String,
    ideas: List<String>,
    ideaApps: Map<String, IdeaApp>,
    times: AskTimes?,
    onIdea: (idea: String, open: IdeaApp?) -> Unit,
    onHome: () -> Unit,
    onOpen: () -> Unit,
    onPick: (minutes: Int) -> Unit
) {
    val context = LocalContext.current
    val name = LocalMascot.current.theme.mascotName
    val config = LocalConfiguration.current
    val landscape = config.screenWidthDp > config.screenHeightDp
    val compact = landscape || config.screenHeightDp < 740

    // Kept across rotation: the idea showing, the ones already shown and the wait.
    var current by rememberSaveable { mutableStateOf(IdeaSpin.next(ideas, null, emptyList())) }
    var shown by rememberSaveable { mutableStateOf(listOfNotNull(current)) }
    var wait by rememberSaveable { mutableIntStateOf(IdeaFirst.WAIT_SECONDS) }
    LaunchedEffect(Unit) {
        while (wait > 0) {
            delay(1000)
            wait -= 1
        }
    }
    val idea = current
    val canSwap = times == null && ideas.distinct().size > 1 && shown.size <= IdeaSpin.PULLS

    val mascot: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Mascot(mood = MoodLevel.HAPPY, size = if (compact) 68.dp else if (config.screenHeightDp > 840 && times == null) 144.dp else 108.dp, contentDescription = "$name has an idea")
            Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.clearAndSetSemantics {})
        }
    }
    val title: @Composable () -> Unit = {
        Text(
            if (idea != null) "How about this instead?" else "Do you need $appName right now?",
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (compact) 25.sp else 29.sp),
            textAlign = if (compact) TextAlign.Start else TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { heading() }
        )
    }
    // Small and sideways phones: the mascot beside the title, so the idea fits too.
    val mascotAndTitle: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            mascot()
            Box(Modifier.weight(1f)) { title() }
        }
    }
    val ideaCard: @Composable () -> Unit = {
        if (idea != null) {
            AnimatedContent(
                targetState = idea,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
                label = "idea"
            ) { IdeaCard(it, ideaApps[it], compact) }
        }
    }
    val another: @Composable () -> Unit = {
        if (canSwap) {
            TextLink("Another idea") {
                IdeaSpin.next(ideas, current, shown)?.let {
                    current = it
                    shown = shown + it
                }
            }
        }
    }
    val doIt: @Composable () -> Unit = {
        if (idea != null) {
            NeoButtonPrimary(
                "I'll do it",
                onClick = {
                    SoundFx.play(context, SoundFx.Sfx.HAPPY)
                    onIdea(idea, ideaApps[idea])
                },
                backgroundColor = Orange
            )
        }
    }
    val stillNeed: @Composable () -> Unit = {
        if (times != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Still need $appName?",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily, fontSize = 18.sp),
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    times.choices.forEach { minutes ->
                        NeoButtonPrimary("$minutes min", onClick = { onPick(minutes) }, modifier = Modifier.weight(1f), backgroundColor = White)
                    }
                }
                // What a pick means: the same rules as "Ask how long" on its own.
                Text(
                    "Time ${AskHowLong.PICKS - times.picksLeft + 1} of ${AskHowLong.PICKS} in ${AskHowLong.WINDOW_TEXT}. No extra minutes.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
    val home: @Composable () -> Unit = { NeoButtonOutline("Not now, take me home", onClick = onHome) }
    val open: @Composable () -> Unit = {
        if (times == null) {
            // The short wait does part of the work. TalkBack hears once when it's ready, not every second.
            TextLink(
                if (wait > 0) "Open $appName in $wait..." else "Open $appName",
                enabled = wait == 0,
                modifier = Modifier.semantics { if (wait == 0) liveRegion = LiveRegionMode.Polite },
                onClick = onOpen
            )
        }
    }
    val pill: @Composable () -> Unit = { NeoPill("Before $appName") }

    CompositionLocalProvider(LocalNeoColors provides LightNeoColors, LocalContentColor provides Ink) {
        if (landscape) {
            Row(
                Modifier
                    .fillMaxSize()
                    .background(Lime)
                    .systemBarsPadding()
                    .padding(horizontal = 28.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // The idea on the left, every button on the right (they name the app, so no pill).
                Side { mascotAndTitle(); ideaCard() }
                Side { another(); doIt(); stillNeed(); home(); open() }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Lime)
                    .systemBarsPadding()
                    .padding(horizontal = 22.dp)
                    .padding(top = 20.dp, bottom = if (times == null) 10.dp else 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // The idea scrolls if it must; the ways out stay in view.
                Column(
                    Modifier
                        .weight(1f)
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp, Alignment.CenterVertically)
                ) {
                    if (!compact || times == null) pill() // "Still need Instagram?" names the app too
                    if (compact) {
                        mascotAndTitle()
                    } else {
                        mascot()
                        title()
                    }
                    ideaCard()
                    another()
                }
                Column(
                    Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
                ) {
                    doIt()
                    stillNeed()
                    home()
                    open()
                }
            }
        }
    }
}

/** One half of the sideways page; it scrolls if big text needs it. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.Side(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .weight(1f)
        .fillMaxHeight()
        .verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    content = content
)

/** The idea with its picture and what it opens. [compact] = the picture beside the words. */
@Composable
private fun IdeaCard(idea: String, app: IdeaApp?, compact: Boolean) {
    val picture: @Composable () -> Unit = {
        val tile = RoundedCornerShape(18.dp)
        Box(
            Modifier
                .size(if (compact) 52.dp else 60.dp)
                .background(Sky, tile)
                .border(BorderWidth, Ink, tile),
            contentAlignment = Alignment.Center
        ) { IdeaIcon(IdeaKind.of(idea), size = if (compact) 28.dp else 32.dp) }
    }
    val words: @Composable () -> Unit = {
        Text(
            idea,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (compact) 20.sp else 24.sp,
            lineHeight = if (compact) 23.sp else 27.sp,
            textAlign = if (compact) TextAlign.Start else TextAlign.Center
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (app != null) AppTile(app.packageName, app.label, size = 24.dp)
            Text(if (app != null) "Opens ${app.label}" else "Goes to your home screen", style = MaterialTheme.typography.bodyMedium)
        }
    }
    NeoShadowSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), backgroundColor = White) {
        val inside = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = if (compact) 14.dp else 18.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
        if (compact) {
            Row(inside, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                picture()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { words() }
            }
        } else {
            Column(inside, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                picture()
                words()
            }
        }
    }
}

@Composable
private fun TextLink(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            textDecoration = if (enabled) TextDecoration.Underline else null,
            modifier = Modifier.alpha(if (enabled) 1f else 0.65f)
        )
    }
}
