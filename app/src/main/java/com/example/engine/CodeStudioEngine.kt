package com.example.engine

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.model.Lesson
import com.example.model.LessonStep
import com.example.model.TrackId

data class AccessoryKey(
    val label: String,
    val insertText: String = label,
    val cursorBackOffset: Int = 0
)

data class AutocompleteSuggestion(
    val label: String,
    val insertText: String,
    val replaceLength: Int = 0,
    val cursorBackOffset: Int = 0
)

data class TapBuildBlock(
    val id: String,
    val label: String,
    val codeFragment: String
)

data class SyntaxPalette(
    val plain: Color,
    val keyword: Color,
    val tag: Color,
    val attribute: Color,
    val string: Color,
    val number: Color,
    val comment: Color,
    val decorator: Color,
    val punctuation: Color
) {
    companion object {
        fun forTheme(isLight: Boolean): SyntaxPalette = if (isLight) {
            SyntaxPalette(
                plain = Color(0xFF1A2922),
                keyword = Color(0xFF0E7A56),
                tag = Color(0xFFC2410C),
                attribute = Color(0xFF2563EB),
                string = Color(0xFF9A3412),
                number = Color(0xFF7C3AED),
                comment = Color(0xFF6B8075),
                decorator = Color(0xFFBE185D),
                punctuation = Color(0xFF475569)
            )
        } else {
            SyntaxPalette(
                plain = Color(0xFFEAF4EE),
                keyword = Color(0xFF5EEAD4),
                tag = Color(0xFFFF9E7D),
                attribute = Color(0xFF93C5FD),
                string = Color(0xFFFCD34D),
                number = Color(0xFFC4B5FD),
                comment = Color(0xFF6E8B7C),
                decorator = Color(0xFFF472B6),
                punctuation = Color(0xFF94B0A2)
            )
        }
    }
}

/**
 * Per-language keyboard accessory symbols tailored for Android touch ergonomics.
 */
object CodingAccessorySpec {

    fun keysFor(trackId: TrackId): List<AccessoryKey> = when (trackId) {
        TrackId.HTML -> listOf(
            AccessoryKey("<"),
            AccessoryKey(">"),
            AccessoryKey("</>", "</>", cursorBackOffset = 1),
            AccessoryKey("="),
            AccessoryKey("\""),
            AccessoryKey("'"),
            AccessoryKey("class=\"\"", "class=\"\"", cursorBackOffset = 1),
            AccessoryKey("id=\"\"", "id=\"\"", cursorBackOffset = 1)
        )

        TrackId.CSS -> listOf(
            AccessoryKey("{"),
            AccessoryKey("}"),
            AccessoryKey(":"),
            AccessoryKey(";"),
            AccessoryKey("#"),
            AccessoryKey("."),
            AccessoryKey("px"),
            AccessoryKey("%")
        )

        TrackId.JS, TrackId.ANGULAR -> listOf(
            AccessoryKey("("),
            AccessoryKey(")"),
            AccessoryKey("{"),
            AccessoryKey("}"),
            AccessoryKey("=>"),
            AccessoryKey(";"),
            AccessoryKey("const "),
            AccessoryKey("signal(", "signal()", cursorBackOffset = 1),
            AccessoryKey("@if", "@if () {\n  \n}", cursorBackOffset = 7)
        )

        TrackId.DATABASE -> listOf(
            AccessoryKey("SELECT", "SELECT "),
            AccessoryKey("FROM", "FROM "),
            AccessoryKey("WHERE", "WHERE "),
            AccessoryKey("JOIN", "JOIN "),
            AccessoryKey("*"),
            AccessoryKey("="),
            AccessoryKey(";"),
            AccessoryKey("'")
        )

        TrackId.CSHARP -> listOf(
            AccessoryKey("{"),
            AccessoryKey("}"),
            AccessoryKey(";"),
            AccessoryKey("("),
            AccessoryKey(")"),
            AccessoryKey("Console.WriteLine(", "Console.WriteLine();", cursorBackOffset = 2),
            AccessoryKey("int "),
            AccessoryKey("string ")
        )
    }
}

/**
 * Fast, deterministic 6-language syntax highlighter usable as a Compose VisualTransformation
 * and directly testable on the JVM.
 */
