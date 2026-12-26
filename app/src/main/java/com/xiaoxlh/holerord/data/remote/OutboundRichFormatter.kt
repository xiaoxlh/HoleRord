package com.xiaoxlh.holerord.data.remote

/**
 * Pure-Kotlin watch-friendly Markdown -> HTML / plain-text converter for outbound rich mail.
 * Escapes all raw HTML first so user input can never break markup or inject unsafe tags.
 */
object OutboundRichFormatter {

    private val headingRegex = Regex("^(#{1,3})\\s+(.+)$")
    private val hrRegex = Regex("^(-{3,}|\\*{3,})$")
    private val bulletRegex = Regex("^[-*]\\s+(.+)$")
    private val quoteRegex = Regex("^>\\s?(.*)$")

    private val codeRegex = Regex("`([^`]+)`")
    private val linkRegex = Regex("\\[([^\\]]+)]\\(([^)\\s]+)\\)")
    private val boldRegex = Regex("\\*\\*(.+?)\\*\\*")
    private val underlineRegex = Regex("__(.+?)__")
    private val italicRegex = Regex("(?<!\\*)\\*(?!\\*)(.+?)(?<!\\*)\\*(?!\\*)")

    fun hasRichSyntax(text: String): Boolean {
        if (text.isBlank()) return false
        return boldRegex.containsMatchIn(text) ||
            underlineRegex.containsMatchIn(text) ||
            codeRegex.containsMatchIn(text) ||
            linkRegex.containsMatchIn(text) ||
            text.lineSequence().any { line ->
                val t = line.trim()
                headingRegex.matches(t) || bulletRegex.matches(t) || quoteRegex.matches(t) || hrRegex.matches(t)
            }
    }

    fun toHtml(markdown: String): String {
        val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val out = StringBuilder()
        out.append("<!DOCTYPE html><html><body style=\"font-family:sans-serif;line-height:1.5;\">")

        val paragraphLines = mutableListOf<String>()
        val bulletItems = mutableListOf<String>()
        val quoteLines = mutableListOf<String>()

        fun flushParagraph() {
            if (paragraphLines.isEmpty()) return
            out.append("<p>")
            out.append(paragraphLines.joinToString("<br/>") { formatInlineHtml(it) })
            out.append("</p>")
            paragraphLines.clear()
        }

        fun flushBullets() {
            if (bulletItems.isEmpty()) return
            out.append("<ul>")
            for (item in bulletItems) {
                out.append("<li>").append(formatInlineHtml(item)).append("</li>")
            }
            out.append("</ul>")
            bulletItems.clear()
        }

        fun flushQuotes() {
            if (quoteLines.isEmpty()) return
            out.append("<blockquote>")
            out.append(quoteLines.joinToString("<br/>") { formatInlineHtml(it) })
            out.append("</blockquote>")
            quoteLines.clear()
        }

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                flushParagraph()
                flushBullets()
                flushQuotes()
                continue
            }

            if (hrRegex.matches(trimmed)) {
                flushParagraph()
                flushBullets()
                flushQuotes()
                out.append("<hr/>")
                continue
            }

            val headingMatch = headingRegex.matchEntire(trimmed)
            if (headingMatch != null) {
                flushParagraph()
                flushBullets()
                flushQuotes()
                val level = headingMatch.groupValues[1].length.coerceIn(1, 3)
                val title = formatInlineHtml(headingMatch.groupValues[2].trim())
                out.append("<h$level>").append(title).append("</h$level>")
                continue
            }

            val bulletMatch = bulletRegex.matchEntire(trimmed)
            if (bulletMatch != null) {
                flushParagraph()
                flushQuotes()
                bulletItems += bulletMatch.groupValues[1].trim()
                continue
            }

            val quoteMatch = quoteRegex.matchEntire(trimmed)
            if (quoteMatch != null) {
                flushParagraph()
                flushBullets()
                quoteLines += quoteMatch.groupValues[1]
                continue
            }

            flushBullets()
            flushQuotes()
            paragraphLines += rawLine
        }

        flushParagraph()
        flushBullets()
        flushQuotes()
        out.append("</body></html>")
        return out.toString()
    }

    fun toPlainText(markdown: String): String {
        val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        return lines.joinToString("\n") { rawLine ->
            val trimmed = rawLine.trim()
            when {
                hrRegex.matches(trimmed) -> "--------"
                headingRegex.matches(trimmed) -> stripInlineMarkdown(headingRegex.matchEntire(trimmed)!!.groupValues[2].trim())
                bulletRegex.matches(trimmed) -> "• ${stripInlineMarkdown(bulletRegex.matchEntire(trimmed)!!.groupValues[1].trim())}"
                quoteRegex.matches(trimmed) -> "> ${stripInlineMarkdown(quoteRegex.matchEntire(trimmed)!!.groupValues[1])}"
                else -> stripInlineMarkdown(rawLine)
            }
        }
    }

    private fun stripInlineMarkdown(text: String): String {
        var result = linkRegex.replace(text) { m ->
            val label = m.groupValues[1]
            val url = m.groupValues[2]
            if (label.equals(url, ignoreCase = true)) url else "$label ($url)"
        }
        result = codeRegex.replace(result, "$1")
        result = boldRegex.replace(result, "$1")
        result = underlineRegex.replace(result, "$1")
        result = italicRegex.replace(result, "$1")
        return result
    }

    private fun formatInlineHtml(raw: String): String {
        // Protect inline code spans & links with tokens after escaping HTML
        val escaped = escapeHtml(raw)
        val placeholders = mutableListOf<String>()

        fun stash(html: String): String {
            val token = "\u0000TOK${placeholders.size}\u0000"
            placeholders += html
            return token
        }

        var working = codeRegex.replace(escaped) { m ->
            stash("<code>${m.groupValues[1]}</code>")
        }

        working = linkRegex.replace(working) { m ->
            val label = m.groupValues[1]
            val urlEscaped = m.groupValues[2]
            val urlRaw = unescapeForSchemeCheck(urlEscaped)
            if (isSafeHref(urlRaw)) {
                stash("<a href=\"$urlEscaped\">$label</a>")
            } else {
                "$label ($urlEscaped)"
            }
        }

        working = boldRegex.replace(working, "<strong>$1</strong>")
        working = underlineRegex.replace(working, "<u>$1</u>")
        working = italicRegex.replace(working, "<em>$1</em>")

        for (i in placeholders.indices) {
            working = working.replace("\u0000TOK$i\u0000", placeholders[i])
        }
        return working
    }

    private fun isSafeHref(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.startsWith("https://") || lower.startsWith("http://") || lower.startsWith("mailto:")
    }

    private fun escapeHtml(text: String): String = buildString(text.length + 16) {
        for (ch in text) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                else -> append(ch)
            }
        }
    }

    private fun unescapeForSchemeCheck(text: String): String = text
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
}
