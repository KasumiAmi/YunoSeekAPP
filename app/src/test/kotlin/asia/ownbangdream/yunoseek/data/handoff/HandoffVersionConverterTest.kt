package asia.ownbangdream.yunoseek.data.handoff

import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageVersionEntity
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class HandoffVersionConverterTest {

    @Test
    fun `message versions round trip through handoff payload`() {
        val conversation = ConversationEntity(
            id = "conversation-1",
            title = "Versions",
            profileKey = "yuno",
            createdAt = Instant.ofEpochMilli(1_000L),
            updatedAt = Instant.ofEpochMilli(2_000L),
            pinned = false,
            archivedAt = null,
            lastMessagePreview = "answer",
            tokenCount = 12L
        )
        val message = MessageEntity(
            id = "assistant-1",
            conversationId = conversation.id,
            role = MessageRole.ASSISTANT,
            content = "second answer",
            reasoning = "second reasoning",
            createdAt = Instant.ofEpochMilli(1_500L),
            isStreaming = false,
            searchResults = "second search",
            currentVersion = 1,
            versionCount = 2
        )
        val version = MessageVersionEntity(
            id = "assistant-1-v0",
            messageId = message.id,
            versionIndex = 0,
            content = "first answer",
            reasoning = "first reasoning",
            searchResults = "first search"
        )

        val payload = HandoffConverter.toPayload(
            conversations = listOf(conversation),
            messages = mapOf(conversation.id to listOf(message)),
            attachments = emptyMap(),
            versions = mapOf(message.id to listOf(version))
        )
        val payloadMessage = payload.conversations.single().messages.single()

        assertThat(payloadMessage.currentVersion).isEqualTo(1)
        assertThat(payloadMessage.versionCount).isEqualTo(2)
        assertThat(payloadMessage.versions).containsExactly(
            HandoffMessageVersion(
                versionIndex = 0,
                content = "first answer",
                reasoning = "first reasoning",
                searchResults = "first search"
            )
        )

        val (conversations, messages, attachments, versions) = HandoffConverter.toEntities(payload)
        assertThat(conversations).containsExactly(conversation)
        assertThat(messages).containsExactly(message)
        assertThat(attachments).isEmpty()
        assertThat(versions).containsExactly(version)
    }

    @Test
    fun `missing version fields use single-version compatibility defaults`() {
        val payload = HandoffPayload.json.decodeFromString(
            HandoffPayload.serializer(),
            """
            {"conversations":[{"id":"c1","title":"Old","profileKey":"yuno","createdAt":1,"updatedAt":2,"pinned":false,"archivedAt":null,"lastMessagePreview":null,"tokenCount":0,"messages":[{"id":"m1","role":"ASSISTANT","content":"old","reasoning":null,"createdAt":3,"isStreaming":false,"searchResults":null,"attachments":[]}]}]}
            """.trimIndent()
        )

        val message = payload.conversations.single().messages.single()

        assertThat(message.currentVersion).isZero()
        assertThat(message.versionCount).isEqualTo(1)
        assertThat(message.versions).isEmpty()
    }
}
