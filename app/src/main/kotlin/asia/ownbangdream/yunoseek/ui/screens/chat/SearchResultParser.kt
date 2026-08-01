package asia.ownbangdream.yunoseek.ui.screens.chat

import java.net.URI
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

data class SearchResults(
    val status: String?,
    val sources: List<SearchSource>
)

data class SearchSource(
    val title: String,
    val url: String,
    val snippet: String,
    val site: String,
    val date: String,
    val read: Boolean
) {
    val canOpen: Boolean
        get() = SearchResultParser.isHttpUrl(url)
}

object SearchResultParser {

    private const val MAX_SOURCES = 10
    private const val MAX_TITLE_LENGTH = 160
    private const val MAX_URL_LENGTH = 2_048
    private const val MAX_SITE_LENGTH = 120
    private const val MAX_SNIPPET_LENGTH = 320
    private const val MAX_DATE_LENGTH = 80
    private const val MAX_SEARCH_DEPTH = 8

    private val json = Json { ignoreUnknownKeys = true }
    private val sourceArrayKeys = listOf("sources", "results", "items", "data")
    private val sourceFieldKeys = setOf(
        "title",
        "name",
        "url",
        "link",
        "href",
        "snippet",
        "summary",
        "description",
        "content",
        "text",
        "page_content",
        "site",
        "source",
        "source_name",
        "publisher"
    )

    fun parse(raw: String?): SearchResults {
        if (raw.isNullOrBlank()) return SearchResults(status = null, sources = emptyList())

        return runCatching {
            val root = json.parseToJsonElement(raw)
            val status = (root as? JsonObject)?.stringValue("status")
            val sources = findSourceArray(root)
                .orEmpty()
                .asSequence()
                .mapNotNull(::parseSource)
                .distinctBy { source ->
                    if (source.url.isNotBlank()) "url:${source.url.lowercase()}"
                    else "title:${source.title.lowercase()}"
                }
                .take(MAX_SOURCES)
                .toList()
            SearchResults(status = status, sources = sources)
        }.getOrElse {
            SearchResults(status = null, sources = emptyList())
        }
    }

    private fun findSourceArray(element: JsonElement, depth: Int = 0): JsonArray? {
        if (depth > MAX_SEARCH_DEPTH) return null
        if (element is JsonArray) {
            return element.takeIf { array -> array.any(::looksLikeSource) }
        }
        val objectElement = element as? JsonObject ?: return null

        sourceArrayKeys.forEach { key ->
            val nested = objectElement[key] ?: return@forEach
            findSourceArray(nested, depth + 1)?.let { return it }
        }

        objectElement.values.forEach { nested ->
            findSourceArray(nested, depth + 1)?.let { return it }
        }
        return null
    }

    private fun looksLikeSource(element: JsonElement): Boolean {
        val source = element as? JsonObject ?: return false
        return source.keys.any(sourceFieldKeys::contains)
    }

    private fun parseSource(element: JsonElement): SearchSource? {
        val source = element as? JsonObject ?: return null

        val rawUrl = source.stringValue("url", "link", "href")
            .normalizeWhitespace()
            .take(MAX_URL_LENGTH)
        val title = source.stringValue("title", "name")
            .normalizeWhitespace()
            .take(MAX_TITLE_LENGTH)
            .ifBlank { rawUrl.take(MAX_TITLE_LENGTH) }
        val snippet = source.stringValue(
            "snippet",
            "summary",
            "description",
            "content",
            "text",
            "page_content"
        ).normalizeWhitespace().take(MAX_SNIPPET_LENGTH)
        val site = source.stringValue("site", "source", "source_name", "publisher")
            .normalizeWhitespace()
            .take(MAX_SITE_LENGTH)
            .ifBlank { hostFromUrl(rawUrl) }
        val date = source.stringValue("date", "published_at", "publishedAt", "time")
            .normalizeWhitespace()
            .take(MAX_DATE_LENGTH)
        val read = source.booleanValue("read", "used")
            ?: source.stringValue("content", "text", "page_content")?.isNotBlank()
            ?: false

        if (title.isBlank() && rawUrl.isBlank() && snippet.isBlank()) return null

        return SearchSource(
            title = title,
            url = rawUrl,
            snippet = snippet,
            site = site,
            date = date,
            read = read
        )
    }

    private fun JsonObject.stringValue(vararg keys: String): String? =
        keys.asSequence()
            .mapNotNull { key ->
                (this[key] as? JsonPrimitive)
                    ?.takeIf { it.isString }
                    ?.content
            }
            .firstOrNull { it.isNotBlank() }

    private fun JsonObject.booleanValue(vararg keys: String): Boolean? =
        keys.asSequence()
            .mapNotNull { key ->
                (this[key] as? JsonPrimitive)
                    ?.takeIf { !it.isString }
                    ?.content
                    ?.trim()
                    ?.lowercase()
                    ?.let { value ->
                    when (value) {
                        "true" -> true
                        "false" -> false
                        else -> null
                    }
                }
            }
            .firstOrNull()

    private fun String?.normalizeWhitespace(): String =
        this.orEmpty().trim().replace(Regex("\\s+"), " ")

    private fun hostFromUrl(url: String): String {
        if (!isHttpUrl(url)) return ""
        return runCatching {
            URI(url).host.orEmpty().removePrefix("www.")
        }.getOrDefault("").take(MAX_SITE_LENGTH)
    }

    internal fun isHttpUrl(url: String): Boolean {
        if (url.isBlank()) return false
        return runCatching {
            val uri = URI(url)
            uri.host?.isNotBlank() == true && uri.scheme?.lowercase() in setOf("http", "https")
        }.getOrDefault(false)
    }
}
