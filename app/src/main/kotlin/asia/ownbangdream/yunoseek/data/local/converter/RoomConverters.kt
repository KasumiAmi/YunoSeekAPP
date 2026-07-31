package asia.ownbangdream.yunoseek.data.local.converter

import androidx.room.TypeConverter
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import java.time.Instant

/**
 * Room TypeConverters：
 * - Instant <-> Long（epoch millis）
 * - MessageRole <-> String
 * - AttachmentType <-> String
 */
class RoomConverters {

    @TypeConverter
    fun instantToLong(instant: Instant?): Long? = instant?.toEpochMilli()

    @TypeConverter
    fun longToInstant(value: Long?): Instant? = value?.let { Instant.ofEpochMilli(it) }

    @TypeConverter
    fun messageRoleToString(role: MessageRole?): String? = role?.name

    @TypeConverter
    fun stringToMessageRole(value: String?): MessageRole? =
        value?.let { runCatching { MessageRole.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun attachmentTypeToString(type: AttachmentType?): String? = type?.name

    @TypeConverter
    fun stringToAttachmentType(value: String?): AttachmentType? =
        value?.let { runCatching { AttachmentType.valueOf(it) }.getOrNull() }
}
