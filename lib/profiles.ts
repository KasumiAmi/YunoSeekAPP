// 6 角色数据：与 web 端 app.js profileOptions 保持一致
import { t, getLocale, type Locale } from "./i18n";

export interface Profile {
  name: string;
  key: string;
  avatar: string;
  syu?: string;
  backgroundImage: string;
  themeColor: string;
  themeReadable: string;
  themeContrast: string;
  bio: { role: string; tagline: string; meta: string; likes: string; trivia: string };
}

const R2 = "https://assets.mugendai-bangdream.top";

export const profiles: Profile[] = [
  {
    name: "藤都子",
    key: "miyako",
    avatar: `${R2}/ico/miyako.png?v=20260704-1`,
    syu: `${R2}/ico/syu/miyako.webp?v=20260707-1`,
    backgroundImage: `${R2}/ico/background/img_full_fuji-miyako_01.webp?v=20260708-1`,
    themeColor: "#9977CC",
    themeReadable: "#6D4BA3",
    themeContrast: "#ffffff",
    bio: {
      role: "键盘手",
      tagline: "以「富士见夜子」名义连载漫画的键盘手，害羞却把热爱贯彻到底",
      meta: "9月19日｜处女座｜155cm｜神田白八马学院高二B班",
      likes: "甜甜圈、寿司、《魔法露露》、插花、毛绒玩具与可爱的事物",
      trivia: "平日兼顾学业、周刊连载和乐队活动，常戴着手偶「丸君」。曾因网络误解与工作压力在练习中耗尽精力，后来在野乃花和阿拉蕾的帮助下重新站稳。",
    },
  },
  {
    name: "千石由乃",
    key: "yuno",
    avatar: `${R2}/ico/yuno.png?v=20260704-1`,
    syu: `${R2}/ico/syu/yuno.webp?v=20260707-1`,
    backgroundImage: `${R2}/ico/background/img_full_sengoku-yuno_01.webp?v=20260708-1`,
    themeColor: "#EE5577",
    themeReadable: "#B83C5A",
    themeContrast: "#ffffff",
    bio: {
      role: "DJ / Manipulator",
      tagline: "节能主义者兼独立作曲家，懒散外表下对音乐格外认真",
      meta: "11月4日｜天蝎座｜151cm｜前 supremacy 贝斯手",
      likes: "白巧克力、能量饮料、游戏、TCG、动漫漫画、Pastel*Palettes",
      trivia: "初中曾组乐队，解散后继续独立创作。加入MewType时看似兴趣缺缺，却会观察队友的异常并在关键时刻帮人理清心结；直播中常玩卡牌和射击游戏。",
    },
  },
  {
    name: "峰月律",
    key: "ritsu",
    avatar: `${R2}/ico/Ritsu.png?v=20260704-1`,
    syu: `${R2}/ico/syu/Ritsu.webp?v=20260707-1`,
    backgroundImage: `${R2}/ico/background/img_full_minetsuki-ritsu_01.webp?v=20260708-1`,
    themeColor: "#4477CC",
    themeReadable: "#2E5DA7",
    themeContrast: "#ffffff",
    bio: {
      role: "节奏吉他手",
      tagline: "认真坦率的朱叶优等生，钟爱古典与原声音乐的吉他手",
      meta: "2月7日｜水瓶座｜157cm｜朱叶女子高中高一",
      likes: "寿喜烧、拉面、明太子、观鸟、登山、看电影、古典音乐",
      trivia: "曾以「克蕾玛琪丝」名义活动，经历过La La La La Girls与妖精花束。她一直想修复与阿拉蕾的旧日关系，大胃王特质后来也被采纳进动画设定。",
    },
  },
  {
    name: "仲町阿拉蕾",
    key: "arale",
    avatar: `${R2}/ico/arale.png?v=20260704-1`,
    syu: `${R2}/ico/syu/arale.webp?v=20260707-1`,
    backgroundImage: `${R2}/ico/background/img_full_nakamachi-arale_01.webp?v=20260708-1`,
    themeColor: "#FFEE55",
    themeReadable: "#7C6B00",
    themeContrast: "#2F2900",
    bio: {
      role: "队长 / 主唱",
      tagline: "热爱动画与漫画的主唱，话很多、很温柔，也很容易被过去刺痛",
      meta: "8月16日｜狮子座｜154cm｜神田白八马学院高一",
      likes: "辣食、白饭、蛋包饭、炒面面包、动漫、anison、electro swing",
      trivia: "曾以「艾蕾亚」名义担任La La La La Girls队长，因被恶意剪辑引发炎上而转学。加入MewType后起初抗拒开口唱歌，后来因翻唱企划逐渐找回信心。",
    },
  },
  {
    name: "宫永野乃花",
    key: "nonoka",
    avatar: `${R2}/ico/Nonoka.png?v=20260704-1`,
    syu: `${R2}/ico/syu/Nonoka.webp?v=20260707-1`,
    backgroundImage: `${R2}/ico/background/img_full_miyanaga-nonoka_01.webp?v=20260708-1`,
    themeColor: "#FFBBCC",
    themeReadable: "#A65C72",
    themeContrast: "#4A1F2A",
    bio: {
      role: "主音吉他手",
      tagline: "天真烂漫的麻烦制造者，总用自己的方式把队友往前推",
      meta: "4月17日｜白羊座｜161cm｜神田白八马学院高二A班",
      likes: "白饭、炖菜、马卡龙、草莓糖、羊羹、桌游、绘本、日常系动漫",
      trivia: "5岁时因玩具吉他弹唱视频走红，长大后作为主播活动。虽然常因脱线发言引发误会，但非常在意队友状态，曾主动帮助都子和阿拉蕾化解压力。",
    },
  },
  {
    name: "薇欧拉",
    key: "viola",
    avatar: `${R2}/ico/1783858865423.jpeg`,
    backgroundImage: `${R2}/ico/img_character-main-viola.webp`,
    themeColor: "#4A5342",
    themeReadable: "#3A4234",
    themeContrast: "#ffffff",
    bio: {
      role: "妖精花束 / 前队长",
      tagline: "Viola 花语是「真诚」与「小小的幸福」，清纯楚楚的少女，柔和笑容下含蓄高雅",
      meta: "朱叶女子高中高二｜声优：本渡枫｜黑发·灰金瞳·单丸子头·猫嘴·美人痣",
      likes: "",
      trivia: "前 La La La La Girls 队长，因意见不合逼退前队长后继任。展现惊人控制欲，借录制会议恶意剪辑搞坏阿拉蕾形象，致其遭网暴退队；后拉拢律与蓓儿、波波组建妖精花束。高中时期持续操控律，拿阿拉蕾的创伤施压，曾在律直播事故后逼其开反省会。关键独白：「火种燃尽之后会怎么样呢？——周围会燃烧起来！像朋友、家人……MewType什么的！」",
    },
  },
];

