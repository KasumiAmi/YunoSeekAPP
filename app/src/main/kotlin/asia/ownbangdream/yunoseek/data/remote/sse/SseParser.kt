// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/sse/SseParser.kt
package asia.ownbangdream.yunoseek.data.remote.sse

import asia.ownbangdream.yunoseek.data.remote.dto.TurnUsageBreakdownDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class SseParser {

    private val json = Json { ignoreUnknownKeys = true }

    private val pendingData = StringBuilder()
    private var pendingEvent: String? = null

    private var insideThink = false
    private var tagBuffer: String = ""

    fun parse(chunk: String): List<SseEvent> {
        val events = mutableListOf<SseEvent>()
        var i = 0
        while (i < chunk.length) {
            val newlineIdx = chunk.indexOf('\n', i)
            val lineEnd = if (newlineIdx == -1) chunk.length else newlineIdx
            val rawLine = chunk.substring(i, lineEnd)
            val line = rawLine.removeSuffix("\r")

            if (line.isEmpty()) {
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

            i = if (newlineIdx == -1) chunk.length else newlineIdx + 1
        }
        return events
    }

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
            "yuno-usage" -> {
                val breakdown = runCatching {
                    json.decodeFromString<TurnUsageBreakdownDto>(data)
                }.getOrNull()
                if (breakdown != null) {
                    out.add(SseEvent.TurnUsage(rawJson = data, breakdown = breakdown))
                    if (breakdown.totalTokens > 0L) {
                        out.add(SseEvent.Usage(breakdown.totalTokens))
                    }
                }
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
        } catch (_: Exception) {
            return
        }

        parseUsage(parsed)?.let { out.add(SseEvent.Usage(it)) }

        val choices = parsed["choices"]?.jsonArray ?: return
        if (choices.isEmpty()) return
        val firstChoice = choices[0].jsonObject
        val delta = firstChoice["delta"]?.jsonObject ?: return

        val content = delta["content"]?.jsonPrimitive?.contentOrNull
        val reasoningContent = delta["reasoning_content"]?.jsonPrimitive?.contentOrNull

        if (reasoningContent != null) {
            out.add(SseEvent.ReasoningDelta(reasoningContent))
        }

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

            if (nextTag.startIndex > pos) {
                emit(working.substring(pos, nextTag.startIndex), out)
            }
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

    private fun trailingPartialTagLength(working: String, from: Int, tag: String): Int {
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
