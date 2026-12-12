package eu.karcags.mythscape.ui.components.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp

@Composable
fun EditorHoverTooltip(
    text: String?,
    pointerOffset: Offset?,
    modifier: Modifier = Modifier,
) {
    if (text == null || pointerOffset == null) return

    val density = LocalDensity.current
    val yOffsetPx = with(density) { (pointerOffset.y + 18.dp.toPx()).toInt() }
    val xOffsetPx = with(density) { pointerOffset.x.toInt().coerceAtLeast(0) }

    Box(
        modifier = modifier
            .offset { IntOffset(xOffsetPx, yOffsetPx) }
            .widthIn(max = 360.dp)
            .background(MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.small)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 15.sp,
        )
    }
}