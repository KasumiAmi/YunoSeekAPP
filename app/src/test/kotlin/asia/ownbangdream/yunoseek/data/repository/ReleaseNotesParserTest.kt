package asia.ownbangdream.yunoseek.data.repository

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ReleaseNotesParserTest {

    @Test
    fun `extracts unique https markdown and html images while preserving release text`() {
        val content = parseReleaseNotes(
            """
            ## Changes
            ![first](https://github.com/user-attachments/assets/one)
            <img alt="second" src="https://github.com/user-attachments/assets/two">
            ![first again](https://github.com/user-attachments/assets/one)
            http://example.invalid/not-allowed.png
            """.trimIndent()
        )

        assertThat(content.images.map { it.url })
            .containsExactly(
                "https://github.com/user-attachments/assets/one",
                "https://github.com/user-attachments/assets/two"
            )
        assertThat(content.markdown).contains("## Changes")
        assertThat(content.markdown).doesNotContain("![")
        assertThat(content.markdown).doesNotContain("<img")
        assertThat(content.markdown).contains("http://example.invalid/not-allowed.png")
    }

    @Test
    fun `ignores non-https image markup`() {
        val content = parseReleaseNotes(
            "![http](http://example.invalid/a.png) ![relative](./a.png)"
        )

        assertThat(content.images).isEmpty()
        assertThat(content.markdown).contains("![http]")
        assertThat(content.markdown).contains("![relative]")
    }
}
