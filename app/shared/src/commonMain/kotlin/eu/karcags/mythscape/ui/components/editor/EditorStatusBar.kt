package eu.karcags.mythscape.ui.components.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.karcags.mythscape.ui.components.common.HorizontalLine

@Composable
fun EditorStatusBar(
    isLspConnected: Boolean,
    errorCount: Int,
    currentLine: Int,
    currentColumn: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        HorizontalLine(0.4f)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isLspConnected) "● LSP READY" else "○ LSP OFFLINE",
                    color = if (isLspConnected) MaterialTheme.colorScheme.primary else Color.Gray,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (errorCount > 0) {
                    Text(
                        text = "⊗ $errorCount Errors",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "MYTHSCAPE-KTS",
                    color = Color.Gray,
                    fontSize = 9.sp,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Ln $currentLine, Col $currentColumn",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 9.sp,
                )
                Text(
                    text = "UTF-8",
                    color = Color.Gray,
                    fontSize = 9.sp,
                )
            }
        }
    }
}