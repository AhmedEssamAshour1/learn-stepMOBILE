package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CodeSyntaxHighlighter
import com.example.engine.SyntaxPalette
import com.example.model.TrackId
import com.example.ui.theme.LocalCodeFontFamily
import com.example.ui.theme.StepLearnThemeTokens

/**
 * Native Jetpack Compose code editor featuring:
 * - Fixed line number gutter aligned with editor lines
 * - 6-language syntax highlighting via [CodeSyntaxHighlighter]
 * - Strict LTR direction and active monospace code font via [LocalCodeFontFamily]
 * - Instant visual error-line band highlight when [errorLine] is reported
 */
@Composable
fun LocalCodeEditor(
    fileName: String,
    trackId: TrackId,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    errorLine: Int?,
    modifier: Modifier = Modifier,
    minHeightDp: Int = 220,
    maxHeightDp: Int = 380
) {
    val extended = StepLearnThemeTokens.colors
    val codeFont = LocalCodeFontFamily.current
    val isLightCodeSurface = extended.codeSurface.luminance() > 0.5f
    val syntaxPalette = remember(isLightCodeSurface) { SyntaxPalette.forTheme(isLightCodeSurface) }
    val visualTransformation = remember(trackId, syntaxPalette) {
        CodeSyntaxHighlighter.visualTransformation(trackId, syntaxPalette)
    }

    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val lineCount = remember(value.text) { value.text.count { it == '\n' } + 1 }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val errorHighlightBg = extended.educationalError.copy(alpha = 0.22f)
    val errorIndicatorColor = extended.educationalError
    val codeLineHeightSp = 22.sp

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (errorLine != null) {
                extended.educationalError.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outline
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Editor File Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(trackId.accentColor)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = codeFont,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (errorLine != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extended.educationalErrorContainer,
                            border = BorderStroke(1.dp, extended.educationalError.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("editor_error_line_badge")
                        ) {
                            Text(
                                text = "خطأ في السطر $errorLine",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.educationalError,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "$lineCount سطر",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // Strict LTR Code Surface with Fixed Line Number Gutter + Highlighted BasicTextField
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minHeightDp.dp, max = maxHeightDp.dp)
                        .background(extended.codeSurface)
                        .verticalScroll(verticalScroll)
                        .height(IntrinsicSize.Min)
                ) {
                    // Fixed Line Number Gutter
                    Column(
                        modifier = Modifier
                            .width(44.dp)
                            .fillMaxHeight()
                            .background(extended.codeSurface.copy(alpha = 0.85f))
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        for (lineNum in 1..lineCount.coerceAtLeast(1)) {
                            val isErr = errorLine == lineNum
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isErr) errorHighlightBg else androidx.compose.ui.graphics.Color.Transparent
                                    )
                                    .padding(end = 8.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = lineNum.toString(),
                                    style = TextStyle(
                                        fontFamily = codeFont,
                                        fontSize = 12.sp,
                                        lineHeight = codeLineHeightSp,
                                        fontWeight = if (isErr) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.End
                                    ),
                                    color = if (isErr) {
                                        errorIndicatorColor
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    }
                                )
                            }
                        }
                    }

                    // Thin gutter divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                    )

                    // Scrollable Syntax-Highlighted Code Canvas
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(horizontalScroll)
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            visualTransformation = visualTransformation,
                            onTextLayout = { layout -> textLayoutResult = layout },
                            textStyle = TextStyle(
                                fontFamily = codeFont,
                                fontSize = 13.5.sp,
                                lineHeight = codeLineHeightSp,
                                color = extended.codeInk
                            ),
                            cursorBrush = SolidColor(extended.codeAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = (minHeightDp - 24).dp)
                                .drawBehind {
                                    val targetLine = errorLine ?: return@drawBehind
                                    val layout = textLayoutResult ?: return@drawBehind
                                    val zeroIdx = targetLine - 1
                                    if (zeroIdx in 0 until layout.lineCount) {
                                        val top = layout.getLineTop(zeroIdx)
                                        val bottom = layout.getLineBottom(zeroIdx)
                                        val bandHeight = (bottom - top).coerceAtLeast(18f)
                                        drawRect(
                                            color = errorHighlightBg,
                                            topLeft = Offset(-12.dp.toPx(), top),
                                            size = Size(size.width + 24.dp.toPx(), bandHeight)
                                        )
                                        drawRect(
                                            color = errorIndicatorColor,
                                            topLeft = Offset(-12.dp.toPx(), top),
                                            size = Size(3.dp.toPx(), bandHeight)
                                        )
                                    }
                                }
                                .testTag("workbench_code_editor")
                        )
                    }
                }
            }
        }
    }
}
