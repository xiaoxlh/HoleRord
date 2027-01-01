package com.xiaoxlh.holerord

import com.xiaoxlh.holerord.data.remote.RichBlock
import com.xiaoxlh.holerord.data.remote.RichHtmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RichHtmlParserTest {

    @Test
    fun parsesRichBlocksAndStripsScriptsAndStyles() {
        val html = """
            <html>
              <head><style>body { color: red; }</style><script>alert(1)</script></head>
              <body>
                <h2>Hello &amp; Welcome</h2>
                <p>This is <b>bold</b> and <a href="https://example.com">a link</a>.</p>
                <blockquote>Quoted reply line</blockquote>
                <ul><li>First item</li><li>Second item</li></ul>
                <hr/>
              </body>
            </html>
        """.trimIndent()

        val parsed = RichHtmlParser.parse(html)

        assertFalse(parsed.plainText.contains("color: red"))
        assertFalse(parsed.plainText.contains("alert(1)"))
        assertTrue(parsed.blocks[0] is RichBlock.Heading)
        assertEquals("Hello & Welcome", (parsed.blocks[0] as RichBlock.Heading).text)
        assertTrue(parsed.blocks.any { it is RichBlock.Quote && it.text == "Quoted reply line" })
        assertEquals(2, parsed.blocks.count { it is RichBlock.BulletItem })
        assertTrue(parsed.blocks.last() is RichBlock.Divider)
        assertEquals(listOf("a link" to "https://example.com"), parsed.links)
    }

    @Test
    fun decodesNumericAndNamedEntities() {
        assertEquals("A & B © — €", RichHtmlParser.decodeEntities("A &amp; B &copy; &mdash; &#8364;"))
    }

    @Test
    fun stripsTruncatedHeadStyleAndCommentsInPeekBuffer() {
        val truncatedStyle = """
            <!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.0 Transitional//EN">
            <html><head><meta charset="utf-8"><style type="text/css">
              body { margin: 0; padding: 0; font-family: Arial; }
              .btn { background-color: #ff5757; border-radius: 8px;
        """.trimIndent()
        assertEquals("", RichHtmlParser.makeSnippetFromRaw(truncatedStyle, isHtml = true))

        val truncatedComment = """
            <div>Hello world<!--[if mso]><table role="presentation"><tr><td style="width:600px
        """.trimIndent()
        assertEquals("Hello world", RichHtmlParser.makeSnippetFromRaw(truncatedComment, isHtml = true))
    }

    @Test
    fun stripsNamespaceTagsDeclarationsAndQuotedAngleBrackets() {
        val html = """
            <?xml version="1.0" encoding="utf-8"?>
            <![if mso]><div>MSO only</div><![endif]>
            <o:p>Office</o:p> <v:rect fillcolor="#fff"><a title="a > b" href="https://example.com">View order</a></v:rect>
            <mj-section><td style="padding: 12px
        """.trimIndent()
        assertEquals("MSO only Office View order", RichHtmlParser.makeSnippetFromRaw(html, isHtml = true))
    }

    @Test
    fun handlesHtmlInPlainTextAndDoubleEncodedHtml() {
        val rawHtmlAsPlain = "<html><body><div>Your verification code is <b>482910</b></div></body></html>"
        assertEquals("Your verification code is 482910", RichHtmlParser.makeSnippetFromRaw(rawHtmlAsPlain, isHtml = false))

        val doubleEncoded = "&lt;div&gt;&lt;p&gt;Welcome back&lt;/p&gt;&lt;/div&gt;"
        assertEquals("Welcome back", RichHtmlParser.makeSnippetFromRaw(doubleEncoded, isHtml = false))
    }

    @Test
    fun stripsZeroWidthPreheaderPadding() {
        val html = "<div>Summary line&zwnj;&nbsp;&#847;&zwj;\u200B\u034F\uFEFF&#x200C; next part</div>"
        assertEquals("Summary line next part", RichHtmlParser.makeSnippetFromRaw(html, isHtml = true))
    }

    @Test
    fun sanitizesDirtyCachedSnippetsUsingLoadedBodyFallback() {
        val dirtyCached = "<style>body{margin:0;}</style><div>Old</div>"
        assertEquals(
            "Clean body preview",
            RichHtmlParser.sanitizeCachedSnippet(
                cachedSnippet = dirtyCached,
                htmlBody = "<html><body><p>Clean body preview</p></body></html>",
                textBody = ""
            )
        )
        assertEquals(
            "Old",
            RichHtmlParser.sanitizeCachedSnippet(cachedSnippet = dirtyCached)
        )
        assertEquals(
            "Actual plain text",
            RichHtmlParser.sanitizeCachedSnippet(
                cachedSnippet = "<!--[if gte mso 9]><xml>",
                htmlBody = "",
                textBody = "Actual plain text"
            )
        )
    }

    @Test
    fun cleansMidCssNoiseFromCachedSnippets() {
        val cssSnippet = "body { margin: 0; padding: 0; } .btn { color: #fff; }"
        assertTrue(RichHtmlParser.looksLikeCssNoise(cssSnippet))
        assertEquals(
            "真实正文",
            RichHtmlParser.sanitizeCachedSnippet(
                cachedSnippet = cssSnippet,
                htmlBody = "<html><body><p>真实正文</p></body></html>"
            )
        )
        assertEquals("", RichHtmlParser.sanitizeCachedSnippet(cachedSnippet = cssSnippet))
    }

    @Test
    fun preservesLegitimatePlainTextComparisonsAndGenerics() {
        val plain = "Use List<String> when count < 5 and ratio > 0.5"
        assertFalse(RichHtmlParser.looksLikeHtml(plain))
        assertEquals(plain, RichHtmlParser.makeSnippet(plain))
    }
}
