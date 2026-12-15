package eu.karcags.mythscape.ui.components.main.note

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NotePreviewPane(
    rawText: String,
    onWikiLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val lines = remember(rawText) { rawText.lines() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (rawText.isBlank()) {
            Text(
                text = "Nothing to preview yet.",
                color = Color.DarkGray,
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
            )
            return@Column
        }

        lines.forEach { line ->
            val trimmed = line.trim()

            when {
                trimmed.startsWith("### ") -> {
                    Text(
                        text = trimmed.removePrefix("### "),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                trimmed.startsWith("## ") -> {
                    Text(
                        text = trimmed.removePrefix("## "),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                trimmed.startsWith("# ") -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = trimmed.removePrefix("# "),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        )
                    }
                }

                trimmed.startsWith("> ") -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.small)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                MaterialTheme.shapes.small
                            )
                            .padding(10.dp),
                    ) {
                        Text(
                            text = formatInlineStyles(
                                text = trimmed.removePrefix("> "),
                                boldColor = MaterialTheme.colorScheme.primary,
                                linkColor = MaterialTheme.colorScheme.secondary,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 17.sp,
                        )
                    }
                }

                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(
                        modifier = Modifier.padding(start = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            "•",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatInlineStyles(
                                text = trimmed.drop(2),
                                boldColor = MaterialTheme.colorScheme.primary,
                                linkColor = MaterialTheme.colorScheme.secondary,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }

                trimmed.startsWith("roll(") || trimmed.startsWith("npc(") || trimmed.startsWith("location(") -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                shape = MaterialTheme.shapes.small
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                                MaterialTheme.shapes.small
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = trimmed,
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                trimmed.startsWith("//") -> Unit
                trimmed.isNotEmpty() -> {
                    val wikiMatch = Regex("\\[\\[([^\\]]+)\\]\\]").find(trimmed)
                    Text(
                        text = formatInlineStyles(
                            text = trimmed,
                            boldColor = MaterialTheme.colorScheme.primary,
                            linkColor = MaterialTheme.colorScheme.secondary,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        modifier = if (wikiMatch != null) {
                            Modifier.clickable { onWikiLinkClick(wikiMatch.groupValues[1]) }
                        } else {
                            Modifier
                        },
                    )
                }
            }
        }
    }
}

private fun formatInlineStyles(
    text: String,
    boldColor: Color,
    linkColor: Color,
): AnnotatedString {
    val boldRegex = Regex("\\*\\*([^*]+)\\*\\*")
    val linkRegex = Regex("\\[\\[([^\\]]+)\\]\\]")

    return buildAnnotatedString {
        append(text)

        boldRegex.findAll(text).forEach { match ->
            addStyle(
                SpanStyle(color = boldColor, fontWeight = FontWeight.Bold),
                match.range.first,
                match.range.last + 1,
            )
        }

        linkRegex.findAll(text).forEach { match ->
            addStyle(
                SpanStyle(color = linkColor, fontWeight = FontWeight.Bold),
                match.range.first,
                match.range.last + 1,
            )
        }
    }
}