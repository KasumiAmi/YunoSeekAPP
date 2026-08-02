package asia.ownbangdream.yunoseek.ui.markdown

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CodeBlockClipboardTest {

    @Test
    fun `clipboard data preserves multiline code and language label`() {
        val code = "val first = 1\nval second = 2"

        val clip = codeBlockClipData("kotlin", code)

        assertThat(clip.description.label).isEqualTo("kotlin")
        assertThat(clip.itemCount).isEqualTo(1)
        assertThat(clip.getItemAt(0).text.toString()).isEqualTo(code)
    }

    @Test
    fun `clipboard data uses code label when language is blank`() {
        val clip = codeBlockClipData("  ", "plain text")

        assertThat(clip.description.label).isEqualTo("code")
    }
}
