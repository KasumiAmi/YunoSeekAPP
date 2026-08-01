package asia.ownbangdream.yunoseek.ui.profile

import asia.ownbangdream.yunoseek.i18n.I18n
import asia.ownbangdream.yunoseek.i18n.Locale

/**
 * 角色本地化数据表 + 入口函数（spec 8.1 / Phase 5.5）。
 *
 * - displayName：仅 JA_JP，其他语言回退到 [Profile.name]
 * - bio：ZH_TW / ZH_HK / JA_JP 覆盖，ZH_CN 回退到 [Profile.bioZhCn]
 * - welcomeLines：miyako/ritsu/arale/nonoka/viola 各 4 语言；yuno 使用 i18n `selfTalkWelcome`
 * - handoffDescription：6 角色 × 4 语言，用于备份码 / 跨设备交接说明
 */
private object ProfileL10nData {

    /** 仅 JA_JP 提供本地化展示名；其他语言使用 [Profile.name] 规范名。 */
    val displayName: Map<String, String> = mapOf(
        "miyako" to "藤 都子",
        "yuno" to "千石 由乃",
        "ritsu" to "峰月 律",
        "arale" to "仲町 あられ",
        "nonoka" to "宮永 ののか",
        "viola" to "ヴィオラ"
    )

    /** 繁中（台/港）与日文 bio 覆盖表；简中走 [Profile.bioZhCn] 规范源。 */
    val bio: Map<Locale, Map<String, ProfileBio>> = mapOf(
        Locale.ZH_TW to mapOf(
            "miyako" to ProfileBio(
                role = "鍵盤手",
                tagline = "以「富士見夜子」名義連載漫畫的鍵盤手，害羞卻把熱愛貫徹到底",
                meta = "9月19日｜處女座｜155cm｜神田白八馬學院高二B班",
                likes = "甜甜圈、壽司、《魔法露露》、插花、毛絨玩具與可愛的事物",
                trivia = "平日兼顧學業、週刊連載和樂團活動，常戴著手偶「丸君」。曾因網路誤解與工作壓力在練習中耗盡精力，後來在野乃花和阿拉蕾的幫助下重新站穩。"
            ),
            "yuno" to ProfileBio(
                role = "DJ / Manipulator",
                tagline = "節能主義者兼獨立作曲家，懶散外表下對音樂格外認真",
                meta = "11月4日｜天蠍座｜151cm｜前 supremacy 貝斯手",
                likes = "白巧克力、能量飲料、遊戲、TCG、動漫漫畫、Pastel*Palettes",
                trivia = "國中曾組樂團，解散後繼續獨立創作。加入MewType時看似興趣缺缺，卻會觀察隊友的異常並在關鍵時刻幫人理清心結；直播中常玩卡牌和射擊遊戲。"
            ),
            "ritsu" to ProfileBio(
                role = "節奏吉他手",
                tagline = "認真坦率的朱葉優等生，鍾愛古典與原聲音樂的吉他手",
                meta = "2月7日｜水瓶座｜157cm｜朱葉女子高中高一",
                likes = "壽喜燒、拉麵、明太子、觀鳥、登山、看電影、古典音樂",
                trivia = "曾以「克蕾瑪琪絲」名義活動，經歷過La La La La Girls與妖精花束。她一直想修復與阿拉蕾的舊日關係，大胃王特質後來也被採納進動畫設定。"
            ),
            "arale" to ProfileBio(
                role = "隊長 / 主唱",
                tagline = "熱愛動畫與漫畫的主唱，話很多、很溫柔，也很容易被過去刺痛",
                meta = "8月16日｜獅子座｜154cm｜神田白八馬學院高一",
                likes = "辣食、白飯、蛋包飯、炒麵麵包、動漫、anison、electro swing",
                trivia = "曾以「艾蕾亞」名義擔任La La La La Girls隊長，因被惡意剪輯引發炎上而轉學。加入MewType後起初抗拒開口唱歌，後來因翻唱企劃逐漸找回信心。"
            ),
            "nonoka" to ProfileBio(
                role = "主音吉他手",
                tagline = "天真爛漫的麻煩製造者，總用自己的方式把隊友往前推",
                meta = "4月17日｜白羊座｜161cm｜神田白八馬學院高二A班",
                likes = "白飯、燉菜、馬卡龍、草莓糖、羊羹、桌遊、繪本、日常系動漫",
                trivia = "5歲時因玩具吉他彈唱影片走紅，長大後作為主播活動。雖然常因脫線發言引發誤會，但非常在意隊友狀態，曾主動幫助都子和阿拉蕾化解壓力。"
            ),
            "viola" to ProfileBio(
                role = "妖精花束 / 前隊長",
                tagline = "Viola 花語是「真誠」與「小小的幸福」，清純楚楚的少女，柔和笑容下含蓄高雅",
                meta = "朱葉女子高中高二｜聲優：本渡楓｜黑髮·灰金瞳·單丸子頭·貓嘴·美人痣",
                likes = "",
                trivia = "前 La La La La Girls 隊長，因意見不合逼退前隊長後繼任。展現驚人控制欲，藉錄製會議惡意剪輯搞壞阿拉蕾形象，致其遭網暴退隊；後拉攏律與蓓兒、波波組建妖精花束。高中時期持續操控律，拿阿拉蕾的創傷施壓，曾在律直播事故後逼其開反省會。關鍵獨白：「火種燃盡之後會怎麼樣呢？——周圍會燃燒起來！像朋友、家人……MewType什麼的！」"
            )
        ),
        Locale.ZH_HK to mapOf(
            "miyako" to ProfileBio(
                role = "鍵盤手",
                tagline = "以「富士見夜子」名義連載漫畫的鍵盤手，害羞卻把熱愛貫徹到底",
                meta = "9月19日｜處女座｜155cm｜神田白八馬學院高二B班",
                likes = "甜甜圈、壽司、《魔法露露》、插花、毛絨玩具與可愛的事物",
                trivia = "平日兼顧學業、週刊連載和樂隊活動，常戴著手偶「丸君」。曾因網絡誤解與工作壓力在練習中耗盡精力，後來在野乃花和阿拉蕾的幫助下重新站穩。"
            ),
            "yuno" to ProfileBio(
                role = "DJ / Manipulator",
                tagline = "節能主義者兼獨立作曲家，懶散外表下對音樂格外認真",
                meta = "11月4日｜天蠍座｜151cm｜前 supremacy 貝斯手",
                likes = "白巧克力、能量飲料、遊戲、TCG、動漫漫畫、Pastel*Palettes",
                trivia = "初中曾組樂隊，解散後繼續獨立創作。加入MewType時看似興趣缺缺，卻會觀察隊友的異常並在關鍵時刻幫人理清心結；直播中常玩卡牌和射擊遊戲。"
            ),
            "ritsu" to ProfileBio(
                role = "節奏結他手",
                tagline = "認真坦率的朱葉優等生，鍾愛古典與原聲音樂的結他手",
                meta = "2月7日｜水瓶座｜157cm｜朱葉女子高中高一",
                likes = "壽喜燒、拉麵、明太子、觀鳥、登山、看電影、古典音樂",
                trivia = "曾以「克蕾瑪琪絲」名義活動，經歷過La La La La Girls與妖精花束。她一直想修復與阿拉蕾的舊日關係，大胃王特質後來也被採納進動畫設定。"
            ),
            "arale" to ProfileBio(
                role = "隊長 / 主唱",
                tagline = "熱愛動畫與漫畫的主唱，話很多、很溫柔，也很容易被過去刺痛",
                meta = "8月16日｜獅子座｜154cm｜神田白八馬學院高一",
                likes = "辣食、白飯、蛋包飯、炒麵麵包、動漫、anison、electro swing",
                trivia = "曾以「艾蕾亞」名義擔任La La La La Girls隊長，因被惡意剪輯引發炎上而轉學。加入MewType後起初抗拒開口唱歌，後來因翻唱企劃逐漸找回信心。"
            ),
            "nonoka" to ProfileBio(
                role = "主音結他手",
                tagline = "天真爛漫的麻煩製造者，總用自己的方式把隊友往前推",
                meta = "4月17日｜白羊座｜161cm｜神田白八馬學院高二A班",
                likes = "白飯、燉菜、馬卡龍、草莓糖、羊羹、board game、繪本、日常系動漫",
                trivia = "5歲時因玩具結他彈唱影片走紅，長大後作為主播活動。雖然常因脫線發言引發誤會，但非常在意隊友狀態，曾主動幫助都子和阿拉蕾化解壓力。"
            ),
            "viola" to ProfileBio(
                role = "妖精花束 / 前隊長",
                tagline = "Viola 花語是「真誠」與「小小的幸福」，清純楚楚的少女，柔和笑容下含蓄高雅",
                meta = "朱葉女子高中高二｜聲優：本渡楓｜黑髮·灰金瞳·單丸子頭·貓嘴·美人痣",
                likes = "",
                trivia = "前 La La La La Girls 隊長，因意見不合逼退前隊長後繼任。展現驚人控制欲，藉錄製會議惡意剪輯搞壞阿拉蕾形象，致其遭網暴退隊；後拉攏律與蓓兒、波波組建妖精花束。高中時期持續操控律，拿阿拉蕾的創傷施壓，曾在律直播事故後逼其開反省會。關鍵獨白：「火種燃盡之後會怎麼樣呢？——周圍會燃燒起來！像朋友、家人……MewType什麼的！」"
            )
        ),
        Locale.JA_JP to mapOf(
            "miyako" to ProfileBio(
                role = "キーボーディスト",
                tagline = "「富士見夜子」名義で漫画を連載するキーボーディスト。内気だが情熱は貫き通す",
                meta = "9月19日｜乙女座｜155cm｜神田白八馬学院高2B組",
                likes = "ドーナツ、寿司、『魔法ルル』、生け花、ぬいぐるみと可愛いもの",
                trivia = "普段は学業と週刊連載、バンド活動を両立。手人形「丸くん」をよく身につけている。ネットでの誤解や仕事のストレスで練習中に疲弊したが、ののかとあられの助けで再び立ち直った。"
            ),
            "yuno" to ProfileBio(
                role = "DJ / Manipulator",
                tagline = "省エネ主義者で独立作曲家。気だるげな見た目とは裏腹に音楽には殊更真摯",
                meta = "11月4日｜蠍座｜151cm｜元 supremacy ベーシスト",
                likes = "ホワイトチョコ、エナジードリンク、ゲーム、TCG、アニメ漫画、Pastel*Palettes",
                trivia = "中学時代にバンドを組み、解散後も独創活動を継続。MewType加入時は興味薄げに見えたが、メンバーの異変を観察し重要な瞬間に助言。配信ではカードゲームとシューティングをよくプレイする。"
            ),
            "ritsu" to ProfileBio(
                role = "リズムギタリスト",
                tagline = "真面目で素直な朱葉の優等生。クラシックとアコースティック音楽を愛するギタリスト",
                meta = "2月7日｜水瓶座｜157cm｜朱葉女子高校高1",
                likes = "すき焼き、ラーメン、明太子、バードウォッチング、登山、映画鑑賞、クラシック音楽",
                trivia = "かつて「クレマチス」名義で活動し、La La La La Girlsと妖精花束を経た。あられとの旧い関係を修復したいと願っている。大食いキャラは後にアニメ設定にも採用された。"
            ),
            "arale" to ProfileBio(
                role = "リーダー / ボーカル",
                tagline = "アニメと漫画を愛するボーカリスト。よく喋り、優しく、過去に傷つきやすい",
                meta = "8月16日｜獅子座｜154cm｜神田白八馬学院高1",
                likes = "辛いもの、白飯、オムライス、焼きそばパン、アニメ、アニソン、electro swing",
                trivia = "かつて「エレア」名義でLa La La La Girlsのリーダーを務めたが、悪意ある編集で炎上し転校。MewType加入後は歌うことに抵抗があったが、カバー企画を通じて徐々に自信を取り戻した。"
            ),
            "nonoka" to ProfileBio(
                role = "リードギタリスト",
                tagline = "天真爛漫なトラブルメーカー。自分なりの方法でメンバーを前へ押し推す",
                meta = "4月17日｜牡羊座｜161cm｜神田白八馬学院高2A組",
                likes = "白飯、シチュー、マカロン、イチゴキャンディ、羊羹、ボードゲーム、絵本、日常系アニメ",
                trivia = "5歳の時におもちゃのギターで弾き語りした動画が話題に。成長後は配信者として活動。空回りな発言で誤解を生むことも多いが、メンバーの状態を気遣い、都子とあられのストレス解消を自ら手伝った。"
            ),
            "viola" to ProfileBio(
                role = "妖精花束 / 前リーダー",
                tagline = "Violaの花言葉は「誠実」と「小さな幸せ」。清純で楚楚とした少女、柔らかな笑顔の下に含みと高雅さを宿す",
                meta = "朱葉女子高校高2｜声優：本渡楓｜黒髪·灰金瞳·お団子ヘア·猫口·美人ホクロ",
                likes = "",
                trivia = "元 La La La La Girls リーダー。意見対立で前リーダーを退任させ後任に就く。驚異的な支配欲を見せ、録画会議を悪意ある編集であられのイメージを損ないネット炎上で脱退に追い込み、その後律と蓓兒、波波を勧誘し妖精花束を結成。高校時代も律を操り、あられのトラウマで圧力をかけ、律の配信事故後には反省会を強要。核心の独白：「火種が燃え尽きるとどうなるでしょうか？——周りが燃え上がるの！友達、家族……MewTypeとかね！」"
            )
        )
    )

