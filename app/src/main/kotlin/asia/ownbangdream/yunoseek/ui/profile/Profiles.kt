package asia.ownbangdream.yunoseek.ui.profile

import androidx.compose.ui.graphics.Color

/**
 * 角色档案（对齐 RN lib/profiles.ts）。
 *
 * @param key 唯一标识
 * @param name 规范名（zh-CN，不随语言变化）
 * @param avatar 头像 URL
 * @param syu 声优照 URL（可空）
 * @param backgroundImage 立绘背景 URL
 * @param themeColor 品牌色（ARGB Int）
 * @param themeReadable 可读品牌色（ARGB Int）
 * @param themeContrast 对比色（ARGB Int）
 * @param bioZhCn 简中 bio（规范版，其他语言由 ProfileL10n.kt 覆盖）
 */
data class Profile(
    val key: String,
    val name: String,
    val avatar: String,
    val syu: String?,
    val backgroundImage: String,
    val themeColor: Int,
    val themeReadable: Int,
    val themeContrast: Int,
    val bioZhCn: ProfileBio
) {
    val themeColorCompose: Color get() = Color(themeColor)
    val themeColorRgb: Triple<Int, Int, Int>
        get() = Triple(
            (themeColor shr 16) and 0xFF,
            (themeColor shr 8) and 0xFF,
            themeColor and 0xFF
        )
}

private const val R2 = "https://assets.mugendai-bangdream.top"

object Profiles {

    val MIYAKO = Profile(
        key = "miyako",
        name = "藤都子",
        avatar = "$R2/ico/miyako.png?v=20260704-1",
        syu = "$R2/ico/syu/miyako.webp?v=20260707-1",
        backgroundImage = "$R2/ico/background/img_full_fuji-miyako_01.webp?v=20260708-1",
        themeColor = 0xFF9977CC.toInt(),
        themeReadable = 0xFF6D4BA3.toInt(),
        themeContrast = 0xFFFFFFFF.toInt(),
        bioZhCn = ProfileBio(
            role = "键盘手",
            tagline = "以「富士见夜子」名义连载漫画的键盘手，害羞却把热爱贯彻到底",
            meta = "9月19日｜处女座｜155cm｜神田白八马学院高二B班",
            likes = "甜甜圈、寿司、《魔法露露》、插花、毛绒玩具与可爱的事物",
            trivia = "平日兼顾学业、周刊连载和乐队活动，常戴着手偶「丸君」。曾因网络误解与工作压力在练习中耗尽精力，后来在野乃花和阿拉蕾的帮助下重新站稳。"
        )
    )

    val YUNO = Profile(
        key = "yuno",
        name = "千石由乃",
        avatar = "$R2/ico/yuno.png?v=20260704-1",
        syu = "$R2/ico/syu/yuno.webp?v=20260707-1",
        backgroundImage = "$R2/ico/background/img_full_sengoku-yuno_01.webp?v=20260708-1",
        themeColor = 0xFFEE5577.toInt(),
        themeReadable = 0xFFB83C5A.toInt(),
        themeContrast = 0xFFFFFFFF.toInt(),
        bioZhCn = ProfileBio(
            role = "DJ / Manipulator",
            tagline = "节能主义者兼独立作曲家，懒散外表下对音乐格外认真",
            meta = "11月4日｜天蝎座｜151cm｜前 supremacy 贝斯手",
            likes = "白巧克力、能量饮料、游戏、TCG、动漫漫画、Pastel*Palettes",
            trivia = "初中曾组乐队，解散后继续独立创作。加入MewType时看似兴趣缺缺，却会观察队友的异常并在关键时刻帮人理清心结；直播中常玩卡牌和射击游戏。"
        )
    )

    val RITSU = Profile(
        key = "ritsu",
        name = "峰月律",
        avatar = "$R2/ico/Ritsu.png?v=20260704-1",
        syu = "$R2/ico/syu/Ritsu.webp?v=20260707-1",
        backgroundImage = "$R2/ico/background/img_full_minetsuki-ritsu_01.webp?v=20260708-1",
        themeColor = 0xFF4477CC.toInt(),
        themeReadable = 0xFF2E5DA7.toInt(),
        themeContrast = 0xFFFFFFFF.toInt(),
        bioZhCn = ProfileBio(
            role = "节奏吉他手",
            tagline = "认真坦率的朱叶优等生，钟爱古典与原声音乐的吉他手",
            meta = "2月7日｜水瓶座｜157cm｜朱叶女子高中高一",
            likes = "寿喜烧、拉面、明太子、观鸟、登山、看电影、古典音乐",
            trivia = "曾以「克蕾玛琪丝」名义活动，经历过La La La La Girls与妖精花束。她一直想修复与阿拉蕾的旧日关系，大胃王特质后来也被采纳进动画设定。"
        )
    )

