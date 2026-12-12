package eu.karcags.mythscape.ui.components.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

object EditorIntelliSense {

    val defaultSnippets = listOf(
        SuggestionItem("/roll", "roll(\"1d20\")", "Inline dice roll macro", "DSL"),
        SuggestionItem("/npc", "npc(\"Name\") {\n  \n}", "Insert NPC block template", "DSL"),
        SuggestionItem("/loc", "location(\"Name\") {\n  \n}", "Insert Location block template", "DSL"),
        SuggestionItem("#", "# Heading 1", "Primary section header", "MD"),
        SuggestionItem("##", "## Heading 2", "Sub-section header", "MD"),
        SuggestionItem("**", "**bold text**", "Bold emphasis", "MD"),
        SuggestionItem(">", "> Read-aloud boxed text", "DM read-aloud block", "MD")
    )

    fun extractCurrentToken(value: TextFieldValue): String {
        val cursor = value.selection.start
        if (cursor <= 0 || cursor > value.text.length) return ""

        val textBeforeCursor = value.text.substring(0, cursor)
        val lastSeparator = textBeforeCursor.indexOfLast { it == ' ' || it == '\n' || it == '(' || it == '{' }
        return textBeforeCursor.substring(lastSeparator + 1)
    }

    fun getSuggestions(
        value: TextFieldValue,
        customEntities: List<SuggestionItem> = emptyList(),
    ): List<SuggestionItem> {
        val token = extractCurrentToken(value)
        if (token.isEmpty()) return emptyList()

        val allItems = customEntities + defaultSnippets
        return allItems.filter {
            it.trigger.startsWith(token, ignoreCase = true) && it.trigger != token
        }.take(8)
    }

    fun applySuggestion(value: TextFieldValue, suggestion: SuggestionItem): TextFieldValue {
        val cursor = value.selection.start
        val token = extractCurrentToken(value)
        val startIndex = (cursor - token.length).coerceAtLeast(0)

        val newText = value.text.replaceRange(startIndex, cursor, suggestion.insertText)
        val newCursorPos = startIndex + suggestion.insertText.length
        return TextFieldValue(
            text = newText,
            selection = TextRange(newCursorPos)
        )
    }
}