// app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/markdown/Prism4jHighlighterTest.kt
package asia.ownbangdream.yunoseek.ui.markdown

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class Prism4jHighlighterTest {

    @Test
    fun `highlight kotlin code returns non-empty annotated string`() {
        val result = Prism4jHighlighter.highlight("val x = 1", "kotlin")
        assertThat(result.text).contains("val x = 1")
    }

    @Test
    fun `highlight null language returns plain text`() {
        val result = Prism4jHighlighter.highlight("code", null)
        assertThat(result.text).isEqualTo("code")
    }

    @Test
    fun `highlight python code returns non-empty`() {
        val result = Prism4jHighlighter.highlight("print('hello')", "python")
        assertThat(result.text).contains("print")
    }

    @Test
    fun `highlight javascript code returns non-empty`() {
        val result = Prism4jHighlighter.highlight("const x = 1;", "javascript")
        assertThat(result.text).contains("const")
    }

    @Test
    fun `highlight json code returns non-empty`() {
        val result = Prism4jHighlighter.highlight("{\"key\": \"value\"}", "json")
        assertThat(result.text).contains("key")
    }

    @Test
    fun `highlight preserves newlines`() {
        val result = Prism4jHighlighter.highlight("a\nb", "kotlin")
        assertThat(result.text).contains("\n")
    }
}
