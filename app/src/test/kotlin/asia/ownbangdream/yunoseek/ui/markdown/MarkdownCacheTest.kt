package asia.ownbangdream.yunoseek.ui.markdown

import androidx.compose.ui.text.AnnotatedString
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MarkdownCacheTest {

    @After
    fun tearDown() {
        MarkdownCache.clear()
    }

    @Test
    fun `getOrParseBlocks caches parsed blocks and evicts on clear`() {
        val sample = "# Heading\n\nParagraph with **bold**."

        assertThat(MarkdownCache.getCachedBlocks(sample)).isNull()
        val first = MarkdownCache.getOrParseBlocks(sample)
        val second = MarkdownCache.getOrParseBlocks(sample)

        assertThat(first).isNotEmpty()
        assertThat(MarkdownCache.getCachedBlocks(sample)).isSameAs(first)
        assertThat(second).isSameAs(first)

        MarkdownCache.clear()
        assertThat(MarkdownCache.getCachedBlocks(sample)).isNull()
    }

    @Test
    fun `getOrHighlight caches highlighted output per language and code`() {
        val code = "val x = 1"
        val kotlinFirst: AnnotatedString = MarkdownCache.getOrHighlight(code, "kotlin")
        val kotlinSecond: AnnotatedString = MarkdownCache.getOrHighlight(code, "kotlin")
        val pyFirst: AnnotatedString = MarkdownCache.getOrHighlight(code, "python")

        assertThat(MarkdownCache.getCachedHighlight(code, "kotlin")).isSameAs(kotlinFirst)
        assertThat(kotlinSecond).isSameAs(kotlinFirst)
        assertThat(MarkdownCache.getCachedHighlight(code, "python")).isSameAs(pyFirst)
    }

    @Test
    fun `cache stays bounded when inserting more than capacity`() {
        repeat(120) { i ->
            MarkdownCache.getOrParseBlocks("Line $i")
        }

        // Oldest entry (0) must be evicted under the 96-entry LRU limit while newest survives.
        assertThat(MarkdownCache.getCachedBlocks("Line 0")).isNull()
        assertThat(MarkdownCache.getCachedBlocks("Line 119")).isNotNull()
    }
}
