package eu.karcags.mythscape.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun VerticalLine(
    alpha: Float = 1f,
    height: Dp? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(1.dp)
            .let {
                if (height != null) {
                    it.height(height)
                } else {
                    it
                }
            }
            .background(MaterialTheme.colorScheme.outline.copy(alpha = alpha)),
    )
}