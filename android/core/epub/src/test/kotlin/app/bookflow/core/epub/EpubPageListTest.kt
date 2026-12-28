package app.bookflow.core.epub

import app.bookflow.core.model.PageListEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class EpubPageListTest {

    @Test
    fun parsesEpub3NavPageListWithEpubTypeAttribute() {
        val navXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
              <body>
                <nav epub:type="toc">
                  <ol><li><a href="ch1.xhtml">Chapter 1</a></li></ol>
                </nav>
                <nav epub:type="page-list">
                  <ol>
                    <li><a href="ch1.xhtml#pg1">1</a></li>
                    <li><a href="ch1.xhtml#pg2">2</a></li>
                    <li><a href="sub/ch2.xhtml#pg3">iii</a></li>
                  </ol>
                </nav>
              </body>
            </html>
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        val parsed = EpubStreamingParser.parseNavPageList(navXml, "OEBPS")
        assertEquals(
            listOf(
                PageListEntry("1", "OEBPS/ch1.xhtml#pg1"),
                PageListEntry("2", "OEBPS/ch1.xhtml#pg2"),
                PageListEntry("iii", "OEBPS/sub/ch2.xhtml#pg3")
            ),
            parsed
        )
    }

    @Test
    fun parsesEpub3NavPageListWithRoleDocPagelist() {
        val navXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <html xmlns="http://www.w3.org/1999/xhtml">
              <body>
                <nav role="doc-pagelist">
                  <ol>
                    <li><a href="text/p1.xhtml#page_10">10</a></li>
                  </ol>
                </nav>
              </body>
            </html>
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        val parsed = EpubStreamingParser.parseNavPageList(navXml, "")
        assertEquals(listOf(PageListEntry("10", "text/p1.xhtml#page_10")), parsed)
    }

    @Test
    fun parsesEpub2NcxPageListAndFallsBackToValueAttribute() {
        val ncxXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
              <pageList>
                <pageTarget id="p1" type="normal" value="1">
                  <navLabel><text>1</text></navLabel>
                  <content src="ch1.xhtml#p1"/>
                </pageTarget>
                <pageTarget id="p2" type="normal" value="2">
                  <navLabel><text></text></navLabel>
                  <content src="ch2.xhtml#p2"/>
                </pageTarget>
              </pageList>
            </ncx>
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        val parsed = EpubStreamingParser.parseNcxPageList(ncxXml, "OPS")
        assertEquals(
            listOf(
                PageListEntry("1", "OPS/ch1.xhtml#p1"),
                PageListEntry("2", "OPS/ch2.xhtml#p2")
            ),
            parsed
        )
    }

    @Test
    fun returnsEmptyListWhenNoPageListPresent() {
        val navXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
              <body>
                <nav epub:type="toc">
                  <ol><li><a href="ch1.xhtml">Only TOC</a></li></ol>
                </nav>
              </body>
            </html>
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        assertTrue(EpubStreamingParser.parseNavPageList(navXml, "OEBPS").isEmpty())
    }
}