object CodeSyntaxHighlighter {

    private val htmlTagRegex = Regex("""</?[A-Za-z][A-Za-z0-9-]*|/?\s*>""")
    private val htmlAttrRegex = Regex("""\b([a-zA-Z_:][-a-zA-Z0-9_:.]*)(?=\s*=)""")
    private val htmlCommentRegex = Regex("""<!--[\s\S]*?-->""")

    private val cssCommentRegex = Regex("""/\*[\s\S]*?\*/""")
    private val cssPropRegex = Regex("""([a-zA-Z-]+)(?=\s*:)""")
    private val cssSelectorRegex = Regex("""([.#][a-zA-Z_-][a-zA-Z0-9_-]*)""")
    private val cssUnitNumRegex = Regex("""\b\d+(?:\.\d+)?(?:px|rem|em|vh|vw|%|s|ms|fr|deg)?\b|#[0-9a-fA-F]{3,8}\b""")

    private val lineCommentRegex = Regex("""//[^\n]*""")
    private val sqlCommentRegex = Regex("""--[^\n]*""")
    private val blockCommentRegex = Regex("""/\*[\s\S]*?\*/""")
    private val stringRegex = Regex("""\"(?:\\.|[^\"\\])*\"|'(?:\\.|[^'\\])*'|`(?:\\.|[^`\\])*`""")
    private val numberRegex = Regex("""\b\d+(?:\.\d+)?[mMdDfF]?\b""")
    private val angularDecoratorRegex = Regex("""@(?:Component|Injectable|Input|Output|if|else|for|switch|case|default|defer)\b""")

    private val jsKeywords = Regex(
        """\b(?:const|let|var|function|return|if|else|for|while|switch|case|break|continue|class|extends|new|this|import|export|from|default|async|await|try|catch|throw|typeof|interface|type|readonly|public|private|protected|signal|computed|effect|true|false|null|undefined)\b"""
    )

    private val sqlKeywords = Regex(
        """\b(?:SELECT|FROM|WHERE|JOIN|INNER|LEFT|RIGHT|OUTER|ON|GROUP|BY|ORDER|ASC|DESC|LIMIT|OFFSET|INSERT|INTO|VALUES|UPDATE|SET|DELETE|CREATE|TABLE|ALTER|DROP|PRIMARY|KEY|FOREIGN|REFERENCES|NOT|NULL|AND|OR|IN|LIKE|BETWEEN|AS|DISTINCT|COUNT|SUM|AVG|MIN|MAX|HAVING|CASE|WHEN|THEN|ELSE|END|AUTOINCREMENT|INTEGER|TEXT|REAL)\b""",
        RegexOption.IGNORE_CASE
    )

    private val csharpKeywords = Regex(
        """\b(?:using|namespace|class|struct|record|interface|enum|public|private|protected|internal|static|readonly|const|void|var|int|double|decimal|float|long|string|char|bool|if|else|for|foreach|while|do|switch|case|break|continue|return|new|try|catch|finally|throw|async|await|true|false|null|Console|WriteLine|Write|List|Dictionary|Queue|Stack)\b"""
    )

