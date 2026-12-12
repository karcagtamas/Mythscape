package eu.karcags.mythscape.ui.components.editor

import eu.karcags.mythscape.lsp.LspPosition
import eu.karcags.mythscape.lsp.LspRange

object EditorPositionUtils {

    fun offsetToPosition(text: String, offset: Int): LspPosition {
        val safeOffset = offset.coerceIn(0, text.length)
        val before = text.substring(0, safeOffset)
        val line = before.count { it == '\n' }
        val lastNewLine = before.lastIndexOf('\n')
        val character = if (lastNewLine == -1) safeOffset else safeOffset - lastNewLine - 1
        return LspPosition(line = line, character = character)
    }

    fun positionToOffset(text: String, position: LspPosition): Int {
        var currentLine = 0
        var lineStartOffset = 0

        while (currentLine < position.line && lineStartOffset < text.length) {
            val nextNewLine = text.indexOf('\n', lineStartOffset)
            if (nextNewLine == -1) {
                lineStartOffset = text.length
                break
            }
            lineStartOffset += nextNewLine + 1
            currentLine++
        }

        val lineEndOffset = text.indexOf('\n', lineStartOffset).let { if (it == -1) text.length else it }
        return (lineStartOffset + position.character).coerceIn(lineStartOffset, lineEndOffset)
    }

    fun rangeToIntRange(text: String, range: LspRange): IntRange {
        val start = positionToOffset(text, range.start)
        val end = positionToOffset(text, range.end).coerceAtLeast(start + 1).coerceAtMost(text.length)
        return start until end
    }

    fun isPositionInRange(pos: LspPosition, range: LspRange): Boolean {
        if (pos.line < range.start.line || pos.line > range.end.line) return false
        if (pos.line == range.start.line && pos.character < range.start.character) return false
        if (pos.line == range.end.line && pos.character > range.end.character) return false
        return true
    }
}