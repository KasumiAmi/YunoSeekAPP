// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/sse/SseParser.kt
package asia.ownbangdream.yunoseek.data.remote.sse

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * SSE 协议解析器 + `<think>` 状态机（spec 6.2）。
 *
 * 三大职责：
 * 1. SSE 协议解析（`data:` / `event:` / 空行分隔）
 * 2. OpenAI 兼容 JSON delta 提取（`choices[0].delta.content` / `reasoning_content`）
 * 3. `<think>` 跨 chunk 状态机
 *
 * 线程安全：非线程安全，每个 chatStream 使用一个实例。
 */
class SseParser {

    private val json = Json { ignoreUnknownKeys = true }

    // SSE 协议缓冲：未发出的事件数据
    private val pendingData = StringBuilder()
    private var pendingEvent: String? = null

    // <think> 状态机
    private var insideThink = false
    private var tagBuffer: String = ""

    /**
     * 解析一个 chunk，可能返回 0 或多个 [SseEvent]。
     *
     * 调用者应将 OkHttp ResponseBody 的 source 按行或按块读出，
     * 累积为字符串后调用本方法。
     */
    fun parse(chunk: String): List<SseEvent> {
        val events = mutableListOf<SseEvent>()
        var i = 0
        while (i < chunk.length) {
            val newlineIdx = chunk.indexOf('\n', i)
            val lineEnd = if (newlineIdx == -1) chunk.length else newlineIdx
            val rawLine = chunk.substring(i, lineEnd)
            // 去掉行尾 \r（CRLF 兼容）
            val line = rawLine.removeSuffix("\r")

            if (line.isEmpty()) {
                // 空行 = 事件分隔符，flush pending data
                flushPending(events)
            } else if (line.startsWith("data:")) {
                val data = line.removePrefix("data:").removePrefix(" ").trim()
                if (pendingData.isNotEmpty()) {
                    pendingData.append('\n')
                }
                pendingData.append(data)
            } else if (line.startsWith("event:")) {
                pendingEvent = line.removePrefix("event:").removePrefix(" ").trim()
            }
            // 其他行（如注释 `:`、`id:`、`retry:`）忽略

            i = if (newlineIdx == -1) chunk.length else newlineIdx + 1
        }
        return events
    }

    /**
     * 清空状态，用于新的 chatStream。
     */
    fun reset() {
        pendingData.clear()
        pendingEvent = null
        insideThink = false
        tagBuffer = ""
    }

    private fun flushPending(out: MutableList<SseEvent>) {
        if (pendingData.isEmpty()) {
            pendingEvent = null
            return
        }
        val data = pendingData.toString()
        pendingData.clear()
        val eventType = pendingEvent
        pendingEvent = null

        when (eventType) {
            "search_results", "yuno-search" -> {
                out.add(SseEvent.SearchResults(data))
            }
            else -> {
                if (data == "[DONE]") {
                    out.add(SseEvent.Done)
                } else {
                    parseDelta(data, out)
                }
            }
        }
    }

    private fun parseDelta(data: String, out: MutableList<SseEvent>) {
        val parsed: JsonObject = try {
            json.parseToJsonElement(data).jsonObject
        } catch (e: Exception) {
            // 非 JSON，忽略
            return
        }

        parseUsage(parsed)?.let { out.add(SseEvent.Usage(it)) }

        val choices = parsed["choices"]?.jsonArray ?: return
        if (choices.isEmpty()) return
        val firstChoice = choices[0].jsonObject
        val delta = firstChoice["delta"]?.jsonObject ?: return

        val content = delta["content"]?.jsonPrimitive?.contentOrNull
        val reasoningContent = delta["reasoning_content"]?.jsonPrimitive?.contentOrNull

        // reasoning_content 字段直接作为 ReasoningDelta
        if (reasoningContent != null) {
            out.add(SseEvent.ReasoningDelta(reasoningContent))
        }

        // content 字段需要过 <think> 状态机
        if (content != null) {
            processContent(content, out)
        }
    }

