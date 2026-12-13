package com.unscroll.app.ui.screens

import androidx.compose.ui.semantics.semantics
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import com.unscroll.app.data.db.GardenPot
import com.unscroll.app.ui.mascot.LocalMascot
import com.unscroll.app.ui.mascot.MascotPose
import com.unscroll.app.ui.mascot.drawMascot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unscroll.app.appContainer
import com.unscroll.app.data.Growth
import com.unscroll.app.data.MascotTheme
import com.unscroll.app.data.MoodLevel
import com.unscroll.app.ui.components.NeoCard
import com.unscroll.app.ui.mascot.Mascot
import com.unscroll.app.ui.mascot.MascotLook
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Bloomy's garden: every pot the user filled with 4 flowers. Pots here stay forever.
 * A pot that's new since the garden was last opened slides in once; tapping a pot makes its flowers sway.
 */
@Composable
fun GardenScreen(onBack: () -> Unit = {}) {
    val container = appContainer()
    val loaded by container.database.gardenDao().observeAll().collectAsStateWithLifecycle<List<GardenPot>?>(initialValue = null)
    val seen by container.settings.gardenSeen.collectAsStateWithLifecycle<Int?>(initialValue = null)
    // How many pots had been seen when the screen opened: newer ones arrive with a little slide.
    var seenAtOpen by remember { mutableStateOf<Int?>(null) }
    // The pots show once we know which are new (a moment), so a new one starts off-shelf, not in place.
    val pots = if (seenAtOpen == null) null else loaded
    LaunchedEffect(loaded, seen) {
        val list = loaded ?: return@LaunchedEffect
        val before = seen ?: return@LaunchedEffect
        if (seenAtOpen == null) {
            seenAtOpen = if (before < 0) list.size - 1 else before // first time since 2.3.4: just the newest
            container.settings.setGardenSeen(list.size)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { ScreenTitle("Your garden", onBack) }
        item {
            Text(
                "Every pot here grew ${Growth.MAX_FLOWERS} flowers on good days. They stay here forever, whatever happens.",
                style = MaterialTheme.typography.bodyLarge
            )
        }
        if (pots == null) {
            // Still loading: just the title for a moment.
        } else if (pots.isEmpty()) {
            item {
                NeoCard(contentPadding = PaddingValues(18.dp)) {
                    Mascot(
                        mood = MoodLevel.HAPPY,
                        look = MascotLook(MascotTheme.BLOOMY, 0),
                        animated = false,
                        size = 96.dp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Text("No full pots yet", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${Growth.DAYS_PER_FLOWER} good days under your limits grow a flower (a day over only shrinks the bud). " +
                            "${Growth.MAX_FLOWERS} flowers fill a pot, and it moves here.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            // Two pots per row, newest first.
            val rows = pots.chunked(2)
            items(rows) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { pot ->
                        val number = pots.size - pots.indexOf(pot)
                        val arriving = seenAtOpen?.let { number > it } == true
                        NeoCard(
                            modifier = Modifier
                                .weight(1f)
                                .arrive(arriving, delayMs = 500L + 150L * (pots.size - number)) // after the screen settles
                                .semantics(mergeDescendants = true) {}, // "Pot 2, finished 3 Oct 2026"
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                SwayingPot()
                                Text("Pot $number", fontWeight = FontWeight.Bold)
                                Text(
                                    "Finished ${formatDate(pot.completedOn)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f)) // keep a lone pot half-width
                }
            }
        }
    }
}

private fun formatDate(date: String): String =
    LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM yyyy"))

/** True unless "Remove animations" is on in the phone's settings. */
@Composable
private fun motionOn(): Boolean {
    val context = LocalContext.current
    return remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
}

/** A new pot arriving on the shelf: it slides up, fades in and settles with a small bounce (once). */
@Composable
private fun Modifier.arrive(arriving: Boolean, delayMs: Long): Modifier {
    val motion = motionOn()
    val progress = remember { Animatable(if (arriving && motion) 0f else 1f) }
    LaunchedEffect(arriving) {
        if (arriving && motion && progress.value < 1f) {
            delay(delayMs)
            progress.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 180f))
        }
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 90.dp.toPx()
    }
}

/** A full pot that sways its flowers when tapped (a still picture otherwise, cheap in a list). */
@Composable
private fun SwayingPot() {
    val motion = motionOn()
    val wiggle = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val reward = LocalMascot.current.reward // the pot colour Bloomy wears
    Canvas(
        Modifier
            .size(110.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = motion,
                onClickLabel = "sway the flowers"
            ) {
                scope.launch {
                    wiggle.snapTo(0f)
                    wiggle.animateTo(1f, tween(1400, easing = LinearEasing))
                }
            }
    ) {
        val t = wiggle.value
        // A few sways that fade out.
        val sway = if (t < 1f) sin(t * PI.toFloat() * 6f) * 1.8f * (1f - t) else 0f
        drawMascot(MascotTheme.BLOOMY, MoodLevel.THRIVING, Growth.MAX_FLOWERS, pose = MascotPose(sway = sway), reward = reward)
    }
}
