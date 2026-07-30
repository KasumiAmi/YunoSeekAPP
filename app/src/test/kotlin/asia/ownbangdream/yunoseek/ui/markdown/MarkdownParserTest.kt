// app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/markdown/MarkdownParserTest.kt
package asia.ownbangdream.yunoseek.ui.markdown

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class MarkdownParserTest {

    private lateinit var parser: MarkdownParser

    @BeforeEach
    fun setUp() {
        parser = MarkdownParser()
    }

    @Test
    fun `parses plain paragraph`() {
        val blocks = parser.parse("Hello world")
        assertThat(blocks).hasSize(1)
        assertThat(blocks[0]).isInstanceOf(MdBlock.Paragraph::class.java)
        val para = blocks[0] as MdBlock.Paragraph
        assertThat(para.inlines).hasSize(1)
        assertThat(para.inlines[0]).isEqualTo(MdInline.Text("Hello world"))
    }

    @Test
    fun `parses heading`() {
        val blocks = parser.parse("## Title")
        assertThat(blocks).hasSize(1)
        val heading = blocks[0] as MdBlock.Heading
        assertThat(heading.level).isEqualTo(2)
        assertThat(heading.inlines).containsExactly(MdInline.Text("Title"))
    }

    @Test
    fun `parses bullet list`() {
        val blocks = parser.parse("- item 1\n- item 2\n- item 3")
        val list = blocks[0] as MdBlock.BulletList
        assertThat(list.items).hasSize(3)
        assertThat(list.items[0]).containsExactly(MdInline.Text("item 1"))
        assertThat(list.items[1]).containsExactly(MdInline.Text("item 2"))
        assertThat(list.items[2]).containsExactly(MdInline.Text("item 3"))
    }

    @Test
    fun `parses ordered list`() {
        val blocks = parser.parse("1. first\n2. second")
        val list = blocks[0] as MdBlock.OrderedList
        assertThat(list.start).isEqualTo(1)
        assertThat(list.items).hasSize(2)
        assertThat(list.items[0]).containsExactly(MdInline.Text("first"))
        assertThat(list.items[1]).containsExactly(MdInline.Text("second"))
    }

    @Test
    fun `parses block quote`() {
        val blocks = parser.parse("> quoted text")
        val quote = blocks[0] as MdBlock.Quote
        assertThat(quote.blocks).hasSize(1)
        assertThat(quote.blocks[0]).isInstanceOf(MdBlock.Paragraph::class.java)
    }

    @Test
    fun `parses fenced code block with language`() {
        val blocks = parser.parse("```kotlin\nval x = 1\n```")
        val code = blocks[0] as MdBlock.CodeBlock
        assertThat(code.language).isEqualTo("kotlin")
        assertThat(code.code).contains("val x = 1")
    }

    @Test
    fun `parses fenced code block without language`() {
        val blocks = parser.parse("```\nplain code\n```")
        val code = blocks[0] as MdBlock.CodeBlock
        assertThat(code.language).isNull()
        assertThat(code.code).contains("plain code")
    }

    @Test
    fun `parses inline code`() {
        val blocks = parser.parse("Use `println` function")
        val para = blocks[0] as MdBlock.Paragraph
        assertThat(para.inlines).hasSize(3)
        assertThat(para.inlines[0]).isEqualTo(MdInline.Text("Use "))
        assertThat(para.inlines[1]).isEqualTo(MdInline.Code("println"))
        assertThat(para.inlines[2]).isEqualTo(MdInline.Text(" function"))
    }

    @Test
    fun `parses bold and italic`() {
        val blocks = parser.parse("**bold** and *italic*")
        val para = blocks[0] as MdBlock.Paragraph
        assertThat(para.inlines).hasSize(3)
        assertThat(para.inlines[0]).isInstanceOf(MdInline.Strong::class.java)
        assertThat(para.inlines[1]).isEqualTo(MdInline.Text(" and "))
        assertThat(para.inlines[2]).isInstanceOf(MdInline.Emphasis::class.java)
    }

    @Test
    fun `parses link`() {
        val blocks = parser.parse("[Google](https://google.com)")
        val para = blocks[0] as MdBlock.Paragraph
        assertThat(para.inlines).hasSize(1)
        val link = para.inlines[0] as MdInline.Link
        assertThat(link.url).isEqualTo("https://google.com")
    }

    @Test
    fun `parses thematic break`() {
        val blocks = parser.parse("---\n\ntext after")
        assertThat(blocks).hasSize(2)
        assertThat(blocks[0]).isInstanceOf(MdBlock.ThematicBreak::class.java)
        assertThat(blocks[1]).isInstanceOf(MdBlock.Paragraph::class.java)
    }

    @Test
    fun `extracts inline math`() {
        val blocks = parser.parse("Formula: \$E=mc^2\$ end")
        val para = blocks[0] as MdBlock.Paragraph
        assertThat(para.inlines).anyMatch { it is MdInline.MathInline }
        val math = para.inlines.filterIsInstance<MdInline.MathInline>().first()
        assertThat(math.latex).isEqualTo("E=mc^2")
    }

    @Test
    fun `extracts block math`() {
        val blocks = parser.parse("\$\$\\int_0^1 x\\,dx\$\$")
        assertThat(blocks).hasSize(1)
        val math = blocks[0] as MdBlock.MathBlock
        assertThat(math.latex).isEqualTo("\\int_0^1 x\\,dx")
    }

    @Test
    fun `parses GFM table`() {
        val blocks = parser.parse("| Name | Age |\n| --- | --- |\n| Alice | 30 |")
        val table = blocks[0] as MdBlock.Table
        assertThat(table.headers).hasSize(2)
        assertThat(table.rows).hasSize(1)
        assertThat(table.rows[0]).hasSize(2)
    }

    @Test
    fun `handles empty input`() {
        val blocks = parser.parse("")
        assertThat(blocks).isEmpty()
    }

    @Test
    fun `handles unclosed code fence`() {
        val blocks = parser.parse("```kotlin\nval x = 1")
        val code = blocks[0] as MdBlock.CodeBlock
        assertThat(code.language).isEqualTo("kotlin")
        assertThat(code.code).contains("val x = 1")
    }
}
