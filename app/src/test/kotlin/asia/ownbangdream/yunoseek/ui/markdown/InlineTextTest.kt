// app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/markdown/InlineTextTest.kt
package asia.ownbangdream.yunoseek.ui.markdown

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class InlineTextTest {

    @Test
    fun `plain text produces single string`() {
        val result = inlineToAnnotatedString(listOf(MdInline.Text("hello")))
        assertThat(result.text).isEqualTo("hello")
    }

    @Test
    fun `bold text has correct text`() {
        val result = inlineToAnnotatedString(
            listOf(MdInline.Strong(listOf(MdInline.Text("bold"))))
        )
        assertThat(result.text).isEqualTo("bold")
    }

    @Test
    fun `code inline has correct text`() {
        val result = inlineToAnnotatedString(listOf(MdInline.Code("println")))
        assertThat(result.text).isEqualTo("println")
    }

    @Test
    fun `link text is preserved`() {
        val result = inlineToAnnotatedString(
            listOf(MdInline.Link("url", listOf(MdInline.Text("click"))))
        )
        assertThat(result.text).isEqualTo("click")
    }

    @Test
    fun `mixed inlines concatenate correctly`() {
        val inlines = listOf(
            MdInline.Text("Hello "),
            MdInline.Strong(listOf(MdInline.Text("World"))),
            MdInline.Text("!")
        )
        val result = inlineToAnnotatedString(inlines)
        assertThat(result.text).isEqualTo("Hello World!")
    }

    @Test
    fun `math inline shows latex`() {
        val result = inlineToAnnotatedString(listOf(MdInline.MathInline("E=mc^2")))
        assertThat(result.text).isNotEmpty()
    }

    @Test
    fun `emphasis text is correct`() {
        val result = inlineToAnnotatedString(
            listOf(MdInline.Emphasis(listOf(MdInline.Text("italic"))))
        )
        assertThat(result.text).isEqualTo("italic")
    }

    @Test
    fun `line break produces newline`() {
        val result = inlineToAnnotatedString(listOf(MdInline.LineBreak(hard = true)))
        assertThat(result.text).isEqualTo("\n")
    }

    @Test
    fun `nested math inline is detected`() {
        val inlines = listOf(
            MdInline.Strong(
                listOf(MdInline.Text("energy "), MdInline.MathInline("E=mc^2"))
            )
        )

        assertThat(containsMath(inlines)).isTrue()
    }

    @Test
    fun `plain inline text has no math`() {
        assertThat(containsMath(listOf(MdInline.Text("plain text")))).isFalse()
    }
}
