// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/profile/Profiles.kt
package asia.ownbangdream.yunoseek.ui.profile

import androidx.compose.ui.graphics.Color

/**
 * 角色档案（spec 8.3）。
 *
 * @param key 唯一标识（miyako/yuno/ritsu/arale/nonoka）
 * @param displayName 显示名
 * @param bio 简介
 * @param themeColor 品牌色（ARGB Int）
 * @param themeColorRgb RGB 三元组（用于 HSL 衍生）
 * @param avatarRes 头像资源 ID（Phase 5.3+ 填充）
 * @param characterImageRes 立绘资源 ID（Phase 5.3+ 填充）
 */
data class Profile(
    val key: String,
    val displayName: String,
    val bio: String,
    val themeColor: Int,
    val themeColorRgb: Triple<Int, Int, Int>,
    val avatarRes: Int? = null,
    val characterImageRes: Int? = null
) {
    val themeColorCompose: Color get() = Color(themeColor)
}

/**
 * 5 角色档案（spec 8.3）。
 *
 * 品牌色：
 * - miyako: #6B73B8（紫蓝）
 * - yuno:   #E91E63（粉红）
 * - ritsu:  #4CAF50（绿色）
 * - arale:  #FF9800（橙色）
 * - nonoka: #00BCD4（青色）
 */
object Profiles {

    val MIYAKO = Profile(
        key = "miyako",
        displayName = "ミヤコ",
        bio = "ヤノシーク開発者",
        themeColor = 0xFF6B73B8.toInt(),
        themeColorRgb = Triple(107, 115, 184)
    )

    val YUNO = Profile(
        key = "yuno",
        displayName = "ユノ",
        bio = "ヤノシーク AI アシスタント",
        themeColor = 0xFFE91E63.toInt(),
        themeColorRgb = Triple(233, 30, 99)
    )

    val RITSU = Profile(
        key = "ritsu",
        displayName = "リツ",
        bio = "ヤノシーク AI アシスタント",
        themeColor = 0xFF4CAF50.toInt(),
        themeColorRgb = Triple(76, 175, 80)
    )

    val ARALE = Profile(
        key = "arale",
        displayName = "アラレ",
        bio = "ヤノシーク AI アシスタント",
        themeColor = 0xFFFF9800.toInt(),
        themeColorRgb = Triple(255, 152, 0)
    )

    val NONOKA = Profile(
        key = "nonoka",
        displayName = "ノノカ",
        bio = "ヤノシーク AI アシスタント",
        themeColor = 0xFF00BCD4.toInt(),
        themeColorRgb = Triple(0, 188, 212)
    )

    val ALL: List<Profile> = listOf(MIYAKO, YUNO, RITSU, ARALE, NONOKA)

    fun getByKey(key: String): Profile? = ALL.firstOrNull { it.key == key }
}
