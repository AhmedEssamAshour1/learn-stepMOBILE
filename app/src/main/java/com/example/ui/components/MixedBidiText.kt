package com.example.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.example.ui.theme.LocalCodeFontFamily
import com.example.ui.theme.StepLearnThemeTokens

private const val LRI = "\u2066" // Unicode Left-to-Right Isolate
private const val PDI = "\u2069" // Unicode Pop Directional Isolate

data class BidiSegment(
    val text: String,
    val isCode: Boolean,
    val isLtrIsolated: Boolean
)

/**
 * Splits mixed Arabic + English/Code text into segments where:
 * 1) Backtick-wrapped inline code (`...`) is marked as monospace code + LTR isolated.
 * 2) HTML/XML tags (e.g. <h1>, </title>, <meta charset="UTF-8">) are marked as code + LTR isolated.
 * 3) Inline technical Latin identifiers/expressions (e.g. Console.WriteLine, signal(), @for, SELECT, src/app/app.ts)
 *    are wrapped in Unicode LTR Isolate (LRI/PDI) so punctuation and brackets never mirror in RTL prose.
 */
object BidiTextFormatter {

    private val tokenRegex = Regex(
        pattern = """`([^`]+)`|(<\/?[a-zA-Z][a-zA-Z0-9-]*(?:\s+[^<>]*)?\/?>)|([@#$]?[A-Za-z_][A-Za-z0-9_-]*(?:[./:-][A-Za-z0-9_-]+)*(?:\(\))?)"""
    )

    fun parseSegments(input: String): List<BidiSegment> {
        if (input.isEmpty()) return emptyList()
        val segments = mutableListOf<BidiSegment>()
        var cursor = 0

        for (match in tokenRegex.findAll(input)) {
            val start = match.range.first
            if (start > cursor) {
                segments.add(
                    BidiSegment(
                        text = input.substring(cursor, start),
                        isCode = false,
                        isLtrIsolated = false
                    )
                )
            }

            val backtickInner = match.groups[1]?.value
            val htmlTag = match.groups[2]?.value
            val latinToken = match.groups[3]?.value

            when {
                backtickInner != null -> segments.add(
                    BidiSegment(
                        text = backtickInner,
                        isCode = true,
                        isLtrIsolated = true
                    )
                )

                htmlTag != null -> segments.add(
                    BidiSegment(
                        text = htmlTag,
                        isCode = true,
                        isLtrIsolated = true
                    )
                )

                latinToken != null -> {
                    val looksLikeCode = latinToken.contains('.') ||
                        latinToken.contains('(') ||
                        latinToken.contains('/') ||
                        latinToken.contains(':') ||
                        latinToken.contains('=') ||
                        latinToken.startsWith("@") ||
                        latinToken.startsWith("#") ||
                        latinToken.startsWith("$")
                    segments.add(
                        BidiSegment(
                            text = latinToken,
                            isCode = looksLikeCode,
                            isLtrIsolated = true
                        )
                    )
                }
            }

            cursor = match.range.last + 1
        }

        if (cursor < input.length) {
            segments.add(
                BidiSegment(
                    text = input.substring(cursor),
                    isCode = false,
                    isLtrIsolated = false
                )
            )
        }
        return segments
    }

    fun formatPlainIsolated(input: String): String {
        return parseSegments(input).joinToString(separator = "") { seg ->
            if (seg.isLtrIsolated) "$LRI${seg.text}$PDI" else seg.text
        }
    }
}

@Composable
fun MixedBidiText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val extended = StepLearnThemeTokens.colors
    val codeFont = LocalCodeFontFamily.current
    val codeAccent = MaterialTheme.colorScheme.secondary
    val inlineBg = extended.inlineCodeBg

    val annotated: AnnotatedString = remember(text, codeAccent, inlineBg, codeFont) {
        val segments = BidiTextFormatter.parseSegments(text)
        buildAnnotatedString {
            for (segment in segments) {
                if (segment.isCode) {
                    withStyle(
                        SpanStyle(
                            fontFamily = codeFont,
                            fontWeight = FontWeight.Medium,
                            color = codeAccent,
                            background = inlineBg
                        )
                    ) {
                        append(LRI)
                        append(' ')
                        append(segment.text)
                        append(' ')
                        append(PDI)
                    }
                } else if (segment.isLtrIsolated) {
                    append(LRI)
                    append(segment.text)
                    append(PDI)
                } else {
                    append(segment.text)
                }
            }
        }
    }

    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow
    )
}