export function getProfile(key: string): Profile | undefined {
  return profiles.find((p) => p.key === key);
}

export function randomProfile(excludeKey?: string): Profile {
  const pool = profiles.filter((p) => p.key !== excludeKey);
  return pool[Math.floor(Math.random() * pool.length)];
}

// ── 角色本地化 ──────────────────────────────────────────────────────────
// 上面 profiles 里的 name / bio 是规范（zh-CN）版本。
//
// 重要：Profile.name 不随语言变化。它会作为 profileName 发给服务端、
// 并持久化进每条消息，切换语言后改写会让历史消息与新消息不一致，
// 也会破坏 profileWelcomeLines 的按名查表。界面展示一律走 profileDisplayName()。
type Bio = Profile["bio"];

const profileL10n: Record<string, Partial<Record<Locale, { displayName?: string; bio?: Bio }>>> = {
  miyako: {
    "zh-TW": {
      bio: {
        role: "鍵盤手",
        tagline: "以「富士見夜子」名義連載漫畫的鍵盤手，害羞卻把熱愛貫徹到底",
        meta: "9月19日｜處女座｜155cm｜神田白八馬學院高二B班",
        likes: "甜甜圈、壽司、《魔法露露》、插花、絨毛玩具與可愛的事物",
        trivia:
          "平日兼顧學業、週刊連載和樂團活動，常戴著手偶「丸君」。曾因網路誤解與工作壓力在練習中耗盡精力，後來在野乃花和阿拉蕾的幫助下重新站穩。",
      },
    },
    "zh-HK": {
      bio: {
        role: "鍵盤手",
        tagline: "以「富士見夜子」名義連載漫畫的鍵盤手，害羞卻把熱愛貫徹到底",
        meta: "9月19日｜處女座｜155cm｜神田白八馬學院高二B班",
        likes: "冬甩、壽司、《魔法露露》、插花、毛絨玩具與可愛的事物",
        trivia:
          "平日兼顧學業、週刊連載和樂隊活動，常戴著手偶「丸君」。曾因網絡誤解與工作壓力在練習中耗盡精力，後來在野乃花和阿拉蕾的幫助下重新站穩。",
      },
    },
    "ja-JP": {
      displayName: "藤 都子",
      bio: {
        role: "キーボード",
        tagline: "「富士見夜子」名義で漫画を連載するキーボーディスト。恥ずかしがり屋だけど、好きなことは貫き通す",
        meta: "9月19日｜おとめ座｜155cm｜神田白八馬学院 2年B組",
        likes: "ドーナツ、寿司、『魔法のルル』、生け花、ぬいぐるみ、かわいいもの",
        trivia:
          "学業と週刊連載、バンド活動を両立する日々。いつも手人形の「丸くん」を連れている。ネットでの誤解と仕事のプレッシャーで練習中に力尽きたこともあるが、ののかとあられの支えで立ち直った。",
      },
    },
  },
  yuno: {
    "zh-TW": {
      bio: {
        role: "DJ / Manipulator",
        tagline: "節能主義者兼獨立作曲家，慵懶外表下對音樂格外認真",
        meta: "11月4日｜天蠍座｜151cm｜前 supremacy 貝斯手",
        likes: "白巧克力、能量飲料、遊戲、TCG、動漫漫畫、Pastel*Palettes",
        trivia:
          "國中曾組樂團，解散後繼續獨立創作。加入 MewType 時看似興趣缺缺，卻會觀察隊友的異常並在關鍵時刻幫人理清心結；直播中常玩卡牌和射擊遊戲。",
      },
    },
    "zh-HK": {
      bio: {
        role: "DJ / Manipulator",
        tagline: "節能主義者兼獨立作曲家，慵懶外表下對音樂格外認真",
        meta: "11月4日｜天蠍座｜151cm｜前 supremacy 低音結他手",
        likes: "白巧克力、能量飲品、遊戲、TCG、動漫漫畫、Pastel*Palettes",
        trivia:
          "初中曾組樂隊，解散後繼續獨立創作。加入 MewType 時看似興趣缺缺，卻會觀察隊友的異常並在關鍵時刻幫人理清心結；直播中常玩卡牌和射擊遊戲。",
      },
    },
    "ja-JP": {
      displayName: "千石 由乃",
      bio: {
        role: "DJ / マニピュレーター",
        tagline: "省エネ主義の宅録コンポーザー。気だるげな見た目とは裏腹に、音楽にはとことん真剣",
        meta: "11月4日｜さそり座｜151cm｜元 supremacy ベーシスト",
        likes: "ホワイトチョコ、エナジードリンク、ゲーム、TCG、アニメ・漫画、Pastel*Palettes",
        trivia:
          "中学時代に組んだバンドは解散し、その後は個人で制作を続けている。MewType 加入時は興味なさげに見えて、メンバーの異変にはよく気づき、ここぞという場面で心のもつれを解いてくれる。配信ではカードゲームやシューティングをよく遊ぶ。",
      },
    },
  },
  ritsu: {
    "zh-TW": {
      bio: {
        role: "節奏吉他手",
        tagline: "認真坦率的朱葉優等生，鍾愛古典與原聲音樂的吉他手",
        meta: "2月7日｜水瓶座｜157cm｜朱葉女子高中高一",
        likes: "壽喜燒、拉麵、明太子、賞鳥、登山、看電影、古典音樂",
        trivia:
          "曾以「克蕾瑪琪絲」名義活動，經歷過 La La La La Girls 與妖精花束。她一直想修復與阿拉蕾的舊日關係，大胃王特質後來也被採納進動畫設定。",
      },
    },
    "zh-HK": {
      bio: {
        role: "節奏結他手",
        tagline: "認真坦率的朱葉優等生，鍾愛古典與原聲音樂的結他手",
        meta: "2月7日｜水瓶座｜157cm｜朱葉女子高中中四",
        likes: "壽喜燒、拉麵、明太子、觀鳥、行山、看電影、古典音樂",
        trivia:
          "曾以「克蕾瑪琪絲」名義活動，經歷過 La La La La Girls 與妖精花束。她一直想修復與阿拉蕾的舊日關係，大胃王特質後來也被採納進動畫設定。",
      },
    },
    "ja-JP": {
      displayName: "峰月 律",
      bio: {
        role: "リズムギター",
        tagline: "生真面目でまっすぐな朱葉の優等生。クラシックとアコースティックを愛するギタリスト",
        meta: "2月7日｜みずがめ座｜157cm｜朱葉女子高校 1年",
        likes: "すき焼き、ラーメン、明太子、バードウォッチング、登山、映画鑑賞、クラシック音楽",
        trivia:
          "かつて「クレマチス」名義で活動し、La La La La Girls と妖精花束を経験。あられとの昔の関係をずっと修復したいと思っている。大食いという設定は後にアニメ版にも採用された。",
      },
    },
  },
  arale: {
    "zh-TW": {
      bio: {
        role: "隊長 / 主唱",
        tagline: "熱愛動畫與漫畫的主唱，話很多、很溫柔，也很容易被過去刺痛",
        meta: "8月16日｜獅子座｜154cm｜神田白八馬學院高一",
        likes: "辣食、白飯、蛋包飯、炒麵麵包、動漫、anison、electro swing",
        trivia:
          "曾以「艾蕾亞」名義擔任 La La La La Girls 隊長，因被惡意剪輯引發炎上而轉學。加入 MewType 後起初抗拒開口唱歌，後來因翻唱企劃逐漸找回信心。",
      },
    },
    "zh-HK": {
      bio: {
        role: "隊長 / 主音",
        tagline: "熱愛動畫與漫畫的主音，話很多、很溫柔，也很容易被過去刺痛",
        meta: "8月16日｜獅子座｜154cm｜神田白八馬學院中四",
        likes: "辣食、白飯、蛋包飯、炒麵麵包、動漫、anison、electro swing",
        trivia:
          "曾以「艾蕾亞」名義擔任 La La La La Girls 隊長，因被惡意剪輯引發炎上而轉校。加入 MewType 後起初抗拒開口唱歌，後來因翻唱企劃逐漸找回信心。",
      },
    },
    "ja-JP": {
      displayName: "仲町 あられ",
      bio: {
        role: "リーダー / ボーカル",
        tagline: "アニメと漫画が大好きなボーカル。おしゃべりで優しくて、過去にはまだ少し痛むところがある",
        meta: "8月16日｜しし座｜154cm｜神田白八馬学院 1年",
        likes: "辛いもの、白ごはん、オムライス、焼きそばパン、アニメ、アニソン、エレクトロスウィング",
        trivia:
          "かつて「エレア」名義で La La La La Girls のリーダーを務めたが、悪意ある切り抜きで炎上し転校。MewType 加入当初は歌うことを拒んでいたが、カバー企画を通して少しずつ自信を取り戻していった。",
      },
    },
  },
  nonoka: {
    "zh-TW": {
      displayName: "宮永野乃花",
      bio: {
        role: "主奏吉他手",
        tagline: "天真爛漫的麻煩製造者，總用自己的方式把隊友往前推",
        meta: "4月17日｜牡羊座｜161cm｜神田白八馬學院高二A班",
        likes: "白飯、燉菜、馬卡龍、草莓糖、羊羹、桌遊、繪本、日常系動漫",
        trivia:
          "5歲時因玩具吉他彈唱影片走紅，長大後作為實況主活動。雖然常因脫線發言引發誤會，但非常在意隊友狀態，曾主動幫助都子和阿拉蕾化解壓力。",
      },
    },
    "zh-HK": {
      displayName: "宮永野乃花",
      bio: {
        role: "主音結他手",
        tagline: "天真爛漫的麻煩製造者，總用自己的方式把隊友往前推",
        meta: "4月17日｜白羊座｜161cm｜神田白八馬學院中五",
        likes: "白飯、燉菜、馬卡龍、士多啤梨糖、羊羹、桌遊、繪本、日常系動漫",
        trivia:
          "5歲時因玩具結他彈唱影片走紅，長大後作為主播活動。雖然常因甩漏發言引發誤會，但非常在意隊友狀態，曾主動幫助都子和阿拉蕾化解壓力。",
      },
    },
    "ja-JP": {
      displayName: "宮永 ののか",
      bio: {
        role: "リードギター",
        tagline: "天真爛漫なトラブルメーカー。いつも自分なりのやり方で仲間の背中を押す",
        meta: "4月17日｜おひつじ座｜161cm｜神田白八馬学院 2年A組",
        likes: "白ごはん、シチュー、マカロン、いちご飴、羊羹、ボードゲーム、絵本、日常系アニメ",
        trivia:
          "5歳のとき、おもちゃのギターでの弾き語り動画がバズり、成長してからは配信者として活動。天然な発言で誤解を招くこともあるが、仲間の様子には人一倍敏感で、都子とあられのプレッシャーを解きほぐしたこともある。",
      },
    },
  },
  viola: {
    "zh-TW": {
      displayName: "薇歐拉",
      bio: {
        role: "妖精花束 / 前隊長",
        tagline: "Viola 花語是「真誠」與「小小的幸福」，清純楚楚的少女，柔和笑容下含蓄高雅",
        meta: "朱葉女子高中高二｜聲優：本渡楓｜黑髮·灰金瞳·單丸子頭·貓嘴·美人痣",
        likes: "",
        trivia:
          "前 La La La La Girls 隊長，因意見不合逼退前隊長後繼任。展現驚人控制欲，藉錄製會議惡意剪輯搞壞阿拉蕾形象，致其遭網路霸凌退隊；後拉攏律與蓓兒、波波組建妖精花束。高中時期持續操控律，拿阿拉蕾的創傷施壓，曾在律直播事故後逼其開反省會。關鍵獨白：「火種燃盡之後會怎麼樣呢？——周圍會燃燒起來！像朋友、家人……MewType 什麼的！」",
      },
    },
    "zh-HK": {
      displayName: "薇歐拉",
      bio: {
        role: "妖精花束 / 前隊長",
        tagline: "Viola 花語是「真誠」與「小小的幸福」，清純楚楚的少女，柔和笑容下含蓄高雅",
        meta: "朱葉女子高中中五｜聲優：本渡楓｜黑髮·灰金瞳·單丸子頭·貓嘴·美人痣",
        likes: "",
        trivia:
          "前 La La La La Girls 隊長，因意見不合逼退前隊長後繼任。展現驚人控制欲，藉錄製會議惡意剪輯搞壞阿拉蕾形象，致其遭網絡欺凌退隊；後拉攏律與蓓兒、波波組建妖精花束。高中時期持續操控律，拿阿拉蕾的創傷施壓，曾在律直播事故後逼其開反省會。關鍵獨白：「火種燃盡之後會怎麼樣呢？——周圍會燃燒起來！像朋友、家人……MewType 什麼的！」",
      },
    },
    "ja-JP": {
      displayName: "ヴィオラ",
      bio: {
        role: "妖精花束 / 前リーダー",
        tagline: "ヴィオラの花言葉は「誠実」と「ささやかな幸せ」。清楚可憐な少女で、柔らかな笑みの奥に慎ましい気品を湛える",
        meta: "朱葉女子高校 2年｜声優：本渡楓｜黒髪・灰金の瞳・お団子ヘア・猫口・泣きぼくろ",
        likes: "",
        trivia:
          "元 La La La La Girls のリーダー。意見の対立から前リーダーを追い出して後を継いだ。並外れた支配欲を見せ、収録会議の映像を悪意ある形で切り取ってあられの印象を貶め、炎上・脱退に追い込む。その後、律とベル、ポポを引き入れて妖精花束を結成した。高校時代も律を操り続け、あられの傷を持ち出して圧をかけ、律の配信事故のあとには反省会を強要した。象徴的な独白：「火種が燃え尽きるとどうなるでしょうか？——周りが燃え上がるんです！ 友達とか、家族とか……MewType とか！」",
      },
    },
  },
};