    private fun parseUsage(parsed: JsonObject): Long? {
        val usage = listOf("usage", "usageMetadata")
            .asSequence()
            .mapNotNull { key ->
                parsed[key]?.let { element ->
                    runCatching { element.jsonObject }.getOrNull()
                }
            }
            .firstOrNull()
            ?: return null

        val total = firstLong(
            usage,
            "total_tokens",
            "totalTokens",
            "totalTokenCount",
            "total_token_count"
        )
        if (total != null) return total

        val input = firstLong(
            usage,
            "prompt_tokens",
            "promptTokens",
            "input_tokens",
            "inputTokens",
            "promptTokenCount"
        )
        val output = firstLong(
            usage,
            "completion_tokens",
            "completionTokens",
            "output_tokens",
            "outputTokens",
            "candidatesTokenCount"
        )
        if (input == null && output == null) return null
        return (input ?: 0L) + (output ?: 0L)
    }

    private fun firstLong(obj: JsonObject, vararg keys: String): Long? =
        keys.asSequence()
            .mapNotNull { key -> obj[key].asLongOrNull() }
            .firstOrNull()

    private fun JsonElement?.asLongOrNull(): Long? =
        runCatching { this?.jsonPrimitive?.content?.toLongOrNull() }.getOrNull()

    /**
     * 处理 content 字段，跟踪 `<think>` / `</think>` 跨 chunk 标签。
     *
     * 算法：
     * 1. 将上次的 tagBuffer 与本次 content 拼接为 working
     * 2. 扫描 working，根据当前模式查找下一个标签
     * 3. 标签前的内容按当前模式发出；标签本身切换模式
     * 4. 末尾若包含可能的不完整标签前缀，缓存到 tagBuffer
     */
    private fun processContent(content: String, out: MutableList<SseEvent>) {
        val working = if (tagBuffer.isEmpty()) content else tagBuffer + content
        tagBuffer = ""

        var pos = 0
        val openTag = "<think>"
        val closeTag = "</think>"

        while (pos < working.length) {
            val nextTag: TagMatch? = if (insideThink) {
                findTag(working, pos, closeTag)
            } else {
                findTag(working, pos, openTag)
            }

            if (nextTag == null) {
                // 没有完整标签，检查末尾是否有不完整标签前缀
                val suffixLen = trailingPartialTagLength(working, pos, if (insideThink) closeTag else openTag)
                if (suffixLen > 0) {
                    val emitEnd = working.length - suffixLen
                    if (emitEnd > pos) {
                        emit(working.substring(pos, emitEnd), out)
                    }
                    tagBuffer = working.substring(emitEnd)
                } else {
                    emit(working.substring(pos), out)
                }
                return
            }

            // 标签前的内容按当前模式发出
            if (nextTag.startIndex > pos) {
                emit(working.substring(pos, nextTag.startIndex), out)
            }
            // 切换模式
            insideThink = !insideThink
            pos = nextTag.endIndex
        }
    }

    private fun emit(text: String, out: MutableList<SseEvent>) {
        if (text.isEmpty()) return
        if (insideThink) {
            out.add(SseEvent.ReasoningDelta(text))
        } else {
            out.add(SseEvent.Delta(text))
        }
    }

    private data class TagMatch(val startIndex: Int, val endIndex: Int)

    private fun findTag(source: String, from: Int, tag: String): TagMatch? {
        val idx = source.indexOf(tag, from)
        if (idx == -1) return null
        return TagMatch(idx, idx + tag.length)
    }

    /**
     * 检查 working[from..end] 是否是 tag 的前缀（如 "<thi" 是 "<think>" 的前缀）。
     * 返回前缀长度，0 表示不是前缀。
     */
    private fun trailingPartialTagLength(working: String, from: Int, tag: String): Int {
        // 检查 working 末尾从 from 到 length 的子串是否是 tag 的前缀
        // 从最长可能开始检查
        val maxLen = minOf(working.length - from, tag.length - 1)
        for (len in maxLen downTo 1) {
            val tail = working.substring(working.length - len)
            if (tag.startsWith(tail)) {
                return len
            }
        }
        return 0
    }
}
