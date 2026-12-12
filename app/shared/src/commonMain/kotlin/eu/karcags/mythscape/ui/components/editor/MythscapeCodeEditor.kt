package eu.karcags.mythscape.ui.components.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.karcags.mythscape.lsp.LspDiagnostic
import eu.karcags.mythscape.lsp.LspPosition
import eu.karcags.mythscape.ui.components.common.VerticalLine
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MythscapeCodeEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onSaveShortcut: () -> Unit = {},
    lspCompletions: List<SuggestionItem> = emptyList(),
    localSuggestions: List<SuggestionItem> = emptyList(),
    diagnostics: List<LspDiagnostic> = emptyList(),
    isLspConnected: Boolean = false,
    onRequestHover: suspend (LspPosition) -> String? = { null },
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    var dismissPopup by remember(value.text, value.selection) { mutableStateOf(false) }

    val combinedSuggestions = remember(value, lspCompletions, localSuggestions, dismissPopup) {
        if (dismissPopup) {
            emptyList()
        } else {
            val localMatches = EditorIntelliSense.getSuggestions(value, localSuggestions)
            (lspCompletions + localMatches).distinctBy { it.trigger }.take(8)
        }
    }
    var selectedSuggestionIndex by remember(combinedSuggestions) { mutableStateOf(0) }

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var hoverPointerOffset by remember { mutableStateOf<Offset?>(null) }
    var hoverTooltipText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(hoverPointerOffset, value.text) {
        val offset = hoverPointerOffset
        val layout = textLayoutResult
        if (offset == null || layout == null || value.text.isEmpty()) {
            hoverTooltipText = null
            return@LaunchedEffect
        }

        delay(350L.milliseconds)

        val charOffset = layout.getOffsetForPosition(offset)
        val lspPosition = EditorPositionUtils.offsetToPosition(value.text, charOffset)

        val matchingDiagnostic =
            diagnostics.firstOrNull { EditorPositionUtils.isPositionInRange(lspPosition, it.range) }
        val serverHover = onRequestHover(lspPosition)

        hoverTooltipText = listOfNotNull(
            matchingDiagnostic?.let { "[ERROR] ${it.message}" },
            serverHover,
        ).joinToString("\n\n").ifBlank { null }
    }

    val (currentLine, currentColumn, totalLines) = remember(value.text, value.selection) {
        val position = EditorPositionUtils.offsetToPosition(value.text, value.selection.start)
        val total = value.text.count { it == '\n' } + 1
        Triple(position.line + 1, position.character + 1, total)
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val errorColor = MaterialTheme.colorScheme.error

    val syntaxTransformation = remember(primaryColor, secondaryColor, errorColor) {
        EditorSyntaxTransformation(
            keywordColor = primaryColor,
            linkColor = secondaryColor,
            stringColor = Color(0xFFA5D6A7),
            commentColor = Color(0xFF6E7681),
            errorColor = errorColor,
            diagnostics = diagnostics,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(vertical = 8.dp),
            ) {
                EditorLineGutter(
                    totalLines = totalLines,
                    currentLine = currentLine,
                    diagnostics = diagnostics,
                )

                VerticalLine(
                    alpha = 0.3f,
                    height = (totalLines * 18).dp.coerceAtLeast(450.dp),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .onPointerEvent(PointerEventType.Move) { event ->
                            hoverPointerOffset = event.changes.firstOrNull()?.position
                        }
                        .onPointerEvent(PointerEventType.Exit) { event ->
                            hoverPointerOffset = null
                            hoverTooltipText = null
                        },
                ) {
                    if (value.text.isEmpty()) {
                        Text(
                            text = "// Write Kotlin DSL scripts or markdown. Type '/' or '@' for IntelliSense...",
                            color = Color.DarkGray,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 18.sp,
                        )
                    }

                    BasicTextField(
                        value = value,
                        onValueChange = { incoming ->
                            onValueChange(handleAutoClosingPairs(value, incoming))
                        },
                        onTextLayout = { textLayoutResult = it },
                        visualTransformation = syntaxTransformation,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 18.sp,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 450.dp)
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                                if ((keyEvent.isCtrlPressed || keyEvent.isMetaPressed) && keyEvent.key == Key.S) {
                                    onSaveShortcut()
                                    return@onPreviewKeyEvent true
                                }

                                if (combinedSuggestions.isNotEmpty()) {
                                    when (keyEvent.key) {
                                        Key.Escape -> {
                                            dismissPopup = true
                                            return@onPreviewKeyEvent true
                                        }

                                        Key.DirectionDown -> {
                                            selectedSuggestionIndex =
                                                (selectedSuggestionIndex + 1) % combinedSuggestions.size
                                            return@onPreviewKeyEvent true
                                        }

                                        Key.DirectionUp -> {
                                            selectedSuggestionIndex =
                                                if (selectedSuggestionIndex - 1 < 0) combinedSuggestions.lastIndex else selectedSuggestionIndex - 1
                                            return@onPreviewKeyEvent true
                                        }

                                        Key.Enter, Key.Tab -> {
                                            val chosen = combinedSuggestions[selectedSuggestionIndex]
                                            onValueChange(EditorIntelliSense.applySuggestion(value, chosen))
                                            return@onPreviewKeyEvent true
                                        }

                                        else -> {}
                                    }
                                }

                                if (keyEvent.key == Key.Tab) {
                                    val cursor = value.selection.start
                                    val newText = value.text.replaceRange(cursor, value.selection.end, "  ")
                                    onValueChange(TextFieldValue(newText, TextRange(cursor + 2)))
                                    return@onPreviewKeyEvent true
                                }

                                false
                            },
                    )

                    EditorHoverTooltip(
                        text = hoverTooltipText,
                        pointerOffset = hoverPointerOffset,
                    )
                }
            }

            EditorIntelliSensePopup(
                suggestions = combinedSuggestions,
                selectedIndex = selectedSuggestionIndex,
                onSelectSuggestion = { chosen ->
                    onValueChange(EditorIntelliSense.applySuggestion(value, chosen))
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
            )
        }

        EditorStatusBar(
            isLspConnected = isLspConnected,
            errorCount = diagnostics.size,
            currentLine = currentLine,
            currentColumn = currentColumn,
        )
    }
}