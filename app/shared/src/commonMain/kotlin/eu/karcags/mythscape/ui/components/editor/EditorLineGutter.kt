package eu.karcags.mythscape.ui.components.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.karcags.mythscape.lsp.LspDiagnostic

@Composable
fun EditorLineGutter(
    totalLines: Int,
    currentLine: Int,
    diagnostics: List<LspDiagnostic>,
    modifier: Modifier = Modifier,
) {
    val errorColor = MaterialTheme.colorScheme.error

    Column(
        modifier = modifier
            .width(46.dp)
            .padding(end = 8.dp),
        horizontalAlignment = Alignment.End,
    ) {
        for (line in 1..totalLines) {
            val isActiveLine = line == currentLine
            val lineHasError = diagnostics.any { (line - 1) in it.range.start.line..it.range.end.line }
            Text(
                text = line.toString(),
                color = when {
                    lineHasError -> errorColor
                    isActiveLine -> MaterialTheme.colorScheme.onSurface
                    else -> Color.DarkGray
                },
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = if (isActiveLine || lineHasError) FontWeight.Bold else FontWeight.Normal,
                lineHeight = 18.sp,
                textAlign = TextAlign.End,
            )
        }
    }
}