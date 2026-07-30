package asia.ownbangdream.yunoseek.ui.profile

/**
 * 角色档案 bio 对象（对齐 RN lib/profiles.ts 的 Profile.bio）。
 */
data class ProfileBio(
    val role: String,
    val tagline: String,
    val meta: String,
    val likes: String,
    val trivia: String
)
