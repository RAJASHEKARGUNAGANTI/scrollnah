package com.unscroll.app.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telecom.TelecomManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unscroll.app.appContainer
import com.unscroll.app.data.AskSettings
import com.unscroll.app.data.IdeaApps
import com.unscroll.app.data.InstalledApp
import com.unscroll.app.data.db.TrackedApp
import com.unscroll.app.data.launchableApps
import com.unscroll.app.ui.components.AppSearchField
import com.unscroll.app.ui.components.AppTile
import com.unscroll.app.ui.components.CheckIcon
import com.unscroll.app.ui.components.HomeNavIcon
import com.unscroll.app.ui.components.NeoCard
import com.unscroll.app.ui.theme.BorderWidth
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.Neo
import com.unscroll.app.ui.theme.TileShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * The app an idea opens from the Pause screen's idea machine ("I'll do it"): the Android side of
 * data/IdeaApps.kt. "Call someone you like" opens the Phone app, the user can pick any other app
 * (Duolingo for "Practice Spanish"), and an idea with no app goes to the home screen.
 */

/** An app an idea opens: [target] as saved (a package, or IdeaApps.PHONE / MESSAGES). */
data class IdeaApp(val target: String, val packageName: String, val label: String)

/** Finds the app behind [target] on this phone (null = not installed, or nothing to open). */
internal fun resolveIdeaApp(context: Context, target: String): IdeaApp? {
    val pm = context.packageManager
    val pkg = runCatching {
        when (target) {
            IdeaApps.PHONE -> context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
            IdeaApps.MESSAGES -> Telephony.Sms.getDefaultSmsPackage(context)
            else -> target
        }
    }.getOrNull() ?: return null
    if (pkg.isEmpty() || pm.getLaunchIntentForPackage(pkg) == null) return null
    val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrNull() ?: return null
    return IdeaApp(target, pkg, label)
}

/** Opens [app]; false if it couldn't (then the caller goes to the home screen). */
internal fun openIdeaApp(context: Context, app: IdeaApp): Boolean = try {
    val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
    if (intent == null) false else {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }
} catch (e: Exception) {
    false
}

/**
 * The app each of [ideas] opens, leaving out ideas with none and apps the user limits or asks
 * about (opening one would only bring the Pause screen back). Empty until the limits have loaded.
 */
@Composable
internal fun rememberIdeaApps(ideas: List<String>, paused: String? = null): Map<String, IdeaApp> {
    val context = LocalContext.current
    val container = appContainer()
    val saved by container.settings.insteadApps.collectAsStateWithLifecycle(emptyMap())
    val tracked by container.database.trackedAppDao().observeAll().collectAsStateWithLifecycle<List<TrackedApp>?>(null)
    val ask by container.settings.askHowLong.collectAsStateWithLifecycle(AskSettings())
    val apps by produceState(emptyMap<String, IdeaApp>(), ideas, saved, tracked, ask) {
        val limits = tracked ?: return@produceState
        val limited = limits.filter { it.enabled }.map { it.packageName }.toSet() + ask.activeApps
        value = withContext(Dispatchers.IO) {
            ideas.mapNotNull { idea ->
                IdeaApps.choice(idea, saved)
                    ?.let { resolveIdeaApp(context, it) }
                    ?.takeIf { IdeaApps.allowed(it.packageName, limited, paused) }
                    ?.let { idea to it }
            }.toMap()
        }
    }
    return apps
}

/** Settings > Do this instead > an idea: what "I'll do it" opens for it. */
@Composable
internal fun IdeaAppScreen(idea: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val container = appContainer()
    val saved by container.settings.insteadApps.collectAsStateWithLifecycle(emptyMap())
    val tracked by container.database.trackedAppDao().observeAll().collectAsStateWithLifecycle(emptyList())
    val ask by container.settings.askHowLong.collectAsStateWithLifecycle(AskSettings())
    var installed by remember { mutableStateOf<List<InstalledApp>?>(null) }
    var phone by remember { mutableStateOf<IdeaApp?>(null) }
    var messages by remember { mutableStateOf<IdeaApp?>(null) }
    var query by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            phone = resolveIdeaApp(context, IdeaApps.PHONE)
            messages = resolveIdeaApp(context, IdeaApps.MESSAGES)
            installed = launchableApps(context)
        }
    }

    // Apps the user limits or asks about aren't offered: they'd only bring the Pause screen back.
    val hidden = tracked.map { it.packageName }.toSet() + ask.apps
    val choice = IdeaApps.choice(idea, saved)
    fun pick(app: String) {
        container.appScope.launch { container.settings.setInsteadApp(idea, app) }
        onBack()
    }
    val top = listOfNotNull(phone, messages).filter { it.packageName !in hidden }
    val choices = installed.orEmpty()
        .filter { it.packageName !in hidden }
        .filter { if (query.isBlank()) it.packageName !in top.map(IdeaApp::packageName) else it.label.contains(query.trim(), ignoreCase = true) }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScreenTitle("What it opens", onBack)
            Text("When you pick “$idea” on the Pause screen, “I'll do it” opens:", style = MaterialTheme.typography.bodyLarge)
            AppSearchField(query = query, onQueryChange = { query = it })
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (query.isBlank()) {
                item(key = "@home") {
                    OpenChoiceRow("Nothing, just the home screen", null, selected = choice == null, icon = { HomeTile() }) { pick(IdeaApps.NONE) }
                }
                top.forEach { app ->
                    item(key = app.target) {
                        val what = if (app.target == IdeaApps.PHONE) "Your phone app" else "Your messages app"
                        OpenChoiceRow(app.label, what, selected = choice == app.target, icon = { AppTile(app.packageName, app.label) }) { pick(app.target) }
                    }
                }
                item(key = "@apps") {
                    Text("Your apps", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                }
            }
            when {
                installed == null -> item(key = "@finding") { Text("Finding your apps...", style = MaterialTheme.typography.bodyLarge) }
                choices.isEmpty() -> item(key = "@none") { Text("No apps match that.", style = MaterialTheme.typography.bodyLarge) }
            }
            items(choices, key = { it.packageName }) { app ->
                OpenChoiceRow(app.label, null, selected = choice == app.packageName, icon = { AppTile(app.packageName, app.label) }) { pick(app.packageName) }
            }
        }
    }
}

@Composable
private fun OpenChoiceRow(title: String, subtitle: String?, selected: Boolean, icon: @Composable () -> Unit, onClick: () -> Unit) {
    // Text on lime is always ink (design rule), in light and dark mode.
    val textColor = if (selected) Ink else Color.Unspecified
    NeoCard(
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        backgroundColor = if (selected) Lime else Neo.colors.surface,
        shadow = false,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            icon()
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(title, fontWeight = FontWeight.Bold, color = textColor)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = textColor)
            }
            if (selected) CheckIcon(size = 20.dp, tint = Ink)
        }
    }
}

/** A tile like an app icon, with a little house: "the home screen". */
@Composable
private fun HomeTile() {
    Box(
        Modifier
            .size(40.dp)
            .background(Neo.colors.background, TileShape)
            .border(BorderWidth, Neo.colors.outline, TileShape),
        contentAlignment = Alignment.Center
    ) { HomeNavIcon() }
}
