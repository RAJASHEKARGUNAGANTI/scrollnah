package com.unscroll.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unscroll.app.data.InboxNote
import com.unscroll.app.data.InboxRules
import com.unscroll.app.data.MoodLevel
import com.unscroll.app.data.NoteKind
import com.unscroll.app.data.NoteWords
import com.unscroll.app.data.SetupStep
import com.unscroll.app.service.Inbox
import com.unscroll.app.service.SetupChecks
import com.unscroll.app.ui.components.NeoCard
import com.unscroll.app.ui.components.duration
import com.unscroll.app.ui.mascot.LocalMascot
import com.unscroll.app.ui.mascot.Mascot
import com.unscroll.app.ui.theme.BorderWidth
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.Neo
import com.unscroll.app.ui.theme.Orange
import com.unscroll.app.ui.theme.PillShape
import com.unscroll.app.ui.theme.White
import com.unscroll.app.appContainer

/**
 * "Notifications": ScrollNah's own notes, opened from the bell on Home (see [Inbox]). Not Android
 * notifications: they only show here. Tapping a note marks it read; "Mark all as read" reads them all.
 */
@Composable
fun InboxScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val container = appContainer()
    val notes by remember { Inbox.notes(context) }.collectAsStateWithLifecycle()
    val unread = InboxRules.unread(notes)

    // "Fix it" on a "stopped" note: the switch that keeps ScrollNah running, if one is still off.
    // Re-checked whenever the page comes back (e.g. from Android's Settings).
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    val confirmed by container.settings.confirmedSteps.collectAsStateWithLifecycle(emptySet())
    val userName by container.settings.userName.collectAsStateWithLifecycle("")
    val mascotName = LocalMascot.current.theme.mascotName
    val keepStep = remember(refresh, confirmed) {
        val facts = SetupChecks.facts(context, confirmed)
        when {
            facts.battery == false -> SetupStep.BATTERY
            facts.autostart == false -> SetupStep.AUTOSTART
            else -> null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { ScreenTitle("Notifications", onBack) }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when {
                        notes.isEmpty() -> "Notes from ScrollNah show up here."
                        unread == 0 -> "All read."
                        unread == 1 -> "1 new"
                        else -> "$unread new"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                if (unread > 0) {
                    TextButton(onClick = { Inbox.markAllRead(context) }, modifier = Modifier.heightIn(min = 44.dp)) {
                        Text("Mark all as read", fontWeight = FontWeight.Bold, color = Neo.colors.content)
                    }
                }
            }
        }
        if (notes.isEmpty()) {
            item {
                NeoCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                    Mascot(mood = MoodLevel.HAPPY, size = 84.dp, animated = false, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Text("Nothing new", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp))
                    Text(
                        "ScrollNah puts notes here, for example if your phone stopped it for a while.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        items(notes, key = { it.id }) { note ->
            NoteCard(
                note = note,
                words = NoteWords.of(note, mascotName, userName, ::duration),
                fixStep = if (note.kind == NoteKind.STOPPED) keepStep else null,
                onRead = { Inbox.markRead(context, note.id) },
                onFix = { step ->
                    Inbox.markRead(context, note.id)
                    SetupChecks.openStep(context, step)
                }
            )
        }
    }
}

/** One note: a small picture, the title (with an orange dot while unread), when, the text, and maybe a button. */
@Composable
private fun NoteCard(note: InboxNote, words: Pair<String, String>, fixStep: SetupStep?, onRead: () -> Unit, onFix: (SetupStep) -> Unit) {
    val now = remember { System.currentTimeMillis() }
    val time = InboxRules.timeLabel(note.time, now)
    NeoCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !note.read, onClickLabel = "mark as read", onClick = onRead)
            .semantics(mergeDescendants = true) {},
        backgroundColor = if (note.read) Neo.colors.surface else Lime,
        contentPadding = PaddingValues(14.dp)
    ) {
        // Ink text on lime (design rule); read notes use the theme's colours.
        val ink = if (note.read) Neo.colors.content else Ink
        Row(verticalAlignment = Alignment.Top) {
            NotePicture(note.kind)
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!note.read) {
                        Box(
                            Modifier
                                .padding(end = 6.dp)
                                .size(10.dp)
                                .clip(PillShape)
                                .background(Orange, PillShape)
                                .border(1.5.dp, Ink, PillShape)
                                .clearAndSetSemantics { contentDescription = "New." }
                        )
                    }
                    Text(
                        words.first,
                        fontWeight = if (note.read) FontWeight.Medium else FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ink
                    )
                }
                Text(time, style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.7f))
                Text(words.second, style = MaterialTheme.typography.bodyMedium, color = ink, modifier = Modifier.padding(top = 4.dp))
                if (fixStep != null) {
                    Text(NoteWords.fixLine(note.kind), style = MaterialTheme.typography.bodyMedium, color = ink, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        if (fixStep != null) {
            Box(
                Modifier
                    .align(Alignment.End)
                    .padding(top = 8.dp)
                    .clip(PillShape)
                    .background(if (note.read) Lime else White, PillShape) // white on a lime (new) card
                    .border(BorderWidth, Ink, PillShape)
                    .clickable(role = Role.Button) { onFix(fixStep) }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Fix it", fontWeight = FontWeight.Bold, color = Ink)
            }
        }
    }
}

/** Each kind of note has its own small picture. */
@Composable
private fun NotePicture(kind: NoteKind) {
    when (kind) {
        NoteKind.STOPPED, NoteKind.AUTO_SAVE_FAILED -> Mascot(mood = MoodLevel.WORRIED, size = 40.dp, animated = false)
        NoteKind.RESTORED -> Mascot(mood = MoodLevel.THRIVING, size = 40.dp, animated = false)
    }
}
