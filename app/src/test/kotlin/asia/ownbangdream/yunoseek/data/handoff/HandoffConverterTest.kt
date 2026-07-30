// app/src/test/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffConverterTest.kt
package asia.ownbangdream.yunoseek.data.handoff

import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class HandoffConverterTest {

    private val converter = HandoffConverter

    private fun conv(
        id: String = "c1",
        title: String = "Title",
        updatedAt: Long = 2000L
    ) = ConversationEntity(
        id = id,
        title = title,
        profileKey = "yuno",
        createdAt = Instant.ofEpochMilli(1000L),
        updatedAt = Instant.ofEpochMilli(updatedAt),
        pinned = false,
        archivedAt = null,
        lastMessagePreview = "preview",
        tokenCount = 50L
    )

    private fun msg(
        id: String = "m1",
        conversationId: String = "c1",
        role: MessageRole = MessageRole.USER,
        content: String = "Hello"
    ) = MessageEntity(
        id = id,
        conversationId = conversationId,
        role = role,
        content = content,
        reasoning = null,
        createdAt = Instant.ofEpochMilli(1500L),
        isStreaming = false,
        searchResults = null
    )

    private fun att(
        id: String = "a1",
        messageId: String = "m1"
    ) = AttachmentEntity(
        id = id,
        messageId = messageId,
        type = AttachmentType.IMAGE,
        base64String = "base64",
        fileName = "img.png",
        mimeType = "image/png",
        sizeBytes = 1024L
    )

    @Test
    fun `round-trip with full data preserves all fields`() {
        val conversations = listOf(conv(id = "c1"), conv(id = "c2", updatedAt = 3000L))
        val messages = mapOf(
            "c1" to listOf(msg(id = "m1", conversationId = "c1")),
            "c2" to listOf(msg(id = "m2", conversationId = "c2", content = "World"))
        )
        val attachments = mapOf(
            "m1" to listOf(att(id = "a1", messageId = "m1")),
            "m2" to emptyList()
        )

        val payload = converter.toPayload(conversations, messages, attachments)
        val (outConvs, outMsgs, outAtts) = converter.toEntities(payload)

        assertThat(outConvs).containsExactlyInAnyOrderElementsOf(conversations)
        assertThat(outMsgs).containsExactlyInAnyOrderElementsOf(
            messages.values.flatten()
        )
        assertThat(outAtts).containsExactlyInAnyOrderElementsOf(
            attachments.values.flatten().filter { it.id.isNotEmpty() }
        )
    }

    @Test
    fun `toPayload with empty conversations produces empty payload`() {
        val payload = converter.toPayload(emptyList(), emptyMap(), emptyMap())
        assertThat(payload.conversations).isEmpty()
    }

    @Test
    fun `conversation with no messages round-trips`() {
        val conversations = listOf(conv(id = "c1"))
        val payload = converter.toPayload(conversations, emptyMap(), emptyMap())
        val (outConvs, outMsgs, outAtts) = converter.toEntities(payload)

        assertThat(outConvs).isEqualTo(conversations)
        assertThat(outMsgs).isEmpty()
        assertThat(outAtts).isEmpty()
    }

    @Test
    fun `message with no attachments round-trips`() {
        val conversations = listOf(conv(id = "c1"))
        val messages = mapOf("c1" to listOf(msg(id = "m1", conversationId = "c1")))
        val payload = converter.toPayload(conversations, messages, emptyMap())
        val (outConvs, outMsgs, outAtts) = converter.toEntities(payload)

        assertThat(outMsgs).hasSize(1)
        assertThat(outAtts).isEmpty()
    }

    @Test
    fun `multiple conversations with multiple messages round-trip`() {
        val conversations = listOf(
            conv(id = "c1", updatedAt = 1000L),
            conv(id = "c2", updatedAt = 2000L),
            conv(id = "c3", updatedAt = 3000L)
        )
        val messages = mapOf(
            "c1" to listOf(
                msg(id = "m1", conversationId = "c1", role = MessageRole.USER, content = "Q1"),
                msg(id = "m2", conversationId = "c1", role = MessageRole.ASSISTANT, content = "A1")
            ),
            "c2" to listOf(msg(id = "m3", conversationId = "c2")),
            "c3" to emptyList()
        )
        val attachments = mapOf(
            "m1" to listOf(att(id = "a1", messageId = "m1"), att(id = "a2", messageId = "m1")),
            "m2" to emptyList(),
            "m3" to emptyList()
        )

        val payload = converter.toPayload(conversations, messages, attachments)
        val (outConvs, outMsgs, outAtts) = converter.toEntities(payload)

        assertThat(outConvs).hasSize(3)
        assertThat(outMsgs).hasSize(3)
        assertThat(outAtts).hasSize(2)
        assertThat(outAtts.map { it.id }).containsExactlyInAnyOrder("a1", "a2")
    }

    @Test
    fun `payload serializes to JSON and back`() {
        val conversations = listOf(conv(id = "c1"))
        val messages = mapOf("c1" to listOf(msg(id = "m1", conversationId = "c1")))
        val attachments = mapOf("m1" to listOf(att(id = "a1", messageId = "m1")))

        val payload = converter.toPayload(conversations, messages, attachments)
        val json = HandoffPayload.json.encodeToString(HandoffPayload.serializer(), payload)
        val decoded = HandoffPayload.json.decodeFromString(HandoffPayload.serializer(), json)

        assertThat(decoded).isEqualTo(payload)
    }

    @Test
    fun `archived conversation preserves archivedAt`() {
        val archived = conv(id = "c1").copy(archivedAt = Instant.ofEpochMilli(9000L))
        val payload = converter.toPayload(listOf(archived), emptyMap(), emptyMap())
        val (outConvs, _, _) = converter.toEntities(payload)

        assertThat(outConvs[0].archivedAt).isEqualTo(Instant.ofEpochMilli(9000L))
    }
}
