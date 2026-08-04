package asia.ownbangdream.yunoseek.data.repository

/** A remote image embedded in a GitHub Release body. */
data class ReleaseImage(
    val url: String,
    val alt: String
)

/** Release Markdown after image markup has been separated for native rendering. */
data class ReleaseNotesContent(
    val markdown: String,
    val images: List<ReleaseImage>
)

private val markdownImagePattern = Regex(
    """!\[([^\]]*)\]\(\s*<?(https://[^)\s>]+)>?(?:\s+[\"'][^)]*[\"'])?\s*\)""",
    RegexOption.IGNORE_CASE
)

private val htmlImagePattern = Regex(
    """<img\b[^>]*\bsrc\s*=\s*[\"'](https://[^\"']+)[\"'][^>]*>""",
    RegexOption.IGNORE_CASE
)

private val htmlAltPattern = Regex(
    """\balt\s*=\s*[\"']([^\"']*)[\"']""",
    RegexOption.IGNORE_CASE
)

/**
 * Extracts safe remote images from Release Markdown while leaving the remaining Markdown intact.
 *
 * GitHub's uploaded Release images are HTTPS URLs, usually under
 * `github.com/user-attachments/assets`. Restricting the parser to HTTPS avoids handing arbitrary
 * clear-text or local URLs to the image loader.
 */
fun parseReleaseNotes(markdown: String): ReleaseNotesContent {
    val images = LinkedHashMap<String, ReleaseImage>()

    val withoutMarkdownImages = markdownImagePattern.replace(markdown) { match ->
        val url = match.groupValues[2]
        images.putIfAbsent(
            url,
            ReleaseImage(
                url = url,
                alt = match.groupValues[1].trim().ifEmpty { "Release image" }
            )
        )
        ""
    }

    val cleanedMarkdown = htmlImagePattern.replace(withoutMarkdownImages) { match ->
        val url = match.groupValues[1]
        val alt = htmlAltPattern.find(match.value)?.groupValues?.get(1)
            ?.trim()
            ?.ifEmpty { "Release image" }
            ?: "Release image"
        images.putIfAbsent(url, ReleaseImage(url = url, alt = alt))
        ""
    }

    return ReleaseNotesContent(
        markdown = cleanedMarkdown,
        images = images.values.toList()
    )
}