    /** 各角色 4 语言欢迎语；yuno 走 i18n `selfTalkWelcome` 不在此表。 */
    val welcomeLines: Map<Locale, Map<String, String>> = mapOf(
        Locale.ZH_CN to mapOf(
            "miyako" to "那个……我是藤都子",
            "ritsu" to "你好，我是峰月律",
            "arale" to "呀吼！我是仲町阿拉蕾",
            "nonoka" to "嗨嗨！我是宫永野乃花",
            "viola" to "火种燃尽之后会怎么样呢？"
        ),
        Locale.ZH_TW to mapOf(
            "miyako" to "那個……我是藤都子",
            "ritsu" to "你好，我是峰月律",
            "arale" to "呀吼！我是仲町阿拉蕾",
            "nonoka" to "嗨嗨！我是宮永野乃花",
            "viola" to "火種燃盡之後會怎麼樣呢？"
        ),
        Locale.ZH_HK to mapOf(
            "miyako" to "那個……我是藤都子",
            "ritsu" to "你好，我是峰月律",
            "arale" to "呀吼！我是仲町阿拉蕾",
            "nonoka" to "嗨嗨！我是宮永野乃花",
            "viola" to "火種燃盡之後會怎麼樣呢？"
        ),
        Locale.JA_JP to mapOf(
            "miyako" to "あの……藤都子です",
            "ritsu" to "こんにちは、峰月律です",
            "arale" to "やっほー！仲町あられだよ",
            "nonoka" to "やっほー！宮永ののかだよ",
            "viola" to "火種が燃え尽きるとどうなるでしょうか？"
        )
    )

