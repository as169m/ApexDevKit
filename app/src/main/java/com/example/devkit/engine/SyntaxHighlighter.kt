package com.example.devkit.engine

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

data class SyntaxPalette(
    val keyword: Color,
    val stringLit: Color,
    val number: Color,
    val comment: Color,
    val typeOrKey: Color,
    val punctuation: Color
)

object SyntaxHighlighter {

    private val commonKeywords = setOf(
        "fun", "val", "var", "class", "data", "object", "interface", "return", "if", "else", "when", "for", "while",
        "import", "package", "private", "public", "suspend", "true", "false", "null", "try", "catch",
        "function", "const", "let", "export", "async", "await", "def", "from", "select", "where", "order", "by",
        "insert", "into", "values", "update", "delete", "create", "table", "join", "group", "limit", "as",
        "server", "location", "listen", "echo", "declare", "use", "new", "echo"
    )

    private val tokenRegex = Regex(
        "(//[^\\n]*|#[^\\n]*|/\\*[\\s\\S]*?\\*/)|" + // 1: comments
            "(\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*')|" + // 2: strings
            "(\\b\\d+(?:\\.\\d+)?\\b)|" + // 3: numbers
            "(\\b[A-Za-z_][A-Za-z0-9_]*\\b)|" + // 4: identifiers/keywords
            "(\\{\\{[^}]+\\}\\})" // 5: template placeholders
    )

    fun highlight(code: String, language: String, palette: SyntaxPalette): AnnotatedString {
        // Bound highlighting length for mid-range mobile frame smoothness
        if (code.length > 25_000) return AnnotatedString(code)
        val isJson = language.equals("JSON", ignoreCase = true)

        return buildAnnotatedString {
            append(code)
            tokenRegex.findAll(code).forEach { m ->
                val start = m.range.first
                val end = m.range.last + 1
                when {
                    m.groups[1] != null -> addStyle(SpanStyle(color = palette.comment), start, end)
                    m.groups[2] != null -> {
                        val isJsonKey = isJson && code.drop(end).trimStart().startsWith(":")
                        val color = if (isJsonKey) palette.typeOrKey else palette.stringLit
                        addStyle(SpanStyle(color = color), start, end)
                    }
                    m.groups[3] != null -> addStyle(SpanStyle(color = palette.number), start, end)
                    m.groups[4] != null -> {
                        val word = m.value
                        when {
                            word.lowercase() in commonKeywords ->
                                addStyle(SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold), start, end)
                            word.first().isUpperCase() && word.any { it.isLowerCase() } ->
                                addStyle(SpanStyle(color = palette.typeOrKey), start, end)
                        }
                    }
                    m.groups[5] != null -> addStyle(
                        SpanStyle(color = palette.keyword, fontWeight = FontWeight.Bold),
                        start,
                        end
                    )
                }
            }
        }
    }
}
