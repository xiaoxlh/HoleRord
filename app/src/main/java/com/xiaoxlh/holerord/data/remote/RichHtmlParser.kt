package com.xiaoxlh.holerord.data.remote

/**
 * Pure-Kotlin WebView-free HTML mail parser.
 * Designed for Android smartwatches whose ROM strips out System WebView.
 * Produces structured rich blocks (headings, styled spans, quotes, bullets, links, dividers)
 * as well as clean plain text for snippets and low-complexity reading.
 */
data class RichSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val code: Boolean = false,
    val linkUrl: String? = null
)

sealed interface RichBlock {
    data class Heading(val level: Int, val text: String) : RichBlock
    data class Paragraph(val spans: List<RichSpan>) : RichBlock
    data class Quote(val text: String) : RichBlock
    data class BulletItem(val spans: List<RichSpan>) : RichBlock
    data object Divider : RichBlock
}

data class ParsedRichMail(
    val blocks: List<RichBlock>,
    val plainText: String,
    val links: List<Pair<String, String>> // (label, url)
)

object RichHtmlParser {

    private val commentRegex = Regex("<!--[\\s\\S]*?(?:-->|$)")
    private val conditionalMarkerRegex = Regex("<!\\[\\s*(?:if[^\\]]*|endif)\\s*\\]>", RegexOption.IGNORE_CASE)
    private val declarationRegex = Regex(
        "<!DOCTYPE[^>]*>|<\\?[\\s\\S]*?\\?>|<!\\[CDATA\\[[\\s\\S]*?\\]\\]>",
        RegexOption.IGNORE_CASE
    )
    private val stripInvisibleRegex = Regex(
        "<(head|style|script|title|noscript|svg|xml|object|iframe)(?:\\s[^>]*)?>[\\s\\S]*?(?:</\\1\\s*>|$)",
        RegexOption.IGNORE_CASE
    )
    private val tagRegex = Regex(
        "<(/?)([a-zA-Z][a-zA-Z0-9:_-]*)((?:\"[^\"]*\"|'[^']*'|[^>\"'])*)/?>",
        RegexOption.DOT_MATCHES_ALL
    )
    private val trailingTruncatedTagRegex = Regex("<[a-zA-Z/!?][^>]*$")
    private val hrefRegex = Regex("href\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))", RegexOption.IGNORE_CASE)
    private val numericDecEntity = Regex("&#(\\d+);")
    private val numericHexEntity = Regex("&#x([0-9a-fA-F]+);", RegexOption.IGNORE_CASE)
    private val zeroWidthRegex = Regex("[\\u200B-\\u200D\\u2060\\uFEFF\\u034F\\u00AD]+")
    private val multiSpaceRegex = Regex("[ \\t\\x0B\\f\\r]+")
    private val htmlHintRegex = Regex(
        "<!doctype\\s+html|<\\s*/?\\s*(?:html|head|body|style|script|meta|link|div|span|table|tbody|thead|tr|td|th|p|br|hr|img|font|center|section|article|header|footer|blockquote|ul|ol|li|h[1-6]|o:p|v:[a-z]+|w:[a-z]+)(?:[\\s/>]|$)|<\\s*a\\s+[^>]*href\\s*=|<!--",
        RegexOption.IGNORE_CASE
    )
    private val dirtyEntityRegex = Regex("&(?:nbsp|zwnj|zwj|shy|lt|gt|quot|amp|#847|#160|#x200c|#x200b|#x034f);", RegexOption.IGNORE_CASE)
    private val cssBlockRegex = Regex(
        "@media[^{]+\\{[\\s\\S]*?(?:\\}\\s*\\}|$)|(?:^|[\\s;}])[.#@a-zA-Z0-9_*,\\s>+~:-]{1,80}\\{[^}]*:[^}]*(?:\\}|$)"
    )

    fun looksLikeCssNoise(text: String): Boolean =
        text.contains('{') && cssBlockRegex.containsMatchIn(text)

    fun looksLikeHtml(text: String): Boolean {
        if (text.isBlank()) return false
        if (htmlHintRegex.containsMatchIn(text)) return true
        return tagRegex.findAll(text).take(2).count() >= 2
    }

