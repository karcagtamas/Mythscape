package eu.karcags.mythscape.ui.components.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import eu.karcags.mythscape.lsp.LspDiagnostic

class EditorSyntaxTransformation(
    private val keywordColor: Color,
    private val linkColor: Color,
    private val stringColor: Color,
    private val commentColor: Color,
    private val errorColor: Color,
    private val diagnostics: List<LspDiagnostic>
) : VisualTransformation {
    private val keywordRegex =
        Regex("\\b(val|var|fun|if|else|when|for|while|return|true|false|null|npc|roll|location|item|session)\\b")
    private val stringRegex = Regex("\"[^\"]*\"")
    private val commentRegex = Regex("(?m)//.*$")
    private val headingRegex = Regex("(?m)^#{1,6}.*$")
    private val wikiLinkRegex = Regex("\\[\\[[^\\]]+\\]\\]")

    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = buildAnnotatedString {
            append(text.text)

            keywordRegex.findAll(text.text).forEach { match ->
                addStyle(
                    SpanStyle(color = keywordColor, fontWeight = FontWeight.Bold),
                    match.range.first,
                    match.range.last + 1
                )
            }
            headingRegex.findAll(text.text).forEach { match ->
                addStyle(
                    SpanStyle(color = keywordColor, fontWeight = FontWeight.Bold),
                    match.range.first,
                    match.range.last + 1
                )
            }
            wikiLinkRegex.findAll(text.text).forEach { match ->
                addStyle(
                    SpanStyle(color = linkColor, fontWeight = FontWeight.SemiBold),
                    match.range.first,
                    match.range.last + 1
                )
            }
            stringRegex.findAll(text.text).forEach { match ->
                addStyle(SpanStyle(color = stringColor), match.range.first, match.range.last + 1)
            }
            commentRegex.findAll(text.text).forEach { match ->
                addStyle(
                    SpanStyle(color = commentColor, fontStyle = FontStyle.Italic),
                    match.range.first,
                    match.range.last + 1
                )
            }

            diagnostics.forEach { diag ->
                val range = EditorPositionUtils.rangeToIntRange(text.text, diag.range)
                if (!range.isEmpty()) {
                    addStyle(
                        SpanStyle(
                            color = errorColor,
                            textDecoration = TextDecoration.Underline,
                            background = errorColor.copy(alpha = 0.12f)
                        ),
                        range.first,
                        range.last + 1
                    )
                }
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}