/** 界面展示用的角色名（规范名 profile.name 不变，仅展示层本地化） */
export function profileDisplayName(profile: Profile): string {
  return profileL10n[profile.key]?.[getLocale()]?.displayName ?? profile.name;
}

/** 当前语言下的角色档案文本 */
export function profileBio(profile: Profile): Bio {
  return profileL10n[profile.key]?.[getLocale()]?.bio ?? profile.bio;
}

// 各角色引继码说明文案（与 web 端 app.js handoffPersonaLines.*.description 对齐）
// 用于引继码页的说明文字，按当前角色 + 当前语言切换
const handoffDescriptionLines: Record<Locale, Record<string, string>> = {
  "zh-CN": {
    yuno: "这串短码会保存你的聊天记录。换设备时输入它就能接上原来的对话，别随手丢给别人。",
    miyako: "这串短码可以在新设备上取回聊天记录。那个……请像保管丸君一样，别让别人看到。",
    ritsu: "这串短码用于恢复聊天记录。换设备前请确认已经同步，并妥善保存。",
    arale: "这是把聊天记录带到新设备的小暗号！很方便，但也要好好藏起来，不能随便给别人看哦。",
    nonoka: "这串短码超方便！换设备时输入它，聊天记录就能咻地回来。记得别给陌生人看哦。",
    viola: "这串短码会保存你的聊天记录。换设备时输入它就能接上原来的对话，别随手丢给别人。",
  },
  "zh-TW": {
    yuno: "這串短碼會保存你的聊天記錄。換裝置時輸入它就能接上原來的對話，別隨手丟給別人。",
    miyako: "這串短碼可以在新裝置上取回聊天記錄。那個……請像保管丸君一樣，別讓別人看到。",
    ritsu: "這串短碼用於復原聊天記錄。換裝置前請確認已經同步，並妥善保存。",
    arale: "這是把聊天記錄帶到新裝置的小暗號！很方便，但也要好好藏起來，不能隨便給別人看喔。",
    nonoka: "這串短碼超方便！換裝置時輸入它，聊天記錄就能咻地回來。記得別給陌生人看喔。",
    viola: "這串短碼會保存你的聊天記錄。換裝置時輸入它就能接上原來的對話，別隨手丟給別人。",
  },
  "zh-HK": {
    yuno: "這串短碼會保存你的聊天記錄。換裝置時輸入它就能接上原來的對話，別隨手俾別人。",
    miyako: "這串短碼可以喺新裝置上取回聊天記錄。那個……請像保管丸君一樣，別讓別人看到。",
    ritsu: "這串短碼用於復原聊天記錄。換裝置前請確認已經同步，並妥善保存。",
    arale: "這是把聊天記錄帶到新裝置的小暗號！好方便，但都要好好收埋，唔可以隨便俾人睇㗎。",
    nonoka: "這串短碼超方便！換裝置時輸入它，聊天記錄就會咻一聲返嚟。記住別俾陌生人睇喔。",
    viola: "這串短碼會保存你的聊天記錄。換裝置時輸入它就能接上原來的對話，別隨手俾別人。",
  },
  "ja-JP": {
    yuno: "この短いコードにチャット履歴が紐づいてる。端末を変えたときに入力すれば元の会話に戻れるよ。人には気軽に渡さないでね。",
    miyako: "このコードがあれば、新しい端末でもチャット履歴を取り戻せます。あの……丸くんを預かるときみたいに、他の人には見せないでくださいね。",
    ritsu: "チャット履歴の復元に使うコードです。端末を変える前に同期を済ませて、大切に保管してください。",
    arale: "チャット履歴を新しい端末に持っていくための合言葉だよ！便利だけど、ちゃんと隠しておいてね。誰かに見せちゃダメだよ？",
    nonoka: "このコード超べんり！新しい端末で入力したら、チャット履歴がシュッて戻ってくるの。知らない人には見せちゃダメだよ〜。",
    viola: "この短いコードにはチャット履歴が保存されます。端末を変えるときに入力すれば元の会話に戻れます。誰かに軽々しく渡さないでくださいね。",
  },
};

