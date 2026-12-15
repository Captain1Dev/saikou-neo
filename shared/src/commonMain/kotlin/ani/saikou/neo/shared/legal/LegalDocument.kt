package ani.saikou.neo.shared.legal

/**
 * The documents every APK carries in its assets under `legal/` (see the `collectLegalFiles` task), by [file] name: the
 * privacy policy, the disclaimer and terms, the third-party notices and the app's own licence.
 */
public enum class LegalDocument(
    public val file: String,
) {
    PRIVACY("PRIVACY.md"),
    DISCLAIMER("DISCLAIMER.md"),
    NOTICES("THIRD_PARTY_NOTICES.md"),
    LICENCE("LICENSE"),
    ;

    /** Where it is in the APK's assets. */
    public val asset: String get() = "legal/$file"
}

/** One part of a document as a screen shows it, its text plain, with no Markdown left in it. */
public sealed interface LegalBlock {
    /** A heading, [level] 1 for the document's title, 2 and on under it. */
    public data class Heading(
        val level: Int,
        val text: String,
    ) : LegalBlock

    public data class Paragraph(
        val text: String,
    ) : LegalBlock

    /** A list item. */
    public data class Item(
        val text: String,
    ) : LegalBlock

    /** A row of a table, its [cells] in order. The table's first row is its [header]. */
    public data class Row(
        val cells: List<String>,
        val header: Boolean,
    ) : LegalBlock
}

private val HEADING = Regex("""^(#{1,6})\s+(.*?)\s*#*\s*$""")
private val ITEM = Regex("""^\s{0,3}(?:[-*+]|\d+[.)])\s+(.*)$""")
private val TABLE_RULE = Regex("""^\s*\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)*\|?\s*$""")
private val LINK = Regex("""!?\[([^\]]*)]\([^)]*\)""")
private val EMPHASIS = Regex("""\*\*|__|`""")
private val SPACES = Regex("""\s+""")

/**
 * [text], a Markdown document or a plain one such as the GPL, as the blocks a screen shows. Lines wrapped by hand join
 * back into their paragraph or list item, links keep only their text, and bold and code marks go. Blank lines end a
 * paragraph; a heading, list item or table row ends one too.
 */
public fun legalBlocks(text: String): List<LegalBlock> {
    val blocks = mutableListOf<LegalBlock>()
    val open = StringBuilder()
    // Whether the text being gathered is a list item rather than a paragraph.
    var inItem = false
    var tableRows = 0

    fun close() {
        if (open.isNotEmpty()) {
            val joined = plain(open.toString())
            if (joined.isNotEmpty()) blocks += if (inItem) LegalBlock.Item(joined) else LegalBlock.Paragraph(joined)
        }
        open.clear()
        inItem = false
    }

    for (line in text.lines()) {
        val heading = HEADING.matchEntire(line)
        val item = ITEM.matchEntire(line)
        val tableLine = line.trimStart().startsWith("|")
        if (!tableLine) tableRows = 0
        when {
            line.isBlank() -> {
                close()
            }

            heading != null -> {
                close()
                blocks += LegalBlock.Heading(heading.groupValues[1].length, plain(heading.groupValues[2]))
            }

            tableLine -> {
                close()
                if (!TABLE_RULE.matches(line)) {
                    val cells = line.trim().removePrefix("|").removeSuffix("|").split("|").map(::plain)
                    blocks += LegalBlock.Row(cells, header = tableRows == 0)
                }
                tableRows++
            }

            item != null -> {
                close()
                inItem = true
                open.append(item.groupValues[1])
            }

            else -> {
                if (open.isNotEmpty()) open.append(' ')
                open.append(line.trim())
            }
        }
    }
    close()
    return blocks
}

// [text] with its links down to their words, no bold or code marks, and single spaces.
private fun plain(text: String): String =
    text
        .replace(LINK) { it.groupValues[1] }
        .replace(EMPHASIS, "")
        .replace(SPACES, " ")
        .trim()