    /** 备份码 / 跨设备交接说明，6 角色 × 4 语言。 */
    val handoffDescription: Map<Locale, Map<String, String>> = mapOf(
        Locale.ZH_CN to mapOf(
            "miyako" to "藤都子的备份码可在设置中生成，用于跨设备同步她的对话与立绘偏好。",
            "yuno" to "千石由乃的备份码可在设置中生成，用于跨设备同步她的对话与立绘偏好。",
            "ritsu" to "峰月律的备份码可在设置中生成，用于跨设备同步她的对话与立绘偏好。",
            "arale" to "仲町阿拉蕾的备份码可在设置中生成，用于跨设备同步她的对话与立绘偏好。",
            "nonoka" to "宫永野乃花的备份码可在设置中生成，用于跨设备同步她的对话与立绘偏好。",
            "viola" to "薇欧拉的备份码可在设置中生成，用于跨设备同步她的对话与立绘偏好。"
        ),
        Locale.ZH_TW to mapOf(
            "miyako" to "藤都子的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。",
            "yuno" to "千石由乃的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。",
            "ritsu" to "峰月律的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。",
            "arale" to "仲町阿拉蕾的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。",
            "nonoka" to "宮永野乃花的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。",
            "viola" to "薇歐拉的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。"
        ),
        Locale.ZH_HK to mapOf(
            "miyako" to "藤都子的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。",
            "yuno" to "千石由乃的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。",
            "ritsu" to "峰月律的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。",
            "arale" to "仲町阿拉蕾的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。",
            "nonoka" to "宮永野乃花的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。",
            "viola" to "薇歐拉的備份碼可在設定中產生，用於跨裝置同步她的對話與立繪偏好。"
        ),
        Locale.JA_JP to mapOf(
            "miyako" to "藤都子のバックアップコードは設定で生成でき、デバイス間で会話と立ち絵設定を同期できます。",
            "yuno" to "千石由乃のバックアップコードは設定で生成でき、デバイス間で会話と立ち絵設定を同期できます。",
            "ritsu" to "峰月律のバックアップコードは設定で生成でき、デバイス間で会話と立ち絵設定を同期できます。",
            "arale" to "仲町あられのバックアップコードは設定で生成でき、デバイス間で会話と立ち絵設定を同期できます。",
            "nonoka" to "宮永ののかのバックアップコードは設定で生成でき、デバイス間で会話と立ち絵設定を同期できます。",
            "viola" to "ヴィオラのバックアップコードは設定で生成でき、デバイス間で会話と立ち絵設定を同期できます。"
        )
    )
}

