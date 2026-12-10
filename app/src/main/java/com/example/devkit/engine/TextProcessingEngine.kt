package com.example.devkit.engine

data class TextStats(
    val characters: Int,
    val words: Int,
    val lines: Int,
    val utf8Bytes: Int
)

enum class CaseStyle(val label: String) {
    CAMEL("camelCase"),
    PASCAL("PascalCase"),
    SNAKE("snake_case"),
    KEBAB("kebab-case"),
    CONSTANT("CONSTANT_CASE"),
    TITLE("Title Case"),
    UPPER("UPPERCASE"),
    LOWER("lowercase")
}

enum class DiffLineType { CONTEXT, ADDED, REMOVED }

data class DiffLine(
    val type: DiffLineType,
    val leftLineNo: Int?,
    val rightLineNo: Int?,
    val content: String
)

object TextProcessingEngine {

    fun stats(text: String): TextStats {
        val trimmed = text.trim()
        val words = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
        val lines = if (text.isEmpty()) 0 else text.lines().size
        return TextStats(
            characters = text.length,
            words = words,
            lines = lines,
            utf8Bytes = text.toByteArray(Charsets.UTF_8).size
        )
    }

    fun convertCase(input: String, style: CaseStyle): String {
        if (input.isBlank()) return input
        return when (style) {
            CaseStyle.UPPER -> input.uppercase()
            CaseStyle.LOWER -> input.lowercase()
            CaseStyle.TITLE -> splitWords(input).joinToString(" ") { w ->
                w.lowercase().replaceFirstChar { it.uppercase() }
            }
            CaseStyle.CAMEL -> {
                val words = splitWords(input)
                if (words.isEmpty()) input
                else words.first().lowercase() + words.drop(1).joinToString("") { w ->
                    w.lowercase().replaceFirstChar { it.uppercase() }
                }
            }
            CaseStyle.PASCAL -> splitWords(input).joinToString("") { w ->
                w.lowercase().replaceFirstChar { it.uppercase() }
            }
            CaseStyle.SNAKE -> splitWords(input).joinToString("_") { it.lowercase() }
            CaseStyle.KEBAB -> splitWords(input).joinToString("-") { it.lowercase() }
            CaseStyle.CONSTANT -> splitWords(input).joinToString("_") { it.uppercase() }
        }
    }

    private fun splitWords(raw: String): List<String> {
        val spaced = raw
            .replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
            .replace(Regex("([A-Z]+)([A-Z][a-z])"), "$1 $2")
            .replace(Regex("[_\\-.]+"), " ")
        return spaced.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    }

    fun removeEmptyLines(input: String): String =
        input.lines().filter { it.isNotBlank() }.joinToString("\n")

    fun deduplicateLines(input: String): String =
        input.lines().distinct().joinToString("\n")

    fun sortLines(input: String, descending: Boolean = false): String {
        val sorted = input.lines().sorted()
        return (if (descending) sorted.reversed() else sorted).joinToString("\n")
    }

    fun trimLines(input: String): String =
        input.lines().joinToString("\n") { it.trim() }

    fun normalizeLf(input: String): String =
        input.replace("\r\n", "\n").replace("\r", "\n")

    fun extractEmails(input: String): List<String> =
        Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
            .findAll(input).map { it.value }.distinct().toList()

    fun extractUrls(input: String): List<String> =
        Regex("https?://[\\w.-]+(?::\\d+)?(?:/[\\w./?%&=-]*)?")
            .findAll(input).map { it.value }.distinct().toList()

    /**
     * Computes a bounded LCS unified line diff between two text inputs.
     */
    fun computeLineDiff(leftText: String, rightText: String, ignoreWhitespace: Boolean = false): List<DiffLine> {
        val a = normalizeLf(leftText).lines().take(400)
        val b = normalizeLf(rightText).lines().take(400)
        val n = a.size
        val m = b.size

        fun eq(x: String, y: String): Boolean =
            if (ignoreWhitespace) x.trim() == y.trim() else x == y

        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (eq(a[i], b[j])) dp[i + 1][j + 1] + 1
                else maxOf(dp[i + 1][j], dp[i][j + 1])
            }
        }

        val out = mutableListOf<DiffLine>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                eq(a[i], b[j]) -> {
                    out.add(DiffLine(DiffLineType.CONTEXT, i + 1, j + 1, a[i]))
                    i++; j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    out.add(DiffLine(DiffLineType.REMOVED, i + 1, null, a[i]))
                    i++
                }
                else -> {
                    out.add(DiffLine(DiffLineType.ADDED, null, j + 1, b[j]))
                    j++
                }
            }
        }
        while (i < n) {
            out.add(DiffLine(DiffLineType.REMOVED, i + 1, null, a[i++]))
        }
        while (j < m) {
            out.add(DiffLine(DiffLineType.ADDED, null, j + 1, b[j++]))
        }
        return out
    }
}
