package asia.ownbangdream.yunoseek.ui.markdown

import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableBody
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.node.ThematicBreak
import org.commonmark.parser.Parser

/**
 * Parses a Markdown string into a list of [MdBlock] using commonmark-java with the GFM tables
 * extension. LaTeX math (`$...$` inline and `$$...$$` block) is extracted before parsing and
 * re-introduced as [MdInline.MathInline] / [MdBlock.MathBlock].
 */
class MarkdownParser {

    private val parser: Parser = Parser.builder()
        .extensions(listOf(TablesExtension.create()))
        .build()

    private val blockMathRegex = Regex("(?s)\\$\\$(.+?)\\$\\$")
    private val inlineMathRegex = Regex("(?<![\\$\\d])\\$([^$\\n]+?)\\\$(?!\\$)")
    private val mathBlockPlaceholderRegex = Regex("@@MATHBLOCK\\{(\\d+)\\}@@")
    private val mathInlinePlaceholderRegex = Regex("@@MATH\\{(\\d+)\\}@@")

    fun parse(markdown: String): List<MdBlock> {
        val repaired = repairUnclosedFences(markdown)
        val math = preprocessMath(repaired)
        val document = parser.parse(math.text)
        return convertBlocks(document, math)
    }

    // ---------------------------------------------------------------------
    // Pre-processing
    // ---------------------------------------------------------------------

    private data class MathState(val text: String, val blockMath: List<String>, val inlineMath: List<String>)

    private fun preprocessMath(markdown: String): MathState {
        val blockMath = mutableListOf<String>()
        val inlineMath = mutableListOf<String>()

        // Block math first so the inline regex never touches $$...$$.
        var text = blockMathRegex.replace(markdown) { mr ->
            val idx = blockMath.size
            blockMath.add(mr.groupValues[1])
            "\n\n@@MATHBLOCK{$idx}@@\n\n"
        }

        text = inlineMathRegex.replace(text) { mr ->
            val idx = inlineMath.size
            inlineMath.add(mr.groupValues[1])
            "@@MATH{$idx}@@"
        }

        return MathState(text, blockMath, inlineMath)
    }

    /**
     * Appends a closing fence when the input ends inside an open fenced code block so commonmark
     * always produces a [FencedCodeBlock] for the trailing content.
     */
    private fun repairUnclosedFences(markdown: String): String {
        val lines = markdown.split("\n")
        var fenceChar: Char? = null
        var fenceLength = 0
        for (line in lines) {
            val trimmed = line.trimStart()
            if (fenceChar == null) {
                val open = Regex("^(`{3,}|~{3,})").find(trimmed)
                if (open != null) {
                    fenceChar = open.value[0]
                    fenceLength = open.value.length
                }
            } else {
                val close = Regex("^(" + fenceChar + "+)\\s*$").find(trimmed)
                if (close != null && close.groupValues[1].length >= fenceLength) {
                    fenceChar = null
                    fenceLength = 0
                }
            }
        }
        return if (fenceChar != null) {
            markdown + "\n" + fenceChar.toString().repeat(fenceLength) + "\n"
        } else {
            markdown
        }
    }

    // ---------------------------------------------------------------------
    // Block conversion
    // ---------------------------------------------------------------------

    private fun convertBlocks(node: Node, math: MathState): List<MdBlock> {
        val blocks = mutableListOf<MdBlock>()
        var child = node.firstChild
        while (child != null) {
            convertBlock(child, math)?.let { blocks.add(it) }
            child = child.next
        }
        return blocks
    }

    private fun convertBlock(node: Node, math: MathState): MdBlock? {
        return when (node) {
            is Paragraph -> {
                val text = collectText(node)
                val placeholder = mathBlockPlaceholderRegex.find(text)
                if (placeholder != null && text == placeholder.value) {
                    val idx = placeholder.groupValues[1].toInt()
                    MdBlock.MathBlock(math.blockMath[idx])
                } else {
                    MdBlock.Paragraph(convertInlines(node, math))
                }
            }
            is Heading -> MdBlock.Heading(node.level, convertInlines(node, math))
            is BulletList -> MdBlock.BulletList(convertListItems(node, math), node.isTight)
            is OrderedList -> MdBlock.OrderedList(convertListItems(node, math), node.startNumber, node.isTight)
            is BlockQuote -> MdBlock.Quote(convertBlocks(node, math))
            is FencedCodeBlock -> MdBlock.CodeBlock(
                code = node.literal,
                language = node.info.trim().takeIf { it.isNotEmpty() }
            )
            is IndentedCodeBlock -> MdBlock.CodeBlock(node.literal, null)
            is ThematicBreak -> MdBlock.ThematicBreak()
            is HtmlBlock -> MdBlock.HtmlBlock(node.literal)
            is TableBlock -> convertTable(node, math)
            else -> null
        }
    }