    fun highlight(code: String, trackId: TrackId, palette: SyntaxPalette): AnnotatedString {
        return buildAnnotatedString {
            append(code)
            if (code.isEmpty()) return@buildAnnotatedString

            when (trackId) {
                TrackId.HTML -> {
                    applyMatches(htmlTagRegex, code, SpanStyle(color = palette.tag, fontWeight = FontWeight.SemiBold))
                    applyMatches(htmlAttrRegex, code, SpanStyle(color = palette.attribute))
                    applyMatches(stringRegex, code, SpanStyle(color = palette.string))
                    applyMatches(htmlCommentRegex, code, SpanStyle(color = palette.comment))
                }

                TrackId.CSS -> {
                    applyMatches(cssSelectorRegex, code, SpanStyle(color = palette.tag, fontWeight = FontWeight.SemiBold))
                    applyMatches(cssPropRegex, code, SpanStyle(color = palette.attribute))
                    applyMatches(cssUnitNumRegex, code, SpanStyle(color = palette.number))
                    applyMatches(stringRegex, code, SpanStyle(color = palette.string))
                    applyMatches(cssCommentRegex, code, SpanStyle(color = palette.comment))
                }

                TrackId.JS -> {
                    applyMatches(jsKeywords, code, SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold))
                    applyMatches(numberRegex, code, SpanStyle(color = palette.number))
                    applyMatches(stringRegex, code, SpanStyle(color = palette.string))
                    applyMatches(blockCommentRegex, code, SpanStyle(color = palette.comment))
                    applyMatches(lineCommentRegex, code, SpanStyle(color = palette.comment))
                }

                TrackId.ANGULAR -> {
                    applyMatches(jsKeywords, code, SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold))
                    applyMatches(angularDecoratorRegex, code, SpanStyle(color = palette.decorator, fontWeight = FontWeight.Bold))
                    applyMatches(htmlTagRegex, code, SpanStyle(color = palette.tag))
                    applyMatches(numberRegex, code, SpanStyle(color = palette.number))
                    applyMatches(stringRegex, code, SpanStyle(color = palette.string))
                    applyMatches(blockCommentRegex, code, SpanStyle(color = palette.comment))
                    applyMatches(lineCommentRegex, code, SpanStyle(color = palette.comment))
                }

                TrackId.DATABASE -> {
                    applyMatches(sqlKeywords, code, SpanStyle(color = palette.keyword, fontWeight = FontWeight.Bold))
                    applyMatches(numberRegex, code, SpanStyle(color = palette.number))
                    applyMatches(stringRegex, code, SpanStyle(color = palette.string))
                    applyMatches(sqlCommentRegex, code, SpanStyle(color = palette.comment))
                    applyMatches(blockCommentRegex, code, SpanStyle(color = palette.comment))
                }

                TrackId.CSHARP -> {
                    applyMatches(csharpKeywords, code, SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold))
                    applyMatches(numberRegex, code, SpanStyle(color = palette.number))
                    applyMatches(stringRegex, code, SpanStyle(color = palette.string))
                    applyMatches(blockCommentRegex, code, SpanStyle(color = palette.comment))
                    applyMatches(lineCommentRegex, code, SpanStyle(color = palette.comment))
                }
            }
        }
    }

    private fun AnnotatedString.Builder.applyMatches(
        regex: Regex,
        source: String,
        style: SpanStyle
    ) {
        for (match in regex.findAll(source)) {
            val range = if (match.groups.size > 1 && match.groups[1] != null) {
                match.groups[1]!!.range
            } else {
                match.range
            }
            if (range.first >= 0 && range.last < source.length) {
                addStyle(style, range.first, range.last + 1)
            }
        }
    }

    fun visualTransformation(trackId: TrackId, palette: SyntaxPalette): VisualTransformation {
        return VisualTransformation { text ->
            TransformedText(
                text = highlight(text.text, trackId, palette),
                offsetMapping = OffsetMapping.Identity
            )
        }
    }
}

/**
 * Context-aware 0ms offline autocomplete engine for the 6 tracks + active lesson step.
 */
object SmartAutocompleteEngine {

