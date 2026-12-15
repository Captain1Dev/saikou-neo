package ani.saikou.neo.shared.legal

import ani.saikou.neo.shared.legal.LegalBlock.Heading
import ani.saikou.neo.shared.legal.LegalBlock.Item
import ani.saikou.neo.shared.legal.LegalBlock.Paragraph
import ani.saikou.neo.shared.legal.LegalBlock.Row
import kotlin.test.Test
import kotlin.test.assertEquals

class LegalDocumentTest {
    @Test
    fun headingsKeepTheirLevel() {
        assertEquals(
            listOf(Heading(1, "Privacy policy"), Heading(2, "What stays on your device")),
            legalBlocks("# Privacy policy\n\n## What stays on your device ##"),
        )
    }

    @Test
    fun wrappedLinesJoinBackIntoTheirParagraph() {
        assertEquals(
            listOf(Paragraph("Saikou Neo doesn't run servers of its own. The only data it collects is in reports."), Paragraph("Next.")),
            legalBlocks("Saikou Neo doesn't run servers of its own. The only data\nit collects is in reports.\n\nNext."),
        )
    }

    @Test
    fun listItemsGatherTheirWrappedLines() {
        assertEquals(
            listOf(Paragraph("You are responsible for:"), Item("What you install and its sources."), Item("Your use of it.")),
            legalBlocks("You are responsible for:\n\n- What you install\n  and its sources.\n* Your use of it."),
        )
    }

    @Test
    fun linksKeepTheirWordsAndMarksGo() {
        assertEquals(
            listOf(Paragraph("Licensed under GPL-3.0-only, in the legal/ assets. Really.")),
            legalBlocks("Licensed under [GPL-3.0-only](LICENSE), in the `legal/` assets. **Really.**"),
        )
    }

    @Test
    fun tablesBecomeRowsWithoutTheirRule() {
        assertEquals(
            listOf(
                Row(listOf("Library", "Authors", "Licence"), header = true),
                Row(listOf("OkHttp and Okio", "Square, Inc.", "Apache-2.0"), header = false),
                Paragraph("After."),
            ),
            legalBlocks(
                """
                | Library | Authors | Licence |
                | --- | :---: | --- |
                | OkHttp and Okio | Square, Inc. | [Apache-2.0](licenses/Apache-2.0.txt) |
                After.
                """.trimIndent(),
            ),
        )
    }

    @Test
    fun aSecondTableHasItsOwnHeader() {
        val rows = legalBlocks("| A |\n|---|\n| 1 |\n\n| B |\n|---|\n| 2 |").filterIsInstance<Row>()

        assertEquals(listOf(true, false, true, false), rows.map { it.header })
    }

    @Test
    fun plainTextReflowsByBlankLines() {
        val gpl =
            """
                                GNU GENERAL PUBLIC LICENSE
                                   Version 3, 29 June 2007

             Copyright (C) 2007 Free Software Foundation, Inc. <https://fsf.org/>
             Everyone is permitted to copy and distribute verbatim copies
            """.trimIndent()

        assertEquals(
            listOf(
                Paragraph("GNU GENERAL PUBLIC LICENSE Version 3, 29 June 2007"),
                Paragraph(
                    "Copyright (C) 2007 Free Software Foundation, Inc. <https://fsf.org/> " +
                        "Everyone is permitted to copy and distribute verbatim copies",
                ),
            ),
            legalBlocks(gpl),
        )
    }

    @Test
    fun anEmptyDocumentHasNoBlocks() {
        assertEquals(emptyList(), legalBlocks("\n  \n"))
    }

    @Test
    fun eachDocumentIsUnderLegal() {
        assertEquals("legal/THIRD_PARTY_NOTICES.md", LegalDocument.NOTICES.asset)
        assertEquals("legal/LICENSE", LegalDocument.LICENCE.asset)
    }
}
