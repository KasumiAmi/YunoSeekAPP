package asia.ownbangdream.yunoseek.ui.markdown

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class MathWebViewTest {

    @Test
    fun `math html uses bundled katex assets`() {
        val html = buildMathHtml("E=mc^2", inline = true)

        assertThat(html)
            .contains("file:///android_asset/katex/katex.min.css")
            .contains("file:///android_asset/katex/katex.min.js")
            .doesNotContain("cdn.jsdelivr.net")
    }

    @Test
    fun `block math html uses a measurable full width container`() {
        val html = buildMathHtml("x^2", inline = false)

        assertThat(html)
            .contains("width: 100%;")
            .contains("display: block;")
            .contains("<div id=\"math\" class=\"math-block\"></div>")
            .contains("[\"math\", \"x^2\", false]")
    }

    @Test
    fun `inline math html keeps neighboring markdown and renders inline`() {
        val html = buildInlineMathHtml(
            listOf(
                MdInline.Text("Formula: "),
                MdInline.Strong(listOf(MdInline.Text("energy"))),
                MdInline.Text(" "),
                MdInline.MathInline("E=mc^2")
            )
        )

        assertThat(html)
            .contains("Formula: ")
            .contains("<strong>energy</strong>")
            .contains("katex.render")
            .contains("[\"math-0\", \"E=mc^2\", false]")
            .doesNotContain("https://cdn.jsdelivr.net")
    }
}
