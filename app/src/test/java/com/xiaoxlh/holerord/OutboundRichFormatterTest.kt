package com.xiaoxlh.holerord

import com.xiaoxlh.holerord.data.remote.OutboundRichFormatter
import com.xiaoxlh.holerord.data.remote.RichBlock
import com.xiaoxlh.holerord.data.remote.RichHtmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OutboundRichFormatterTest {

    @Test
    fun formatsBlocksAndInlineRichTextSafely() {
        val md = """
            # Weekly Update

            Hello **team** and *friends* with __focus__ and `code`!

            - First [HoleRord](https://github.com/xiaoxlh/HoleRord)
            - Second <script>alert(1)</script>

            > Watch-first design
            ---
        """.trimIndent()

        assertTrue(OutboundRichFormatter.hasRichSyntax(md))

        val html = OutboundRichFormatter.toHtml(md)
        assertTrue(html.contains("<h1>Weekly Update</h1>"))
        assertTrue(html.contains("<strong>team</strong>"))
        assertTrue(html.contains("<em>friends</em>"))
        assertTrue(html.contains("<u>focus</u>"))
        assertTrue(html.contains("<code>code</code>"))
        assertTrue(html.contains("<a href=\"https://github.com/xiaoxlh/HoleRord\">HoleRord</a>"))
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))
        assertFalse(html.contains("<script>"))
        assertTrue(html.contains("<blockquote>Watch-first design</blockquote>"))
        assertTrue(html.contains("<hr/>"))

        // Round-trip verify with our WebView-free HTML reader parser
        val parsed = RichHtmlParser.parse(html)
        assertTrue(parsed.blocks.any { it is RichBlock.Heading && it.text == "Weekly Update" })
        assertTrue(parsed.blocks.any { it is RichBlock.BulletItem })
        assertTrue(parsed.blocks.any { it is RichBlock.Quote })
        assertTrue(parsed.blocks.any { it is RichBlock.Divider })
        assertTrue(parsed.links.any { it.second == "https://github.com/xiaoxlh/HoleRord" })
    }

    @Test
    fun rejectsUnsafeJavascriptHrefAndStripsPlainText() {
        val md = "Click [bad](javascript:alert(1)) and **bold** [docs](https://example.com)"
        val html = OutboundRichFormatter.toHtml(md)
        assertFalse(html.contains("href=\"javascript:"))
        assertTrue(html.contains("href=\"https://example.com\""))

        val plain = OutboundRichFormatter.toPlainText(md)
        assertEquals("Click bad (javascript:alert(1)) and bold docs (https://example.com)", plain)
    }
}