    private val trackVocabulary: Map<TrackId, List<AutocompleteSuggestion>> = mapOf(
        TrackId.HTML to listOf(
            AutocompleteSuggestion("<h1>...</h1>", "<h1></h1>", cursorBackOffset = 5),
            AutocompleteSuggestion("<p>...</p>", "<p></p>", cursorBackOffset = 4),
            AutocompleteSuggestion("<div class=\"\">", "<div class=\"\"></div>", cursorBackOffset = 8),
            AutocompleteSuggestion("<a href=\"\">", "<a href=\"\"></a>", cursorBackOffset = 6),
            AutocompleteSuggestion("<button>", "<button></button>", cursorBackOffset = 9),
            AutocompleteSuggestion("<img src=\"\" alt=\"\">", "<img src=\"\" alt=\"\" />", cursorBackOffset = 11),
            AutocompleteSuggestion("<ul><li>", "<ul>\n  <li></li>\n</ul>", cursorBackOffset = 11)
        ),
        TrackId.CSS to listOf(
            AutocompleteSuggestion("display: flex;", "display: flex;"),
            AutocompleteSuggestion("display: grid;", "display: grid;"),
            AutocompleteSuggestion("color: ", "color: ;", cursorBackOffset = 1),
            AutocompleteSuggestion("background: ", "background: ;", cursorBackOffset = 1),
            AutocompleteSuggestion("padding: 16px;", "padding: 16px;"),
            AutocompleteSuggestion("border-radius: 12px;", "border-radius: 12px;"),
            AutocompleteSuggestion("gap: 12px;", "gap: 12px;"),
            AutocompleteSuggestion("justify-content: center;", "justify-content: center;")
        ),
        TrackId.JS to listOf(
            AutocompleteSuggestion("console.log()", "console.log();", cursorBackOffset = 2),
            AutocompleteSuggestion("const ", "const "),
            AutocompleteSuggestion("let ", "let "),
            AutocompleteSuggestion("function () {}", "function name() {\n  \n}", cursorBackOffset = 12),
            AutocompleteSuggestion("() => {}", "() => {\n  \n}", cursorBackOffset = 2),
            AutocompleteSuggestion("if () {}", "if () {\n  \n}", cursorBackOffset = 7),
            AutocompleteSuggestion(".map()", ".map(item => )", cursorBackOffset = 1),
            AutocompleteSuggestion(".filter()", ".filter(item => )", cursorBackOffset = 1)
        ),
        TrackId.ANGULAR to listOf(
            AutocompleteSuggestion("signal()", "signal()", cursorBackOffset = 1),
            AutocompleteSuggestion("computed()", "computed(() => )", cursorBackOffset = 1),
            AutocompleteSuggestion("@if () {}", "@if () {\n  \n}", cursorBackOffset = 7),
            AutocompleteSuggestion("@for ()", "@for (item of items(); track item.id) {\n  \n}", cursorBackOffset = 2),
            AutocompleteSuggestion("@Component", "@Component({\n  standalone: true,\n  selector: 'app-demo',\n  template: ``\n})", cursorBackOffset = 3),
            AutocompleteSuggestion("standalone: true", "standalone: true,"),
            AutocompleteSuggestion("input()", "input<string>()", cursorBackOffset = 1)
        ),
        TrackId.DATABASE to listOf(
            AutocompleteSuggestion("SELECT * FROM ", "SELECT * FROM "),
            AutocompleteSuggestion("WHERE ", "WHERE "),
            AutocompleteSuggestion("ORDER BY ", "ORDER BY "),
            AutocompleteSuggestion("GROUP BY ", "GROUP BY "),
            AutocompleteSuggestion("INNER JOIN ", "INNER JOIN "),
            AutocompleteSuggestion("COUNT(*)", "COUNT(*)"),
            AutocompleteSuggestion("INSERT INTO ", "INSERT INTO "),
            AutocompleteSuggestion("LIMIT 10;", "LIMIT 10;")
        ),
        TrackId.CSHARP to listOf(
            AutocompleteSuggestion("Console.WriteLine()", "Console.WriteLine();", cursorBackOffset = 2),
            AutocompleteSuggestion("string ", "string "),
            AutocompleteSuggestion("int ", "int "),
            AutocompleteSuggestion("bool ", "bool "),
            AutocompleteSuggestion("if () {}", "if () {\n  \n}", cursorBackOffset = 7),
            AutocompleteSuggestion("for (int i = 0; ...)", "for (int i = 0; i < 5; i++) {\n  \n}", cursorBackOffset = 2),
            AutocompleteSuggestion("$\"{}\"", "$\"{}\"", cursorBackOffset = 2),
            AutocompleteSuggestion("var ", "var ")
        )
    )

