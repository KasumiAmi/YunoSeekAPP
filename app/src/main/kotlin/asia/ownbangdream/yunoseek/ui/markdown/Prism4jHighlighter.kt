package asia.ownbangdream.yunoseek.ui.markdown

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/**
 * Syntax highlighter for code blocks.
 * Uses lightweight regex-based highlighting with Catppuccin Mocha dark theme colors.
 * Falls back gracefully for unknown languages.
 */
object Prism4jHighlighter {

    // Catppuccin Mocha colors
    private val keywordColor = Color(0xFFCBA6F7)
    private val stringColor = Color(0xFFA6E3A1)
    private val commentColor = Color(0xFF6C7086)
    private val functionColor = Color(0xFF89B4FA)
    private val numberColor = Color(0xFFFAB387)
    private val annotationColor = Color(0xFFF9E2AF)
    private val punctuationColor = Color(0xFFBAC2DE)
    private val tagColor = Color(0xFFF38BA8)

    // Common keywords across languages
    private val keywords = setOf(
        // Kotlin/Java
        "val", "var", "fun", "class", "object", "interface", "if", "else", "when",
        "for", "while", "do", "return", "break", "continue", "null", "true", "false",
        "private", "public", "protected", "internal", "open", "override", "abstract",
        "final", "static", "const", "lateinit", "companion", "import", "package",
        "this", "super", "is", "as", "in", "out", "by", "where", "typealias",
        "data", "sealed", "enum", "annotation", "suspend", "inline", "noinline",
        "crossinline", "reified", "tailrec", "operator", "infix",
        // Python
        "def", "lambda", "pass", "with", "try", "except", "finally", "raise",
        "yield", "async", "await", "global", "nonlocal", "assert", "del", "from",
        "and", "or", "not", "is", "in", "None", "True", "False", "self",
        // JavaScript/TypeScript
        "let", "const", "function", "extends", "implements", "new", "delete",
        "typeof", "instanceof", "void", "switch", "case", "default", "throw",
        "catch", "Promise", "async", "await", "export", "default",
        // Rust
        "fn", "let", "mut", "pub", "use", "mod", "struct", "enum", "trait",
        "impl", "match", "unsafe", "move", "ref", "static", "self", "Self",
        // Go
        "func", "go", "chan", "select", "defer", "range", "type", "map",
        // C/C++
        "int", "char", "float", "double", "long", "short", "unsigned", "signed",
        "struct", "union", "sizeof", "typedef", "define", "include",
        // SQL
        "SELECT", "FROM", "WHERE", "INSERT", "UPDATE", "DELETE", "CREATE",
        "TABLE", "DROP", "ALTER", "JOIN", "ON", "AND", "OR", "NOT", "NULL",
        "PRIMARY", "KEY", "FOREIGN", "REFERENCES", "DEFAULT", "UNIQUE"
    )

    fun highlight(code: String, language: String?): AnnotatedString {
        if (language.isNullOrBlank()) return AnnotatedString(code)

        return buildAnnotatedString {
            val lines = code.lines()
            lines.forEachIndexed { lineIndex, line ->
                if (lineIndex > 0) append("\n")
                highlightLine(line)
            }
        }
    }

    private fun AnnotatedString.Builder.highlightLine(line: String) {
        // Comment detection (// or #)
        val commentIdx = findCommentStart(line)
        val codePart = if (commentIdx >= 0) line.substring(0, commentIdx) else line
        val commentPart = if (commentIdx >= 0) line.substring(commentIdx) else ""

        // Tokenize code part
        val tokens = tokenize(codePart)
        for (token in tokens) {
            when (token.type) {
                TokenType.KEYWORD -> withStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.Bold)) { append(token.text) }
                TokenType.STRING -> withStyle(SpanStyle(color = stringColor)) { append(token.text) }
                TokenType.NUMBER -> withStyle(SpanStyle(color = numberColor)) { append(token.text) }
                TokenType.ANNOTATION -> withStyle(SpanStyle(color = annotationColor)) { append(token.text) }
                TokenType.FUNCTION -> withStyle(SpanStyle(color = functionColor)) { append(token.text) }
                TokenType.PUNCTUATION -> withStyle(SpanStyle(color = punctuationColor)) { append(token.text) }
                TokenType.PLAIN -> append(token.text)
            }
        }

        // Append comment
        if (commentPart.isNotEmpty()) {
            withStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic)) {
                append(commentPart)
            }
        }
    }

    private fun findCommentStart(line: String): Int {
        // Find // or # (but not inside strings)
        var inString = false
        var stringChar = ' '
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (inString) {
                if (c == stringChar && (i == 0 || line[i - 1] != '\\')) inString = false
            } else {
                if (c == '"' || c == '\'' || c == '`') { inString = true; stringChar = c }
                else if (c == '#' && i < line.length) return i
                else if (c == '/' && i + 1 < line.length && line[i + 1] == '/') return i
            }
            i++
        }
        return -1
    }

    private fun tokenize(text: String): List<Token> {
        val tokens = mutableListOf<Token>()
        val regex = Regex("""("(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*'|`[^`]*`)|(@\w+)|(\b\d+\.?\d*\b)|(\b[A-Za-z_]\w*\b)|([{}()\[\].,;:<>=+\-*/%!&|^~?]+)|(\s+)""")
        var lastEnd = 0
        for (match in regex.findAll(text)) {
            if (match.range.first > lastEnd) {
                tokens.add(Token(TokenType.PLAIN, text.substring(lastEnd, match.range.first)))
            }
            val value = match.value
            tokens.add(when {
                match.groups[1] != null -> Token(TokenType.STRING, value)
                match.groups[2] != null -> Token(TokenType.ANNOTATION, value)
                match.groups[3] != null -> Token(TokenType.NUMBER, value)
                match.groups[4] != null -> {
                    if (value in keywords) Token(TokenType.KEYWORD, value)
                    else {
                        // Check if followed by ( for function call
                        val after = text.substring(match.range.last + 1).trimStart()
                        if (after.startsWith("(")) Token(TokenType.FUNCTION, value)
                        else Token(TokenType.PLAIN, value)
                    }
                }
                match.groups[5] != null -> Token(TokenType.PUNCTUATION, value)
                match.groups[6] != null -> Token(TokenType.PLAIN, value)
                else -> Token(TokenType.PLAIN, value)
            })
            lastEnd = match.range.last + 1
        }
        if (lastEnd < text.length) {
            tokens.add(Token(TokenType.PLAIN, text.substring(lastEnd)))
        }
        return tokens
    }

    private enum class TokenType { KEYWORD, STRING, NUMBER, ANNOTATION, FUNCTION, PUNCTUATION, PLAIN }
    private data class Token(val type: TokenType, val text: String)
}