    val ARALE = Profile(
        key = "arale",
        name = "仲町阿拉蕾",
        avatar = "$R2/ico/arale.png?v=20260704-1",
        syu = "$R2/ico/syu/arale.webp?v=20260707-1",
        backgroundImage = "$R2/ico/background/img_full_nakamachi-arale_01.webp?v=20260708-1",
        themeColor = 0xFFFFEE55.toInt(),
        themeReadable = 0xFF7C6B00.toInt(),
        themeContrast = 0xFF2F2900.toInt(),
        bioZhCn = ProfileBio(
            role = "队长 / 主唱",
            tagline = "热爱动画与漫画的主唱，话很多、很温柔，也很容易被过去刺痛",
            meta = "8月16日｜狮子座｜154cm｜神田白八马学院高一",
            likes = "辣食、白饭、蛋包饭、炒面面包、动漫、anison、electro swing",
            trivia = "曾以「艾蕾亚」名义担任La La La La Girls队长，因被恶意剪辑引发炎上而转学。加入MewType后起初抗拒开口唱歌，后来因翻唱企划逐渐找回信心。"
        )
    )

    val NONOKA = Profile(
        key = "nonoka",
        name = "宫永野乃花",
        avatar = "$R2/ico/Nonoka.png?v=20260704-1",
        syu = "$R2/ico/syu/Nonoka.webp?v=20260707-1",
        backgroundImage = "$R2/ico/background/img_full_miyanaga-nonoka_01.webp?v=20260708-1",
        themeColor = 0xFFFFBBCC.toInt(),
        themeReadable = 0xFFA65C72.toInt(),
        themeContrast = 0xFF4A1F2A.toInt(),
        bioZhCn = ProfileBio(
            role = "主音吉他手",
            tagline = "天真烂漫的麻烦制造者，总用自己的方式把队友往前推",
            meta = "4月17日｜白羊座｜161cm｜神田白八马学院高二A班",
            likes = "白饭、炖菜、马卡龙、草莓糖、羊羹、桌游、绘本、日常系动漫",
            trivia = "5岁时因玩具吉他弹唱视频走红，长大后作为主播活动。虽然常因脱线发言引发误会，但非常在意队友状态，曾主动帮助都子和阿拉蕾化解压力。"
        )
    )

    val VIOLA = Profile(
        key = "viola",
        name = "薇欧拉",
        avatar = "$R2/ico/1783858865423.jpeg",
        syu = null,
        backgroundImage = "$R2/ico/img_character-main-viola.webp",
        themeColor = 0xFF4A5342.toInt(),
        themeReadable = 0xFF3A4234.toInt(),
        themeContrast = 0xFFFFFFFF.toInt(),
        bioZhCn = ProfileBio(
            role = "妖精花束 / 前队长",
            tagline = "Viola 花语是「真诚」与「小小的幸福」，清纯楚楚的少女，柔和笑容下含蓄高雅",
            meta = "朱叶女子高中高二｜声优：本渡枫｜黑发·灰金瞳·单丸子头·猫嘴·美人痣",
            likes = "",
            trivia = "前 La La La La Girls 队长，因意见不合逼退前队长后继任。展现惊人控制欲，借录制会议恶意剪辑搞坏阿拉蕾形象，致其遭网暴退队；后拉拢律与蓓儿、波波组建妖精花束。高中时期持续操控律，拿阿拉蕾的创伤施压，曾在律直播事故后逼其开反省会。关键独白：「火种燃尽之后会怎么样呢？——周围会燃烧起来！像朋友、家人……MewType什么的！」"
        )
    )

    val ALL: List<Profile> = listOf(MIYAKO, YUNO, RITSU, ARALE, NONOKA, VIOLA)

    fun getByKey(key: String): Profile? = ALL.firstOrNull { it.key == key }

    fun randomProfile(excludeKey: String? = null): Profile {
        val pool = if (excludeKey != null) ALL.filter { it.key != excludeKey } else ALL
        return pool.random()
    }
}
