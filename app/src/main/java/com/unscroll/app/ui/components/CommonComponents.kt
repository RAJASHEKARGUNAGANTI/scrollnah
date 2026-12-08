package com.unscroll.app.ui.components

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unscroll.app.ui.theme.BodyFontFamily
import com.unscroll.app.ui.theme.BorderWidth
import com.unscroll.app.ui.theme.CardShape
import com.unscroll.app.ui.theme.ButtonShape
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.Neo
import com.unscroll.app.ui.theme.contentColorOn
import com.unscroll.app.ui.theme.PillShape
import com.unscroll.app.ui.theme.ShadowOffset
import com.unscroll.app.ui.theme.TileShape

/**
 * A card-shaped region with a solid copy offset behind it for a hard shadow.
 * Text/icons inside automatically get the right colour for [backgroundColor].
 */
@Composable
fun NeoShadowSurface(
    modifier: Modifier = Modifier,
    shape: Shape = CardShape,
    backgroundColor: Color = Neo.colors.surface,
    shadowOffset: Dp = ShadowOffset,
    content: @Composable BoxScope.() -> Unit
) {
    // propagateMinConstraints: when the caller asks for a size (fillMaxWidth, weight...),
    // the card itself fills it too, not just its shadow.
    Box(modifier, propagateMinConstraints = true) {
        // The shadow box has no intrinsic size of its own — it just copies
        // whatever size the foreground box below ends up with.
        Box(
            Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(Neo.colors.shadow, shape)
        )
        CompositionLocalProvider(LocalContentColor provides contentColorOn(backgroundColor)) {
            Box(
                Modifier
                    .background(backgroundColor, shape)
                    .border(BorderWidth, Neo.colors.outline, shape),
                content = content
            )
        }
    }
}

/** The standard card (plain surface or a brand colour) used for list rows and stat tiles. */
@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    shape: Shape = CardShape,
    backgroundColor: Color = Neo.colors.surface,
    shadow: Boolean = true,
    shadowOffset: Dp = ShadowOffset,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    if (shadow) {
        NeoShadowSurface(modifier, shape, backgroundColor, shadowOffset) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    } else {
        CompositionLocalProvider(LocalContentColor provides contentColorOn(backgroundColor)) {
            Column(
                modifier = modifier
                    .background(backgroundColor, shape)
                    .border(BorderWidth, Neo.colors.outline, shape)
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * A section heading with a small picture before it (e.g. a bell for "Reminders"), so people
 * find a section by its look while scrolling. The picture is decoration: TalkBack reads the words.
 */
@Composable
fun PicTitle(title: String, pic: Pic, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        PicIcon(pic, Modifier.padding(end = 10.dp), size = 24.dp)
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
    }
}

/**
 * Small label pill. It takes the surrounding text colour as its fill, so it's an
 * ink pill on light/bright cards and a light pill on dark backgrounds (dark mode).
 */
@Composable
fun NeoPill(
    text: String,
    modifier: Modifier = Modifier,
    onLineCount: ((Int) -> Unit)? = null // lets a screen notice the pill wrapped (narrow phone, big text)
) {
    val fill = LocalContentColor.current
    val textColor = if (fill.luminance() > 0.5f) Ink else com.unscroll.app.ui.theme.White
    Text(
        text = text.uppercase(),
        color = textColor,
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = MaterialTheme.typography.labelSmall.fontSize,
        letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing,
        onTextLayout = { onLineCount?.invoke(it.lineCount) },
        modifier = modifier
            // TalkBack reads the normal-case text, with a pause instead of "middle dot".
            .semantics { contentDescription = text.replace(" · ", ", ") }
            .clip(PillShape)
            .background(fill)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
fun LetterTile(
    letter: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    shape: Shape = TileShape
) {
    Box(
        modifier = modifier
            .size(size)
            .background(color, shape)
            .border(BorderWidth, Neo.colors.outline, shape)
            .clearAndSetSemantics {}, // decoration: the app name is always next to it
        contentAlignment = Alignment.Center
    ) {
        // The letter grows with the tile (40dp tile = 16sp letter).
        Text(
            letter,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = (size.value * 0.4f).sp,
            color = contentColorOn(color)
        )
    }
}

/** [spoken] is what TalkBack says for the bar, e.g. "20 of 30 minutes used". */
@Composable
fun NeoProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier, spoken: String? = null) {
    Box(
        modifier = modifier
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
                if (spoken != null) stateDescription = spoken
            }
            .fillMaxWidth()
            .height(10.dp)
            .clip(PillShape)
            .border(BorderWidth, Neo.colors.outline, PillShape)
            .background(Neo.colors.background)
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(10.dp)
                .background(color)
        )
    }
}

@Composable
fun NeoButtonPrimary(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Lime,
    enabled: Boolean = true // disabled = faded and not tappable
) {
    NeoShadowSurface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.4f),
        shape = ButtonShape,
        backgroundColor = backgroundColor
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(ButtonShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text,
                fontFamily = com.unscroll.app.ui.theme.DisplayFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                color = contentColorOn(backgroundColor)
            )
        }
    }
}

@Composable
fun NeoButtonOutline(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(ButtonShape)
            .border(BorderWidth, LocalContentColor.current, ButtonShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Uses the surrounding content colour: ink on the orange Pause screen, light on dark cards.
        Text(text, fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = LocalContentColor.current)
    }
}

@Composable
fun NeoChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Chips sit on the orange Pause screen: outlined in the surrounding colour, filled white when picked.
    val lineColor = LocalContentColor.current
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(PillShape)
            .background(if (selected) com.unscroll.app.ui.theme.White else Color.Transparent, PillShape)
            .border(BorderWidth, lineColor, PillShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (selected) Ink else lineColor)
    }
}
