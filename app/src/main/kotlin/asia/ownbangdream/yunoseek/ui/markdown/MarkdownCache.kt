package asia.ownbangdream.yunoseek.ui.markdown

import android.util.LruCache
import androidx.compose.ui.text.AnnotatedString

/**
 * Bounded LRU caches for parsed Markdown ASTs and syntax-highlighted code blocks.
 * Eliminates repeated main-thread parsing and regex highlighting across recompositions and scrolling.
 */
object MarkdownCache {
    private val blockCache = LruCache<String, List<MdBlock>>(96)
    private val highlightCache = LruCache<String, AnnotatedString>(96)

    fun getCachedBlocks(content: String): List<MdBlock>? = blockCache.get(content)

    fun getOrParseBlocks(content: String): List<MdBlock> {
        blockCache.get(content)?.let { return it }
        val parsed = MarkdownParser().parse(content)
        if (content.length <= 64_000) {
            blockCache.put(content, parsed)
        }
        return parsed
    }

    fun getCachedHighlight(code: String, language: String?): AnnotatedString? =
        highlightCache.get(codeKey(code, language))

    fun getOrHighlight(code: String, language: String?): AnnotatedString {
        val key = codeKey(code, language)
        highlightCache.get(key)?.let { return it }
        val highlighted = Prism4jHighlighter.highlight(code, language)
        if (code.length <= 32_000) {
            highlightCache.put(key, highlighted)
        }
        return highlighted
    }

    fun clear() {
        blockCache.evictAll()
        highlightCache.evictAll()
    }

    private fun codeKey(code: String, language: String?): String =
        "${language.orEmpty()}\u0000$code"
}
