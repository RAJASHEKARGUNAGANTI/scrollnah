package com.unscroll.app.ui.screens

import androidx.compose.foundation.background
import com.unscroll.app.data.IdeaKind
import com.unscroll.app.ui.components.IdeaIcon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.unscroll.app.ui.components.AppTile
import com.unscroll.app.ui.components.CloseIcon
import com.unscroll.app.ui.theme.Neo

/*
 * "Do this instead": a short list of things the user would rather do.
 * The Pause screen's idea machine spins them (IdeaMachine.kt); Settings is where the list is edited.
 */

private const val MAX_IDEAS = 8
private const val MAX_IDEA_LENGTH = 60

/**
 * The Settings list: each idea with what it opens (tap to change, [onPickApp]) and a remove
 * button, and a box to add one. [apps] = the app each idea opens (InsteadApps.kt).
 */
@Composable
internal fun InsteadIdeasEditor(
    mascotName: String,
    ideas: List<String>,
    apps: Map<String, IdeaApp>,
    onChange: (List<String>) -> Unit,
    onPickApp: (String) -> Unit
) {
    Text(
        "$mascotName's idea printer picks from these on the Pause screen, and before an app opens. Tap one to pick an app it opens, " +
            "like Duolingo for \u201CPractice Spanish\u201D. No app = the home screen.",
        style = MaterialTheme.typography.bodyMedium
    )
    ideas.forEachIndexed { i, idea ->
        val app = apps[idea]
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClickLabel = "choose what it opens") { onPickApp(idea) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                IdeaIcon(IdeaKind.of(idea), size = 22.dp, modifier = Modifier.padding(end = 12.dp))
                Column(Modifier.weight(1f)) {
                    Text(idea, fontWeight = FontWeight.Bold)
                    Text(
                        if (app != null) "Opens ${app.label}" else "Tap to pick an app it opens",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (app != null) AppTile(app.packageName, app.label, size = 28.dp, modifier = Modifier.padding(start = 8.dp))
            }
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { onChange(ideas.filterIndexed { j, _ -> j != i }) }
                    .semantics { contentDescription = "Remove $idea" },
                contentAlignment = Alignment.Center
            ) { CloseIcon() }
        }
    }
    if (ideas.isEmpty()) {
        Text("No ideas, so the Pause screen won't show this card.", style = MaterialTheme.typography.bodyMedium)
    }
    if (ideas.size < MAX_IDEAS) {
        var draft by rememberSaveable { mutableStateOf("") }
        fun add() {
            val idea = draft.trim()
            if (idea.isNotEmpty() && idea !in ideas) onChange(ideas + idea)
            draft = ""
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.replace('\n', ' ').take(MAX_IDEA_LENGTH) },
                placeholder = { Text("e.g. Read 2 pages") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Neo.colors.background,
                    unfocusedContainerColor = Neo.colors.background,
                    focusedBorderColor = Neo.colors.outline,
                    unfocusedBorderColor = Neo.colors.outline
                )
            )
            ChoicePill("Add", selected = false, isChoice = false) { add() }
        }
    }
}
