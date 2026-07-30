package asia.ownbangdream.yunoseek.ui.markdown

/**
 * Block-level Markdown element (maps to commonmark-java Node types).
 */
sealed class MdBlock {
    data class Paragraph(val inlines: List<MdInline>) : MdBlock()
    data class Heading(val level: Int, val inlines: List<MdInline>) : MdBlock()
    data class BulletList(val items: List<List<MdInline>>, val tight: Boolean) : MdBlock()
    data class OrderedList(val items: List<List<MdInline>>, val start: Int, val tight: Boolean) : MdBlock()
    data class Quote(val blocks: List<MdBlock>) : MdBlock()
    data class CodeBlock(val code: String, val language: String?) : MdBlock()
    data class Table(val headers: List<List<MdInline>>, val rows: List<List<List<MdInline>>>) : MdBlock()
    data class ThematicBreak(val inlines: List<MdInline> = emptyList()) : MdBlock()
    data class MathBlock(val latex: String) : MdBlock()
    data class HtmlBlock(val html: String) : MdBlock()
}

/**
 * Inline-level Markdown element.
 */
sealed class MdInline {
    data class Text(val text: String) : MdInline()
    data class Emphasis(val inlines: List<MdInline>) : MdInline()
    data class Strong(val inlines: List<MdInline>) : MdInline()
    data class Code(val code: String) : MdInline()
    data class Link(val url: String, val inlines: List<MdInline>) : MdInline()
    data class Image(val url: String, val alt: String) : MdInline()
    data class LineBreak(val hard: Boolean) : MdInline()
    data class MathInline(val latex: String) : MdInline()
    data class HtmlInline(val html: String) : MdInline()
}
