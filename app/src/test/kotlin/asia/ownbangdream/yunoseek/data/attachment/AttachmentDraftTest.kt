package asia.ownbangdream.yunoseek.data.attachment

import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AttachmentDraftTest {

    @Test
    fun `data uri and entity preserve image metadata`() {
        val draft = AttachmentDraft(
            id = "draft-1",
            type = AttachmentType.IMAGE,
            base64String = "YWJj",
            fileName = "photo.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 4L
        )

        assertThat(draft.dataUri()).isEqualTo("data:image/jpeg;base64,YWJj")

        val entity = draft.toEntity("message-1")
        assertThat(entity.id).isEqualTo("draft-1")
        assertThat(entity.messageId).isEqualTo("message-1")
        assertThat(entity.base64String).isEqualTo("YWJj")
        assertThat(entity.mimeType).isEqualTo("image/jpeg")
        assertThat(entity.sizeBytes).isEqualTo(4L)
    }
}