    fun parse(html: String): ParsedRichMail {
        if (html.isBlank()) {
            return ParsedRichMail(emptyList(), "", emptyList())
        }

        val cleaned = html
            .replace(commentRegex, "")
            .replace(conditionalMarkerRegex, "")
            .replace(declarationRegex, "")
            .replace(stripInvisibleRegex, "")
            .replace(trailingTruncatedTagRegex, "")

        val blocks = mutableListOf<RichBlock>()
        val links = linkedMapOf<String, String>() // url -> label

        var boldDepth = 0
        var italicDepth = 0
        var underlineDepth = 0
        var codeDepth = 0
        var quoteDepth = 0
        var headingLevel = 0
        var inListItem = false
        val linkStack = ArrayDeque<String>()

        var currentSpans = mutableListOf<RichSpan>()

        fun flushCurrentBlock() {
            val normalized = normalizeSpans(currentSpans)
            currentSpans = mutableListOf()
            if (normalized.isEmpty()) return

            val mergedText = normalized.joinToString("") { it.text }.trim()
            if (mergedText.isEmpty()) return

            when {
                headingLevel > 0 -> blocks += RichBlock.Heading(headingLevel, mergedText)
                quoteDepth > 0 -> blocks += RichBlock.Quote(mergedText)
                inListItem -> blocks += RichBlock.BulletItem(normalized)
                else -> blocks += RichBlock.Paragraph(normalized)
            }
        }

        fun appendText(raw: String) {
            val decoded = decodeEntities(raw).replace(zeroWidthRegex, "")
            val collapsed = if (codeDepth > 0) decoded else decoded.replace('\n', ' ').replace(multiSpaceRegex, " ")
            if (collapsed.isEmpty()) return
            if (currentSpans.isEmpty() && collapsed.isBlank()) return
            val href = linkStack.lastOrNull()
            if (href != null && collapsed.isNotBlank()) {
                links.putIfAbsent(href, collapsed.trim())
            }
            currentSpans += RichSpan(
                text = collapsed,
                bold = boldDepth > 0,
                italic = italicDepth > 0,
                underline = underlineDepth > 0,
                code = codeDepth > 0,
                linkUrl = href
            )
        }

        var cursor = 0
        for (match in tagRegex.findAll(cleaned)) {
            if (match.range.first > cursor) {
                appendText(cleaned.substring(cursor, match.range.first))
            }
            cursor = match.range.last + 1

            val isClosing = match.groupValues[1] == "/"
            val tag = match.groupValues[2].lowercase()
            val attrs = match.groupValues[3]

            when (tag) {
                "br" -> {
                    if (currentSpans.isNotEmpty()) {
                        currentSpans += RichSpan("\n")
                    }
                }
                "hr" -> {
                    flushCurrentBlock()
                    if (blocks.lastOrNull() !is RichBlock.Divider) {
                        blocks += RichBlock.Divider
                    }
                }
                "p", "div", "section", "article", "header", "footer", "tr", "table" -> {
                    flushCurrentBlock()
                }
                "h1", "h2", "h3", "h4", "h5", "h6" -> {
                    flushCurrentBlock()
                    headingLevel = if (isClosing) 0 else tag.substring(1).toIntOrNull() ?: 2
                }
                "blockquote" -> {
                    flushCurrentBlock()
                    if (isClosing) quoteDepth = (quoteDepth - 1).coerceAtLeast(0) else quoteDepth++
                }
                "li" -> {
                    flushCurrentBlock()
                    inListItem = !isClosing
                }
                "ul", "ol" -> {
                    flushCurrentBlock()
                    if (isClosing) inListItem = false
                }
                "b", "strong" -> {
                    if (isClosing) boldDepth = (boldDepth - 1).coerceAtLeast(0) else boldDepth++
                }
                "i", "em" -> {
                    if (isClosing) italicDepth = (italicDepth - 1).coerceAtLeast(0) else italicDepth++
                }
                "u" -> {
                    if (isClosing) underlineDepth = (underlineDepth - 1).coerceAtLeast(0) else underlineDepth++
                }
                "code", "pre" -> {
                    if (tag == "pre") flushCurrentBlock()
                    if (isClosing) codeDepth = (codeDepth - 1).coerceAtLeast(0) else codeDepth++
                }
                "a" -> {
                    if (isClosing) {
                        if (linkStack.isNotEmpty()) linkStack.removeLast()
                    } else {
                        val url = extractHref(attrs)
                        if (url != null) linkStack.addLast(url)
                    }
                }
                "td", "th" -> {
                    if (isClosing && currentSpans.isNotEmpty()) {
                        currentSpans += RichSpan("  ")
                    }
                }
            }
        }

        if (cursor < cleaned.length) {
            appendText(cleaned.substring(cursor))
        }
        flushCurrentBlock()

        val plain = buildPlainText(blocks)
        val linkList = links.entries.map { (url, label) -> label to url }
        return ParsedRichMail(blocks = blocks, plainText = plain, links = linkList)
    }

    fun toPlainText(html: String): String = parse(html).plainText

    fun makeSnippetFromRaw(raw: String, isHtml: Boolean = false, maxChars: Int = 140): String {
        if (raw.isBlank()) return ""
        val treatAsHtml = isHtml || looksLikeHtml(raw)
        var candidate = if (treatAsHtml) {
            toPlainText(raw)
        } else {
            val decoded = if (raw.contains('&')) decodeEntities(raw) else raw
            if (looksLikeHtml(decoded)) toPlainText(decoded) else decoded
        }

        if (looksLikeHtml(candidate) || candidate.contains("<!--")) {
            candidate = candidate
                .replace(commentRegex, "")
                .replace(conditionalMarkerRegex, "")
                .replace(declarationRegex, "")
                .replace(stripInvisibleRegex, "")
                .replace(tagRegex, " ")
                .replace(trailingTruncatedTagRegex, "")
            candidate = decodeEntities(candidate)
        }

        val compact = candidate
            .replace(zeroWidthRegex, "")
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (compact.length <= maxChars) compact else compact.take(maxChars - 1).trimEnd() + "…"
    }

