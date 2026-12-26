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
}