    private fun convertListItems(listNode: Node, math: MathState): List<List<MdInline>> {
        val items = mutableListOf<List<MdInline>>()
        var child = listNode.firstChild
        while (child != null) {
            if (child is ListItem) {
                items.add(convertItemInlines(child, math))
            }
            child = child.next
        }
        return items
    }

    private fun convertItemInlines(item: ListItem, math: MathState): List<MdInline> {
        val inlines = mutableListOf<MdInline>()
        var child = item.firstChild
        while (child != null) {
            if (child is Paragraph) {
                inlines.addAll(convertInlines(child, math))
            }
            child = child.next
        }
        return mergeAdjacentText(inlines)
    }

    private fun convertTable(node: TableBlock, math: MathState): MdBlock.Table {
        val headers = mutableListOf<List<MdInline>>()
        val rows = mutableListOf<List<List<MdInline>>>()
        var child = node.firstChild
        while (child != null) {
            when (child) {
                is TableHead -> {
                    var row = child.firstChild
                    while (row != null) {
                        if (row is TableRow) headers.addAll(convertRow(row, math))
                        row = row.next
                    }
                }
                is TableBody -> {
                    var row = child.firstChild
                    while (row != null) {
                        if (row is TableRow) rows.add(convertRow(row, math))
                        row = row.next
                    }
                }
            }
            child = child.next
        }
        return MdBlock.Table(headers, rows)
    }

    private fun convertRow(row: TableRow, math: MathState): List<List<MdInline>> {
        val cells = mutableListOf<List<MdInline>>()
        var cell = row.firstChild
        while (cell != null) {
            if (cell is TableCell) {
                cells.add(convertInlines(cell, math))
            }
            cell = cell.next
        }
        return cells
    }

    // ---------------------------------------------------------------------
    // Inline conversion
    // ---------------------------------------------------------------------

    private fun convertInlines(node: Node, math: MathState): List<MdInline> {
        val inlines = mutableListOf<MdInline>()
        var child = node.firstChild
        while (child != null) {
            inlines.addAll(convertInline(child, math))
            child = child.next
        }
        return mergeAdjacentText(inlines)
    }

    private fun convertInline(node: Node, math: MathState): List<MdInline> {
        return when (node) {
            is Text -> splitMathPlaceholders(node.literal, math)
            is Emphasis -> listOf(MdInline.Emphasis(convertInlines(node, math)))
            is StrongEmphasis -> listOf(MdInline.Strong(convertInlines(node, math)))
            is Code -> listOf(MdInline.Code(node.literal))
            is Link -> listOf(MdInline.Link(node.destination, convertInlines(node, math)))
            is Image -> listOf(MdInline.Image(node.destination, collectText(node)))
            is HardLineBreak -> listOf(MdInline.LineBreak(true))
            is SoftLineBreak -> listOf(MdInline.LineBreak(false))
            is HtmlInline -> listOf(MdInline.HtmlInline(node.literal))
            else -> emptyList()
        }
    }

    /**
     * Splits a Text literal on `@@MATH{n}@@` placeholders, emitting [MdInline.Text] for the
     * surrounding text and [MdInline.MathInline] for each placeholder.
     */
    private fun splitMathPlaceholders(literal: String, math: MathState): List<MdInline> {
        val result = mutableListOf<MdInline>()
        var lastEnd = 0
        var match = mathInlinePlaceholderRegex.find(literal)
        while (match != null) {
            if (match.range.first > lastEnd) {
                result.add(MdInline.Text(literal.substring(lastEnd, match.range.first)))
            }
            val idx = match.groupValues[1].toInt()
            result.add(MdInline.MathInline(math.inlineMath[idx]))
            lastEnd = match.range.last + 1
            match = match.next()
        }
        if (lastEnd < literal.length) {
            result.add(MdInline.Text(literal.substring(lastEnd)))
        }
        return result
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** Concatenates the literal text content of [node] and its descendants. */
    private fun collectText(node: Node): String {
        val sb = StringBuilder()
        var child = node.firstChild
        while (child != null) {
            when (child) {
                is Text -> sb.append(child.literal)
                is Code -> sb.append(child.literal)
                else -> sb.append(collectText(child))
            }
            child = child.next
        }
        return sb.toString()
    }

    private fun mergeAdjacentText(inlines: List<MdInline>): List<MdInline> {
        val result = mutableListOf<MdInline>()
        for (inline in inlines) {
            if (inline is MdInline.Text && result.isNotEmpty() && result.last() is MdInline.Text) {
                val last = result.removeAt(result.size - 1) as MdInline.Text
                result.add(MdInline.Text(last.text + inline.text))
            } else {
                result.add(inline)
            }
        }
        return result
    }
}
