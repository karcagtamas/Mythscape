package eu.karcags.mythscape.ui.components.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

fun handleAutoClosingPairs(previous: TextFieldValue, current: TextFieldValue): TextFieldValue {
    if (current.text.length != previous.text.length + 1 || !current.selection.collapsed) {
        return current
    }

    val cursor = current.selection.start
    if (cursor <= 0) return current

    val insertedChar = current.text[cursor - 1]
    val closingChar = when (insertedChar) {
        '[' -> ']'
        '(' -> ')'
        '{' -> '}'
        '"' -> '"'
        else -> return current
    }

    val pairedText = current.text.substring(0, cursor) + closingChar + current.text.substring(cursor)
    return TextFieldValue(
        text = pairedText,
        selection = TextRange(cursor)
    )
}