    fun makeSnippet(text: String, maxChars: Int = 140): String =
        makeSnippetFromRaw(text, isHtml = false, maxChars = maxChars)

    fun sanitizeCachedSnippet(
        cachedSnippet: String,
        htmlBody: String = "",
        textBody: String = "",
        maxChars: Int = 140
    ): String {
        val isDirty = cachedSnippet.isBlank() ||
            looksLikeHtml(cachedSnippet) ||
            looksLikeCssNoise(cachedSnippet) ||
            cachedSnippet.contains("<!--") ||
            dirtyEntityRegex.containsMatchIn(cachedSnippet) ||
            trailingTruncatedTagRegex.containsMatchIn(cachedSnippet)

        if (!isDirty) {
            return cachedSnippet
                .replace(zeroWidthRegex, "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        val fromText = if (textBody.isNotBlank()) {
            makeSnippetFromRaw(textBody, isHtml = false, maxChars = maxChars)
        } else ""
        if (fromText.isNotBlank()) return fromText

        val fromHtml = if (htmlBody.isNotBlank()) {
            makeSnippetFromRaw(htmlBody, isHtml = true, maxChars = maxChars)
        } else ""
        if (fromHtml.isNotBlank()) return fromHtml

        val cleanedFallback = if (looksLikeCssNoise(cachedSnippet)) {
            cachedSnippet.replace(cssBlockRegex, " ")
        } else cachedSnippet
        return makeSnippetFromRaw(cleanedFallback, isHtml = true, maxChars = maxChars)
    }

    private fun extractHref(attrs: String): String? {
        val m = hrefRegex.find(attrs) ?: return null
        val raw = m.groupValues[1].ifEmpty { m.groupValues[2].ifEmpty { m.groupValues[3] } }.trim()
        val decoded = decodeEntities(raw)
        return if (decoded.startsWith("http://", true) ||
            decoded.startsWith("https://", true) ||
            decoded.startsWith("mailto:", true)
        ) decoded else null
    }

    private fun normalizeSpans(raw: List<RichSpan>): List<RichSpan> {
        val merged = mutableListOf<RichSpan>()
        for (span in raw) {
            val prev = merged.lastOrNull()
            if (prev != null &&
                prev.bold == span.bold &&
                prev.italic == span.italic &&
                prev.underline == span.underline &&
                prev.code == span.code &&
                prev.linkUrl == span.linkUrl
            ) {
                merged[merged.lastIndex] = prev.copy(text = prev.text + span.text)
            } else {
                merged += span
            }
        }
        // Trim leading/trailing whitespace on the edge spans
        while (merged.isNotEmpty() && merged.first().text.isBlank()) merged.removeAt(0)
        while (merged.isNotEmpty() && merged.last().text.isBlank()) merged.removeAt(merged.lastIndex)
        if (merged.isNotEmpty()) {
            merged[0] = merged[0].copy(text = merged[0].text.trimStart())
            val last = merged.lastIndex
            merged[last] = merged[last].copy(text = merged[last].text.trimEnd())
        }
        return merged.filter { it.text.isNotEmpty() }
    }

    private fun buildPlainText(blocks: List<RichBlock>): String = buildString {
        blocks.forEachIndexed { idx, block ->
            if (idx > 0) append("\n\n")
            when (block) {
                is RichBlock.Heading -> append(block.text)
                is RichBlock.Paragraph -> append(block.spans.joinToString("") { it.text })
                is RichBlock.Quote -> append("> ").append(block.text.replace("\n", "\n> "))
                is RichBlock.BulletItem -> append("• ").append(block.spans.joinToString("") { it.text })
                RichBlock.Divider -> append("────────")
            }
        }
    }.trim()

    fun decodeEntities(input: String): String {
        if (!input.contains('&')) return input
        var out = input
            .replace("&nbsp;", " ")
            .replace("&zwnj;", "")
            .replace("&zwj;", "")
            .replace("&shy;", "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&hellip;", "…")
            .replace("&copy;", "©")
            .replace("&reg;", "®")
            .replace("&trade;", "™")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&lsquo;", "‘")
            .replace("&rsquo;", "’")
            .replace("&ldquo;", "“")
            .replace("&rdquo;", "”")
            .replace("&bull;", "•")

        out = numericDecEntity.replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull()
            when {
                code == null || !Character.isValidCodePoint(code) -> m.value
                code == 160 -> " "
                code == 847 || code == 173 || code == 8203 || code == 8204 || code == 8205 || code == 8288 || code == 65279 -> ""
                else -> String(Character.toChars(code))
            }
        }
        out = numericHexEntity.replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            when {
                code == null || !Character.isValidCodePoint(code) -> m.value
                code == 0xA0 -> " "
                code == 0x034F || code == 0xAD || code in 0x200B..0x200D || code == 0x2060 || code == 0xFEFF -> ""
                else -> String(Character.toChars(code))
            }
        }
        return out.replace(zeroWidthRegex, "")
    }
}