    fun suggest(
        code: String,
        cursorPosition: Int,
        trackId: TrackId,
        step: LessonStep? = null
    ): List<AutocompleteSuggestion> {
        val safeCursor = cursorPosition.coerceIn(0, code.length)
        val prefix = extractPrefixToken(code, safeCursor)

        val candidates = mutableListOf<AutocompleteSuggestion>()

        // Contextual target tokens from the active step (highest priority)
        val stepTokens = extractStepTokens(step)
        stepTokens.forEach { tok ->
            candidates.add(
                AutocompleteSuggestion(
                    label = tok,
                    insertText = tok,
                    replaceLength = 0
                )
            )
        }

        // Track-level vocabulary
        candidates.addAll(trackVocabulary[trackId].orEmpty())

        val deduped = candidates.distinctBy { it.label.lowercase() }

        if (prefix.isBlank()) {
            return deduped.take(8)
        }

        val matching = deduped
            .filter {
                it.label.startsWith(prefix, ignoreCase = true) ||
                    it.insertText.startsWith(prefix, ignoreCase = true) ||
                    it.label.contains(prefix, ignoreCase = true)
            }
            .sortedByDescending {
                it.insertText.startsWith(prefix, ignoreCase = true)
            }
            .map { suggestion ->
                val canReplace = suggestion.insertText.startsWith(prefix, ignoreCase = true)
                if (canReplace) {
                    suggestion.copy(replaceLength = prefix.length)
                } else {
                    suggestion
                }
            }

        return (matching.ifEmpty { deduped }).take(8)
    }

    internal fun extractPrefixToken(code: String, cursor: Int): String {
        if (cursor <= 0 || code.isEmpty()) return ""
        var start = cursor
        while (start > 0) {
            val ch = code[start - 1]
            if (ch.isLetterOrDigit() || ch == '_' || ch == '-' || ch == '<' || ch == '@' || ch == '.') {
                start--
            } else {
                break
            }
        }
        return code.substring(start, cursor)
    }

    private fun extractStepTokens(step: LessonStep?): List<String> {
        if (step == null) return emptyList()
        val raw = listOfNotNull(step.to, step.expectedLine, step.solution)
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?: return emptyList()

        val tokens = mutableListOf<String>()
        if (raw.length <= 36 && !raw.contains('\n')) {
            tokens.add(raw)
        } else {
            raw.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.length <= 32 }
                .take(3)
                .forEach { tokens.add(it) }
        }
        return tokens
    }
}

/**
 * Generates touch-friendly code bricks for Tap-to-Build mode on mobile screens.
 */
object TapToBuildBlockGenerator {

    fun generateBlocks(step: LessonStep?, lesson: Lesson): List<TapBuildBlock> {
        val targetSource = listOfNotNull(
            step?.to?.takeIf { it.isNotBlank() },
            step?.expectedLine?.takeIf { it.isNotBlank() },
            step?.solution?.takeIf { it.isNotBlank() },
            lesson.expectedCode.takeIf { it.isNotBlank() }
        ).firstOrNull()?.trim() ?: return emptyList()

        val nonEmptyLines = targetSource.lines().map { it.trim() }.filter { it.isNotEmpty() }

        val fragments: List<String> = when {
            nonEmptyLines.size in 2..6 -> nonEmptyLines
            nonEmptyLines.size > 6 -> nonEmptyLines.take(6)
            else -> splitSingleLineIntoBricks(targetSource, lesson.trackId)
        }

        return fragments.mapIndexed { idx, frag ->
            TapBuildBlock(
                id = "brick_${step?.id ?: lesson.id}_$idx",
                label = frag.take(34),
                codeFragment = frag
            )
        }
    }

    private fun splitSingleLineIntoBricks(line: String, trackId: TrackId): List<String> {
        return when (trackId) {
            TrackId.HTML -> {
                val tagParts = Regex("""<[^>]+>|[^<]+""")
                    .findAll(line)
                    .map { it.value.trim() }
                    .filter { it.isNotEmpty() }
                    .toList()
                if (tagParts.size >= 2) tagParts else listOf(line)
            }

            TrackId.DATABASE -> {
                val sqlParts = Regex("""(?i)(?=\b(?:SELECT|FROM|WHERE|JOIN|INNER JOIN|LEFT JOIN|ORDER BY|GROUP BY|LIMIT)\b)""")
                    .split(line)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (sqlParts.size >= 2) sqlParts else line.split(" ").filter { it.isNotBlank() }.chunked(2).map { it.joinToString(" ") }
            }

            else -> {
                val parts = line.split(Regex("""(?<=[;:{},=])\s+|\s+(?=[{=])"""))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (parts.size >= 2) parts else listOf(line)
            }
        }
    }
}