/**
 * 返回当前语言下的角色展示名。
 *
 * JA_JP 使用 [ProfileL10nData.displayName] 表中的片假名/汉字空格分词形式；
 * 其他语言回退到规范 [Profile.name]（zh-CN 源，不随语言变化）。
 */
fun profileDisplayName(profile: Profile, locale: Locale = I18n.getLocale()): String {
    if (locale == Locale.JA_JP) {
        return ProfileL10nData.displayName[profile.key] ?: profile.name
    }
    return profile.name
}

/**
 * 返回当前语言下的角色 bio。
 *
 * ZH_TW / ZH_HK / JA_JP 走 [ProfileL10nData.bio] 覆盖表；
 * ZH_CN（或其他未覆盖语言）回退到规范 [Profile.bioZhCn]。
 */
fun profileBio(profile: Profile, locale: Locale = I18n.getLocale()): ProfileBio {
    val localized = ProfileL10nData.bio[locale]?.get(profile.key)
    return localized ?: profile.bioZhCn
}

/**
 * 返回角色专属欢迎语。
 *
 * yuno 统一走 i18n `selfTalkWelcome`（随语言切换）；
 * 其他角色使用 [ProfileL10nData.welcomeLines] 表，按当前语言取值，缺失时回退到 ZH_CN。
 */
fun welcomeTitleForProfile(profile: Profile, locale: Locale = I18n.getLocale()): String {
    if (profile.key == "yuno") {
        return I18n.t("selfTalkWelcome", locale = locale)
    }
    val lines = ProfileL10nData.welcomeLines[locale]
        ?: ProfileL10nData.welcomeLines.getValue(Locale.ZH_CN)
    return lines[profile.key] ?: ""
}

/**
 * 返回角色备份码 / 跨设备交接说明，按当前语言取值，缺失时回退到 ZH_CN。
 */
fun handoffDescriptionForProfile(
    profileKey: String,
    locale: Locale = I18n.getLocale()
): String {
    val lines = ProfileL10nData.handoffDescription[locale]
        ?: ProfileL10nData.handoffDescription.getValue(Locale.ZH_CN)
    return lines[profileKey] ?: ""
}
