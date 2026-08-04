// app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/sse/SseParserTest.kt
package asia.ownbangdream.yunoseek.data.remote.sse

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class SseParserTest {

    private lateinit var parser: SseParser

    @BeforeEach
    fun setUp() {
        parser = SseParser()
    }

    @Test
    fun `parses single data event`() {
        val chunk = """
            data: {"choices":[{"delta":{"content":"Hello"}}]}

        """.trimIndent() + "\n"

        val events = parser.parse(chunk)
        assertThat(events).hasSize(1)
        assertThat(events[0]).isInstanceOf(SseEvent.Delta::class.java)
        assertThat((events[0] as SseEvent.Delta).content).isEqualTo("Hello")
    }

    @Test
    fun `parses multiple events in one chunk`() {
        val chunk = buildString {
            append("data: {\"choices\":[{\"delta\":{\"content\":\"A\"}}]}")
            append("\n\n")
            append("data: {\"choices\":[{\"delta\":{\"content\":\"B\"}}]}")
            append("\n\n")
        }

        val events = parser.parse(chunk)
        assertThat(events).hasSize(2)
        assertThat((events[0] as SseEvent.Delta).content).isEqualTo("A")
        assertThat((events[1] as SseEvent.Delta).content).isEqualTo("B")
    }

    @Test
    fun `extracts reasoning_content as ReasoningDelta`() {
        val chunk = """
            data: {"choices":[{"delta":{"reasoning_content":"thinking..."}}]}

        """.trimIndent() + "\n"

        val events = parser.parse(chunk)
        assertThat(events).hasSize(1)
        assertThat(events[0]).isInstanceOf(SseEvent.ReasoningDelta::class.java)
        assertThat((events[0] as SseEvent.ReasoningDelta).content).isEqualTo("thinking...")
    }

    @Test
    fun `DONE marker produces Done event`() {
        val chunk = "data: [DONE]\n\n"
        val events = parser.parse(chunk)
        assertThat(events).hasSize(1)
        assertThat(events[0]).isEqualTo(SseEvent.Done)
    }

    @Test
    fun `detects open think tag and emits ReasoningDelta for content after tag`() {
        // content 包含 <think> 前缀，之后内容应作为 reasoning
        val chunk = """
            data: {"choices":[{"delta":{"content":"<think>reasoning here"}}]}

        """.trimIndent() + "\n"

        val events = parser.parse(chunk)
        assertThat(events).hasSize(1)
        assertThat(events[0]).isInstanceOf(SseEvent.ReasoningDelta::class.java)
        assertThat((events[0] as SseEvent.ReasoningDelta).content).isEqualTo("reasoning here")
    }

    @Test
    fun `detects closing think tag and emits Delta for content after tag`() {
        // 先进入 think 模式
        parser.parse("data: {\"choices\":[{\"delta\":{\"content\":\"<think>abc\"}}]}\n\n")
        // 然后退出 think 模式
        val chunk = """
            data: {"choices":[{"delta":{"content":"</think>final answer"}}]}

        """.trimIndent() + "\n"

        val events = parser.parse(chunk)
        assertThat(events).hasSize(1)
        assertThat(events[0]).isInstanceOf(SseEvent.Delta::class.java)
        assertThat((events[0] as SseEvent.Delta).content).isEqualTo("final answer")
    }

    @Test
    fun `buffers incomplete open think tag across chunks`() {
        // 第一个 chunk 以 "<thi" 结尾（不完整标签）
        val chunk1 = """
            data: {"choices":[{"delta":{"content":"pre<thi"}}]}

        """.trimIndent() + "\n"
        val events1 = parser.parse(chunk1)
        // "pre" 部分应作为 Delta 发出，"<thi" 缓冲
        assertThat(events1).hasSize(1)
        assertThat((events1[0] as SseEvent.Delta).content).isEqualTo("pre")

        // 第二个 chunk 继续完整标签
        val chunk2 = """
            data: {"choices":[{"delta":{"content":"nk>reasoning"}}]}

        """.trimIndent() + "\n"
        val events2 = parser.parse(chunk2)
        assertThat(events2).hasSize(1)
        assertThat(events2[0]).isInstanceOf(SseEvent.ReasoningDelta::class.java)
        assertThat((events2[0] as SseEvent.ReasoningDelta).content).isEqualTo("reasoning")
    }

    @Test
    fun `buffers incomplete close think tag across chunks`() {
        // 进入 think 模式
        parser.parse("data: {\"choices\":[{\"delta\":{\"content\":\"<think>abc\"}}]}\n\n")

        // chunk 以 "</thin" 结尾
        val chunk1 = """
            data: {"choices":[{"delta":{"content":"</thin"}}]}

        """.trimIndent() + "\n"
        val events1 = parser.parse(chunk1)
        // 没有 event 发出（buffer 不完整）
        assertThat(events1).isEmpty()

        // 下一个 chunk 完成标签
        val chunk2 = """
            data: {"choices":[{"delta":{"content":"k>final"}}]}

        """.trimIndent() + "\n"
        val events2 = parser.parse(chunk2)
        assertThat(events2).hasSize(1)
        assertThat(events2[0]).isInstanceOf(SseEvent.Delta::class.java)
        assertThat((events2[0] as SseEvent.Delta).content).isEqualTo("final")
    }

    @Test
    fun `handles yuno-search event type`() {
        val chunk = buildString {
            append("event: yuno-search")
            append("\n")
            append("data: {\"results\":[{\"title\":\"r1\"}]}")
            append("\n\n")
        }

        val events = parser.parse(chunk)
        assertThat(events).hasSize(1)
        assertThat(events[0]).isInstanceOf(SseEvent.SearchResults::class.java)
        assertThat((events[0] as SseEvent.SearchResults).results).contains("r1")
    }

    @Test
    fun `empty data lines are ignored`() {
        val chunk = "data: \n\n"
        val events = parser.parse(chunk)
        assertThat(events).isEmpty()
    }

    @Test
    fun `JSON null delta fields do not become literal null text`() {
        val chunk = """
            data: {"choices":[{"delta":{"content":null,"reasoning_content":null}}]}

        """.trimIndent() + "\n"

        val events = parser.parse(chunk)

        assertThat(events).isEmpty()
    }

    @Test
    fun `malformed JSON in data line produces no event`() {
        val chunk = "data: not-json\n\n"
        val events = parser.parse(chunk)
        assertThat(events).isEmpty()
    }

    @Test
    fun `reset clears state for new stream`() {
        // 进入 think 模式
        parser.parse("data: {\"choices\":[{\"delta\":{\"content\":\"<think>abc\"}}]}\n\n")
        // reset
        parser.reset()
        // 之后的内容应作为 Delta（不在 think 模式）
        val chunk = """
            data: {"choices":[{"delta":{"content":"normal"}}]}

        """.trimIndent() + "\n"
        val events = parser.parse(chunk)
        assertThat(events).hasSize(1)
        assertThat(events[0]).isInstanceOf(SseEvent.Delta::class.java)
        assertThat((events[0] as SseEvent.Delta).content).isEqualTo("normal")
    }

    @Test
    fun `content with no delta field produces no event`() {
        val chunk = """
            data: {"choices":[{"delta":{}}]}

        """.trimIndent() + "\n"
        val events = parser.parse(chunk)
        assertThat(events).isEmpty()
    }

    @Test
    fun `multiple deltas in single data line are not split`() {
        // 一个 SSE event 的 data 可能多行，但这里测试单个 data 行
        val chunk = """
            data: {"choices":[{"delta":{"content":"hello world"}}]}

        """.trimIndent() + "\n"
        val events = parser.parse(chunk)
        assertThat(events).hasSize(1)
        assertThat((events[0] as SseEvent.Delta).content).isEqualTo("hello world")
    }

    @Test
    fun `partial chunk without terminating blank line buffers event`() {
        // 没有 \n\n 结束，应不发出 event
        val chunk = "data: {\"choices\":[{\"delta\":{\"content\":\"X\"}}]}"
        val events = parser.parse(chunk)
        assertThat(events).isEmpty()

        // 补上 \n\n 后才发出
        val events2 = parser.parse("\n\n")
        assertThat(events2).hasSize(1)
        assertThat((events2[0] as SseEvent.Delta).content).isEqualTo("X")
    }

    @Test
    fun usageFrameIsParsedWithoutChoices() {
        val events = parser.parse("data: {\"usage\":{\"total_tokens\":37}}\n\n")

        assertThat(events).containsExactly(SseEvent.Usage(totalTokens = 37))
    }

    @Test
    fun usageMetadataSupportsCamelCaseTotal() {
        val events = parser.parse("data: {\"usageMetadata\":{\"totalTokens\":41}}\n\n")

        assertThat(events).containsExactly(SseEvent.Usage(totalTokens = 41))
    }

    @Test
    fun usageMetadataAddsInputAndOutputTokensWhenTotalIsAbsent() {
        val events = parser.parse(
            "data: {\"usage\":{\"input_tokens\":11,\"output_tokens\":13}}\n\n"
        )

        assertThat(events).containsExactly(SseEvent.Usage(totalTokens = 24))
    }

    @Test
    fun usageAndDeltaFromTheSameFrameAreBothEmitted() {
        val events = parser.parse(
            "data: {\"choices\":[{\"delta\":{\"content\":\"hi\"}}],\"usage\":{\"total_tokens\":19}}\n\n"
        )

        assertThat(events).containsExactly(
            SseEvent.Usage(totalTokens = 19),
            SseEvent.Delta("hi")
        )
    }
}
