package asia.ownbangdream.yunoseek.ui.screens.chat

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SearchResultParserTest {

    @Test
    fun `parses the service payload and keeps source metadata`() {
        val parsed = SearchResultParser.parse(
            """
            {
              "status": "done",
              "sources": [
                {
                  "title": "Kotlin documentation",
                  "url": "https://kotlinlang.org/docs/home.html",
                  "snippet": "Official Kotlin documentation",
                  "site": "kotlinlang.org",
                  "date": "2026-08-01",
                  "read": true
                }
              ]
            }
            """.trimIndent()
        )

        assertThat(parsed.status).isEqualTo("done")
        assertThat(parsed.sources).hasSize(1)
        val source = parsed.sources.single()
        assertThat(source.title).isEqualTo("Kotlin documentation")
        assertThat(source.url).isEqualTo("https://kotlinlang.org/docs/home.html")
        assertThat(source.snippet).isEqualTo("Official Kotlin documentation")
        assertThat(source.site).isEqualTo("kotlinlang.org")
        assertThat(source.date).isEqualTo("2026-08-01")
        assertThat(source.read).isTrue()
        assertThat(source.canOpen).isTrue()
    }

    @Test
    fun `supports bare arrays wrappers and common field aliases`() {
        val payloads = listOf(
            """[{"name":"Bare","href":"https://bare.example/a","description":"Bare description"}]""",
            """{"results":[{"title":"Results","link":"https://results.example/a","summary":"Results summary"}]}""",
            """{"items":[{"title":"Items","url":"https://items.example/a","text":"Items text"}]}""",
            """{"data":[{"title":"Data","url":"https://data.example/a","page_content":"Data content"}]}"""
        )

        val parsed = payloads.map(SearchResultParser::parse)

        assertThat(parsed.map { it.sources.single().title })
            .containsExactly("Bare", "Results", "Items", "Data")
        assertThat(parsed.map { it.sources.single().url })
            .containsExactly(
                "https://bare.example/a",
                "https://results.example/a",
                "https://items.example/a",
                "https://data.example/a"
            )
        assertThat(parsed.map { it.sources.single().snippet })
            .containsExactly("Bare description", "Results summary", "Items text", "Data content")
    }

    @Test
    fun `deduplicates sources limits the list derives host and truncates text`() {
        val longTitle = "t".repeat(240)
        val longSnippet = "s".repeat(600)
        val payload = buildString {
            append("{\"sources\":[")
            append("{\"title\":\"Same\",\"url\":\"https://same.example/a\"},")
            append("{\"title\":\"Same URL\",\"url\":\"https://same.example/a\"},")
            append("{\"title\":\"Same title\",\"url\":\"\"},")
            append("{\"title\":\"Same title\",\"url\":\"\"},")
            append("{\"title\":\"$longTitle\",\"url\":\"https://long.example/a\",\"snippet\":\"$longSnippet\"},")
            append((0 until 12).joinToString(",") { index ->
                "{\"title\":\"Result $index\",\"url\":\"https://$index.example/a\"}"
            })
            append("]}")
        }

        val sources = SearchResultParser.parse(payload).sources

        assertThat(sources).hasSize(10)
        assertThat(sources[0].site).isEqualTo("same.example")
        assertThat(sources[2].title).hasSize(160)
        assertThat(sources[2].snippet).hasSize(320)
        assertThat(sources.map { it.url }.distinct()).hasSize(sources.size)
    }

    @Test
    fun `invalid json and unsupported protocols are safe`() {
        assertThat(SearchResultParser.parse("not json").sources).isEmpty()
        assertThat(SearchResultParser.parse(null).sources).isEmpty()
        assertThat(SearchResultParser.parse("{\"sources\":[]}").sources).isEmpty()

        val sources = SearchResultParser.parse(
            """{"sources":[
                {"title":"Secure","url":"https://secure.example"},
                {"title":"Insecure","url":"javascript:alert(1)"},
                {"title":"Local","url":"file:///tmp/a"}
            ]}"""
        ).sources

        assertThat(sources).hasSize(3)
        assertThat(sources[0].canOpen).isTrue()
        assertThat(sources.drop(1)).allMatch { source -> !source.canOpen }
    }

    @Test
    fun `ignores unrelated nested arrays and non string text fields`() {
        val parsed = SearchResultParser.parse(
            """{
                "metadata": [1, 2, 3],
                "payload": {
                    "noise": [{"value": "not a source"}],
                    "results": [
                        {"title":123,"url":false,"snippet":456},
                        {"title":"Usable","url":"https://example.com"}
                    ]
                }
            }"""
        )

        assertThat(parsed.sources).hasSize(1)
        assertThat(parsed.sources.single().title).isEqualTo("Usable")
        assertThat(parsed.sources.single().url).isEqualTo("https://example.com")
        assertThat(parsed.sources.single().snippet).isEmpty()
    }
}
