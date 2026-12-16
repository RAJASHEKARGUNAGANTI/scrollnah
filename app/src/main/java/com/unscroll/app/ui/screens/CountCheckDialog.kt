package com.unscroll.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unscroll.app.appContainer
import com.unscroll.app.data.CountCheck
import com.unscroll.app.ui.theme.Neo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The hidden "Count check" (Settings > About, tap the version 5 times; 2.6.5). For each limited
 * app: today's minutes, and ScrollNah's own count next to Android's for Android's newest block.
 * ScrollNah has no internet permission, so a screenshot of this is how we see another phone's
 * numbers when someone reports wrong minutes.
 */
@Composable
fun CountCheckDialog(onDismiss: () -> Unit) {
    val container = appContainer()
    var rows by remember { mutableStateOf<List<Pair<String, CountCheck>>?>(null) }
    LaunchedEffect(Unit) {
        rows = withContext(Dispatchers.IO) {
            val apps = container.database.trackedAppDao().getAll().filter { it.enabled }
            val names = apps.associate { it.packageName to it.appName }
            container.usage.countCheck(names.keys).map { (names[it.packageName] ?: it.packageName) to it }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neo.colors.surface,
        title = { Text("Count check", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "ScrollNah's minutes next to Android's own (what Digital Wellbeing uses). " +
                        "Android's count starts at the time shown, not at midnight, and adds an app " +
                        "that's open right now only when you leave it. A screenshot helps with a bug report.",
                    style = MaterialTheme.typography.bodySmall
                )
                val list = rows
                when {
                    list == null -> Text("Reading...", style = MaterialTheme.typography.bodyMedium)
                    list.isEmpty() -> Text("No limited apps yet.", style = MaterialTheme.typography.bodyMedium)
                    else -> list.forEach { (name, c) -> CountCheckRow(name, c) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", fontWeight = FontWeight.Bold, color = Neo.colors.content) }
        }
    )
}

@Composable
private fun CountCheckRow(name: String, c: CountCheck) {
    Column {
        Text(name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        val today = "Today: ${minutes(c.todayCheckedMs)}" +
            if (minutes(c.todayRawMs) != minutes(c.todayCheckedMs)) " (counted ${minutes(c.todayRawMs)}, matched to Android)" else ""
        Text(today, style = MaterialTheme.typography.bodySmall)
        val since = c.blockBegin?.let { clock(it) }
        Text(
            if (since == null || c.androidInBlockMs == null) "Android: no total for this app yet"
            else "Since $since: ScrollNah ${minutes(c.oursInBlockMs)}, Android ${minutes(c.androidInBlockMs)}",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** "12 min" / "1 h 5 min". */
private fun minutes(ms: Long): String {
    val m = ms / 60_000L
    return if (m < 60) "$m min" else "${m / 60} h ${m % 60} min"
}

/** A time like "12:13 PM", with "yesterday" when it was before today. */
private fun clock(time: Long): String {
    val zone = ZoneId.systemDefault()
    val at = Instant.ofEpochMilli(time).atZone(zone)
    val text = at.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
    return if (at.toLocalDate().isBefore(java.time.LocalDate.now(zone))) "yesterday $text" else text
}