export function handoffDescriptionForProfile(profileKey: string): string {
  const table = handoffDescriptionLines[getLocale()] ?? handoffDescriptionLines["zh-CN"];
  return table[profileKey] || table.yuno;
}

// 各角色专属欢迎语（与 web 端 app.js profileWelcomeLines 对齐；千石由乃走 selfTalkWelcome）
// 按 profile.key 索引（不用 profile.name：规范名是简体中文，繁体/日语下按名查表会全部落空）
const profileWelcomeLines: Record<Locale, Record<string, string>> = {
  "zh-CN": {
    miyako: "那个……我是藤都子",
    ritsu: "你好，我是峰月律",
    arale: "呀吼！我是仲町阿拉蕾",
    nonoka: "嗨嗨！我是宫永野乃花",
    viola: "火种燃尽之后会怎么样呢？",
  },
  "zh-TW": {
    miyako: "那個……我是藤都子",
    ritsu: "你好，我是峰月律",
    arale: "呀吼！我是仲町阿拉蕾",
    nonoka: "嗨嗨！我是宮永野乃花",
    viola: "火種燃盡之後會怎麼樣呢？",
  },
  "zh-HK": {
    miyako: "那個……我是藤都子",
    ritsu: "你好，我是峰月律",
    arale: "呀吼！我是仲町阿拉蕾",
    nonoka: "嗨嗨！我是宮永野乃花",
    viola: "火種燃盡之後會怎麼樣呢？",
  },
  "ja-JP": {
    miyako: "あの……藤都子です",
    ritsu: "こんにちは、峰月律です",
    arale: "やっほー！仲町あられだよ",
    nonoka: "やっほー！宮永ののかだよ",
    viola: "火種が燃え尽きるとどうなるでしょうか？",
  },
};

/**
 * 返回当前角色的欢迎标题（与 web 端 app.js welcomeTitleForProfile 对齐）。
 * 千石由乃 → selfTalkWelcome；其他角色 → profileWelcomeLines 中的专属欢迎语；
 * 找不到时回退到通用 `welcome`。
 */
export function welcomeTitleForProfile(profile: Profile): string {
  if (profile.key === "yuno") return t("selfTalkWelcome");
  const line = profileWelcomeLines[getLocale()]?.[profile.key];
  if (line) return line;
  return t("welcome");
}
