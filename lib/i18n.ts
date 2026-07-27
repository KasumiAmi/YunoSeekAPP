// i18n：4 语言本地化（zh-CN / zh-HK / zh-TW / ja-JP 全量覆盖）
//
// 设计要点：
//   1. t(key, params) 支持 {name} 占位插值，调用点不再手写 .replace()
//   2. setLocale 触发订阅回调 → useLocale() 让组件重渲染（模块级变量本身不是 React 状态）
//   3. dateLocale() 统一日期/数字格式区域，避免港台用户拿到 zh-CN 格式
//   4. zh-HK 使用港式词汇（設定/搜尋/訊息/網絡/樂隊），不是 zh-CN 的简繁字形转换
//      zh-TW 使用台式词汇（設定/搜尋/訊息/網路/樂團）
import { useSyncExternalStore } from "react";

export type Locale = "zh-CN" | "zh-HK" | "zh-TW" | "ja-JP";

export const LOCALES: Locale[] = ["zh-CN", "zh-HK", "zh-TW", "ja-JP"];

/** 语言选择器展示名（各语言用自己的写法，不随当前 locale 变化） */
export const LOCALE_LABELS: Record<Locale, string> = {
  "zh-CN": "简体中文",
  "zh-HK": "繁體中文（港）",
  "zh-TW": "繁體中文（台）",
  "ja-JP": "日本語",
};

type Entry = Record<Locale, string>;

const dict: Record<string, Entry> = {
  // ── 通用 ──────────────────────────────────────────────
  appName: { "zh-CN": "YunoSeek", "zh-HK": "YunoSeek", "zh-TW": "YunoSeek", "ja-JP": "YunoSeek" },
  confirm: { "zh-CN": "确定", "zh-HK": "確定", "zh-TW": "確定", "ja-JP": "決定" },
  cancel: { "zh-CN": "取消", "zh-HK": "取消", "zh-TW": "取消", "ja-JP": "キャンセル" },
  close: { "zh-CN": "关闭", "zh-HK": "關閉", "zh-TW": "關閉", "ja-JP": "閉じる" },
  ok: { "zh-CN": "好的", "zh-HK": "好的", "zh-TW": "好的", "ja-JP": "OK" },
  tip: { "zh-CN": "提示", "zh-HK": "提示", "zh-TW": "提示", "ja-JP": "お知らせ" },
  unknown: { "zh-CN": "未知", "zh-HK": "未知", "zh-TW": "未知", "ja-JP": "不明" },
  generating: { "zh-CN": "正在生成...", "zh-HK": "正在生成...", "zh-TW": "正在產生...", "ja-JP": "生成中..." },
  tryAgainLater: { "zh-CN": "请稍后重试", "zh-HK": "請稍後重試", "zh-TW": "請稍後重試", "ja-JP": "しばらくしてから再試行してください" },

  // ── 聊天 ──────────────────────────────────────────────
  newChat: { "zh-CN": "开启新对话", "zh-HK": "開始新對話", "zh-TW": "開始新對話", "ja-JP": "新しい会話" },
  send: { "zh-CN": "发送", "zh-HK": "傳送", "zh-TW": "傳送", "ja-JP": "送信" },
  attach: { "zh-CN": "添加附件", "zh-HK": "新增附件", "zh-TW": "新增附件", "ja-JP": "添付" },
  camera: { "zh-CN": "拍照", "zh-HK": "拍照", "zh-TW": "拍照", "ja-JP": "カメラ" },
  gallery: { "zh-CN": "相册", "zh-HK": "相簿", "zh-TW": "相簿", "ja-JP": "ギャラリー" },
  inputPlaceholder: { "zh-CN": "发消息", "zh-HK": "傳訊息", "zh-TW": "傳訊息", "ja-JP": "メッセージを入力" },
  thinking: { "zh-CN": "思考中", "zh-HK": "思考中", "zh-TW": "思考中", "ja-JP": "思考中" },
  thinkingEllipsis: { "zh-CN": "思考中...", "zh-HK": "思考中...", "zh-TW": "思考中...", "ja-JP": "思考中..." },
  deepThought: { "zh-CN": "深度思考", "zh-HK": "深度思考", "zh-TW": "深度思考", "ja-JP": "深い思考" },
  visionMode: { "zh-CN": "识图模式", "zh-HK": "識圖模式", "zh-TW": "辨識圖片", "ja-JP": "画像認識" },
  webSearch: { "zh-CN": "智能搜索", "zh-HK": "智能搜尋", "zh-TW": "智慧搜尋", "ja-JP": "ウェブ検索" },
  search: { "zh-CN": "搜索", "zh-HK": "搜尋", "zh-TW": "搜尋", "ja-JP": "検索" },
  searchResults: { "zh-CN": "搜索结果", "zh-HK": "搜尋結果", "zh-TW": "搜尋結果", "ja-JP": "検索結果" },
  searchedPages: {
    "zh-CN": "已搜索到 {n} 个网页",
    "zh-HK": "已搜尋到 {n} 個網頁",
    "zh-TW": "已搜尋到 {n} 個網頁",
    "ja-JP": "{n} 件のウェブページを検索しました",
  },
  reasoningEffort: { "zh-CN": "思考强度", "zh-HK": "思考強度", "zh-TW": "思考強度", "ja-JP": "思考の深さ" },
  low: { "zh-CN": "低", "zh-HK": "低", "zh-TW": "低", "ja-JP": "低" },
  medium: { "zh-CN": "中", "zh-HK": "中", "zh-TW": "中", "ja-JP": "中" },
  high: { "zh-CN": "高", "zh-HK": "高", "zh-TW": "高", "ja-JP": "高" },
  error: { "zh-CN": "出错了", "zh-HK": "發生錯誤", "zh-TW": "發生錯誤", "ja-JP": "エラーが発生しました" },
  retry: { "zh-CN": "重试", "zh-HK": "重試", "zh-TW": "重試", "ja-JP": "再試行" },
  stop: { "zh-CN": "停止", "zh-HK": "停止", "zh-TW": "停止", "ja-JP": "停止" },
  copy: { "zh-CN": "复制", "zh-HK": "複製", "zh-TW": "複製", "ja-JP": "コピー" },
  copied: { "zh-CN": "已复制", "zh-HK": "已複製", "zh-TW": "已複製", "ja-JP": "コピーしました" },
  edit: { "zh-CN": "编辑", "zh-HK": "編輯", "zh-TW": "編輯", "ja-JP": "編集" },
  regenerate: { "zh-CN": "重新生成", "zh-HK": "重新生成", "zh-TW": "重新產生", "ja-JP": "再生成" },

  // 相机/相册权限
  permissionDenied: { "zh-CN": "权限不足", "zh-HK": "權限不足", "zh-TW": "權限不足", "ja-JP": "権限がありません" },
  cameraPermissionHint: {
    "zh-CN": "需要相机权限才能拍照",
    "zh-HK": "需要相機權限才能拍照",
    "zh-TW": "需要相機權限才能拍照",
    "ja-JP": "写真を撮るにはカメラの権限が必要です",
  },
  galleryPermissionHint: {
    "zh-CN": "需要相册权限才能选择图片",
    "zh-HK": "需要相簿權限才能選擇圖片",
    "zh-TW": "需要相簿權限才能選擇圖片",
    "ja-JP": "画像を選ぶにはギャラリーの権限が必要です",
  },

  // ── 侧栏 ──────────────────────────────────────────────
  history: { "zh-CN": "历史对话", "zh-HK": "歷史對話", "zh-TW": "歷史對話", "ja-JP": "会話履歴" },
  searchConversationPlaceholder: {
    "zh-CN": "搜索对话内容...",
    "zh-HK": "搜尋對話內容...",
    "zh-TW": "搜尋對話內容...",
    "ja-JP": "会話を検索...",
  },
  noConversations: { "zh-CN": "暂无对话", "zh-HK": "暫無對話", "zh-TW": "暫無對話", "ja-JP": "会話がありません" },
  groupToday: { "zh-CN": "今天", "zh-HK": "今天", "zh-TW": "今天", "ja-JP": "今日" },
  groupWeek: { "zh-CN": "7 天内", "zh-HK": "7 天內", "zh-TW": "7 天內", "ja-JP": "過去 7 日間" },
  groupMonth: { "zh-CN": "30 天内", "zh-HK": "30 天內", "zh-TW": "30 天內", "ja-JP": "過去 30 日間" },
  groupOlder: { "zh-CN": "更早", "zh-HK": "更早", "zh-TW": "更早", "ja-JP": "それ以前" },
  delete: { "zh-CN": "删除", "zh-HK": "刪除", "zh-TW": "刪除", "ja-JP": "削除" },
  rename: { "zh-CN": "重命名", "zh-HK": "重新命名", "zh-TW": "重新命名", "ja-JP": "名前を変更" },
  pin: { "zh-CN": "置顶", "zh-HK": "置頂", "zh-TW": "置頂", "ja-JP": "ピン留め" },
  unpin: { "zh-CN": "取消置顶", "zh-HK": "取消置頂", "zh-TW": "取消置頂", "ja-JP": "ピン留めを解除" },
  deleteConversationConfirm: {
    "zh-CN": "确定删除此对话？此操作不可撤销。",
    "zh-HK": "確定刪除此對話？此操作無法復原。",
    "zh-TW": "確定刪除此對話？此操作無法復原。",
    "ja-JP": "この会話を削除しますか？この操作は取り消せません。",
  },
  archiveShort: { "zh-CN": "档案", "zh-HK": "檔案", "zh-TW": "檔案", "ja-JP": "アーカイブ" },
  webVersion: { "zh-CN": "Web 版", "zh-HK": "Web 版", "zh-TW": "Web 版", "ja-JP": "Web 版" },
  currentHandoffHint: {
    "zh-CN": "当前引继码 · 点击进入管理",
    "zh-HK": "目前引繼碼 · 點擊進入管理",
    "zh-TW": "目前引繼碼 · 點擊進入管理",
    "ja-JP": "現在の引き継ぎコード · タップで管理",
  },
  syncing: { "zh-CN": "同步中...", "zh-HK": "同步中...", "zh-TW": "同步中...", "ja-JP": "同期中..." },
  syncSessions: { "zh-CN": "同步会话", "zh-HK": "同步對話", "zh-TW": "同步對話", "ja-JP": "会話を同期" },
  synced: { "zh-CN": "已同步", "zh-HK": "已同步", "zh-TW": "已同步", "ja-JP": "同期しました" },
  syncFailed: { "zh-CN": "同步失败", "zh-HK": "同步失敗", "zh-TW": "同步失敗", "ja-JP": "同期に失敗しました" },

  // ── 设置 ──────────────────────────────────────────────
  settings: { "zh-CN": "设置", "zh-HK": "設定", "zh-TW": "設定", "ja-JP": "設定" },
  theme: { "zh-CN": "主题", "zh-HK": "主題", "zh-TW": "主題", "ja-JP": "テーマ" },
  themeDark: { "zh-CN": "深色", "zh-HK": "深色", "zh-TW": "深色", "ja-JP": "ダーク" },
  themeLight: { "zh-CN": "浅色", "zh-HK": "淺色", "zh-TW": "淺色", "ja-JP": "ライト" },
  themeSystem: { "zh-CN": "跟随系统", "zh-HK": "跟隨系統", "zh-TW": "跟隨系統", "ja-JP": "システムに従う" },
  language: { "zh-CN": "语言", "zh-HK": "語言", "zh-TW": "語言", "ja-JP": "言語" },
  serviceStatus: { "zh-CN": "服务状态", "zh-HK": "服務狀態", "zh-TW": "服務狀態", "ja-JP": "サービス状態" },
  connectivity: { "zh-CN": "连通性", "zh-HK": "連線狀態", "zh-TW": "連線狀態", "ja-JP": "接続状況" },
  latency: { "zh-CN": "延迟", "zh-HK": "延遲", "zh-TW": "延遲", "ja-JP": "レイテンシ" },
  connected: { "zh-CN": "已连接", "zh-HK": "已連線", "zh-TW": "已連線", "ja-JP": "接続済み" },
  disconnected: { "zh-CN": "未连接", "zh-HK": "未連線", "zh-TW": "未連線", "ja-JP": "未接続" },
  routePrimary: { "zh-CN": "主路由", "zh-HK": "主要路由", "zh-TW": "主要路由", "ja-JP": "メインルート" },
  routeFallback: { "zh-CN": "备用路由", "zh-HK": "備用路由", "zh-TW": "備用路由", "ja-JP": "バックアップルート" },
  routeOutage: { "zh-CN": "通道中断", "zh-HK": "通道中斷", "zh-TW": "通道中斷", "ja-JP": "チャネル不通" },
  routeChecking: { "zh-CN": "检测中", "zh-HK": "偵測中", "zh-TW": "偵測中", "ja-JP": "確認中" },

  // 自定义 API
  customApi: { "zh-CN": "自定义 API", "zh-HK": "自訂 API", "zh-TW": "自訂 API", "ja-JP": "カスタム API" },
  enableCustomApi: { "zh-CN": "启用自定义接口", "zh-HK": "啟用自訂介面", "zh-TW": "啟用自訂介面", "ja-JP": "カスタム API を有効化" },
  customApiHint: {
    "zh-CN": "启用后聊天请求将通过服务端代理转发到你配置的接口，绕过内置模型",
    "zh-HK": "啟用後，聊天請求會經由伺服器代理轉發至你設定的介面，繞過內建模型",
    "zh-TW": "啟用後，聊天請求會經由伺服器代理轉發至你設定的介面，繞過內建模型",
    "ja-JP": "有効にすると、チャットのリクエストはサーバー経由で指定の API に転送され、内蔵モデルを使用しません",
  },
  apiFormat: { "zh-CN": "接口格式", "zh-HK": "介面格式", "zh-TW": "介面格式", "ja-JP": "API 形式" },
  model: { "zh-CN": "模型", "zh-HK": "模型", "zh-TW": "模型", "ja-JP": "モデル" },
  fetchModels: { "zh-CN": "获取模型", "zh-HK": "取得模型", "zh-TW": "取得模型", "ja-JP": "モデルを取得" },
  fillBaseUrlAndKey: {
    "zh-CN": "请先填写 Base URL 和 API Key",
    "zh-HK": "請先填寫 Base URL 和 API Key",
    "zh-TW": "請先填寫 Base URL 和 API Key",
    "ja-JP": "先に Base URL と API Key を入力してください",
  },
  noModelsFound: {
    "zh-CN": "未获取到可用模型，请检查 Base URL 和 API Key 是否正确",
    "zh-HK": "未取得可用模型，請檢查 Base URL 和 API Key 是否正確",
    "zh-TW": "未取得可用模型，請檢查 Base URL 和 API Key 是否正確",
    "ja-JP": "利用可能なモデルを取得できません。Base URL と API Key を確認してください",
  },
  availableModels: { "zh-CN": "可用模型", "zh-HK": "可用模型", "zh-TW": "可用模型", "ja-JP": "利用可能なモデル" },
  modelsCount: {
    "zh-CN": "共 {n} 个模型：",
    "zh-HK": "共 {n} 個模型：",
    "zh-TW": "共 {n} 個模型：",
    "ja-JP": "モデル {n} 件：",
  },
  modelsMore: { "zh-CN": "... 等 {n} 个", "zh-HK": "... 等 {n} 個", "zh-TW": "... 等 {n} 個", "ja-JP": "... 他 {n} 件" },
  useModel: { "zh-CN": "使用: {m}", "zh-HK": "使用：{m}", "zh-TW": "使用：{m}", "ja-JP": "使用: {m}" },
  fetchFailed: { "zh-CN": "获取失败", "zh-HK": "取得失敗", "zh-TW": "取得失敗", "ja-JP": "取得に失敗しました" },

  // ── 更新 ──────────────────────────────────────────────
  checkUpdate: { "zh-CN": "检查更新", "zh-HK": "檢查更新", "zh-TW": "檢查更新", "ja-JP": "アップデートを確認" },
  restartToApply: { "zh-CN": "重启生效", "zh-HK": "重新啟動生效", "zh-TW": "重新啟動生效", "ja-JP": "再起動で適用" },
  newVersionAvailable: { "zh-CN": "新版本可用", "zh-HK": "有新版本", "zh-TW": "有新版本", "ja-JP": "新しいバージョンがあります" },
  upToDate: { "zh-CN": "已是最新", "zh-HK": "已是最新", "zh-TW": "已是最新", "ja-JP": "最新です" },
  upToDateMessage: {
    "zh-CN": "当前已是最新版本",
    "zh-HK": "目前已是最新版本",
    "zh-TW": "目前已是最新版本",
    "ja-JP": "すでに最新バージョンです",
  },
  mustUpdate: { "zh-CN": "必须更新", "zh-HK": "必須更新", "zh-TW": "必須更新", "ja-JP": "アップデートが必要です" },
  newVersionFound: { "zh-CN": "发现新版本", "zh-HK": "發現新版本", "zh-TW": "發現新版本", "ja-JP": "新しいバージョン" },
  newVersionMessage: {
    "zh-CN": "新版本 {v} 可用",
    "zh-HK": "新版本 {v} 已推出",
    "zh-TW": "新版本 {v} 已推出",
    "ja-JP": "新しいバージョン {v} が利用可能です",
  },
  downloadNow: { "zh-CN": "立即下载", "zh-HK": "立即下載", "zh-TW": "立即下載", "ja-JP": "今すぐダウンロード" },
  later: { "zh-CN": "稍后", "zh-HK": "稍後", "zh-TW": "稍後", "ja-JP": "あとで" },
  updateReady: { "zh-CN": "更新已就绪", "zh-HK": "更新已就緒", "zh-TW": "更新已就緒", "ja-JP": "アップデートの準備ができました" },
  otaReadyMessage: {
    "zh-CN": "热更新已下载，点击下方按钮立即重启应用",
    "zh-HK": "熱更新已下載，點擊下方按鈕立即重新啟動應用程式",
    "zh-TW": "熱更新已下載，點擊下方按鈕立即重新啟動應用程式",
    "ja-JP": "アップデートをダウンロードしました。下のボタンでアプリを再起動してください",
  },
  checkFailed: { "zh-CN": "检查失败", "zh-HK": "檢查失敗", "zh-TW": "檢查失敗", "ja-JP": "確認に失敗しました" },
  downloadFailed: { "zh-CN": "下载失败", "zh-HK": "下載失敗", "zh-TW": "下載失敗", "ja-JP": "ダウンロードに失敗しました" },
  downloadingUpdate: { "zh-CN": "正在下载更新", "zh-HK": "正在下載更新", "zh-TW": "正在下載更新", "ja-JP": "アップデートをダウンロード中" },
  androidOnly: { "zh-CN": "仅支持 Android 设备", "zh-HK": "僅支援 Android 裝置", "zh-TW": "僅支援 Android 裝置", "ja-JP": "Android 端末のみ対応しています" },

  // ── 关于 ──────────────────────────────────────────────
  about: { "zh-CN": "关于", "zh-HK": "關於", "zh-TW": "關於", "ja-JP": "このアプリについて" },
  appTagline: { "zh-CN": "不止由乃", "zh-HK": "不只由乃", "zh-TW": "不只由乃", "ja-JP": "由乃だけじゃない" },
  version: { "zh-CN": "版本", "zh-HK": "版本", "zh-TW": "版本", "ja-JP": "バージョン" },
  buildTime: { "zh-CN": "构建时间", "zh-HK": "建置時間", "zh-TW": "建置時間", "ja-JP": "ビルド日時" },
  openSourceLicenses: { "zh-CN": "开放源代码许可", "zh-HK": "開放原始碼授權", "zh-TW": "開放原始碼授權", "ja-JP": "オープンソースライセンス" },
  bilibiliHome: { "zh-CN": "我的哔哩哔哩主页", "zh-HK": "我的嗶哩嗶哩主頁", "zh-TW": "我的嗶哩嗶哩首頁", "ja-JP": "私の bilibili ページ" },
  licensesIntro: {
    "zh-CN": "YunoSeek 基于以下开源项目构建，感谢开源社区的贡献。",
    "zh-HK": "YunoSeek 基於以下開源項目建構，感謝開源社群的貢獻。",
    "zh-TW": "YunoSeek 基於以下開源專案建構，感謝開源社群的貢獻。",
    "ja-JP": "YunoSeek は以下のオープンソースプロジェクトを利用しています。コミュニティに感謝します。",
  },
  licensesFooterLine1: {
    "zh-CN": "所有许可均为 MIT 协议。",
    "zh-HK": "所有授權均為 MIT 條款。",
    "zh-TW": "所有授權均為 MIT 條款。",
    "ja-JP": "すべて MIT ライセンスです。",
  },
  licensesFooterLine2: {
    "zh-CN": "点击卡片可查看项目源码。",
    "zh-HK": "點擊卡片可查看項目原始碼。",
    "zh-TW": "點擊卡片可檢視專案原始碼。",
    "ja-JP": "カードをタップするとソースコードを表示します。",
  },

  // ── 引继码 ────────────────────────────────────────────
  handoff: { "zh-CN": "引继码", "zh-HK": "引繼碼", "zh-TW": "引繼碼", "ja-JP": "引き継ぎコード" },
  handoffSync: { "zh-CN": "同步", "zh-HK": "同步", "zh-TW": "同步", "ja-JP": "同期" },
  handoffRestore: { "zh-CN": "恢复", "zh-HK": "復原", "zh-TW": "復原", "ja-JP": "復元" },
  handoffRotate: { "zh-CN": "更换引继码", "zh-HK": "更換引繼碼", "zh-TW": "更換引繼碼", "ja-JP": "コードを再発行" },
  currentHandoff: { "zh-CN": "当前引继码", "zh-HK": "目前引繼碼", "zh-TW": "目前引繼碼", "ja-JP": "現在の引き継ぎコード" },
  restoreFromHandoff: { "zh-CN": "从引继码恢复", "zh-HK": "從引繼碼復原", "zh-TW": "從引繼碼復原", "ja-JP": "引き継ぎコードから復元" },
  handoffPlaceholder: { "zh-CN": "输入引继码", "zh-HK": "輸入引繼碼", "zh-TW": "輸入引繼碼", "ja-JP": "引き継ぎコードを入力" },
  handoffRotated: { "zh-CN": "引继码已更换", "zh-HK": "引繼碼已更換", "zh-TW": "引繼碼已更換", "ja-JP": "引き継ぎコードを再発行しました" },
  syncedToCloud: { "zh-CN": "已同步到云端", "zh-HK": "已同步至雲端", "zh-TW": "已同步至雲端", "ja-JP": "クラウドに同期しました" },
  restoreSuccess: { "zh-CN": "恢复成功", "zh-HK": "復原成功", "zh-TW": "復原成功", "ja-JP": "復元しました" },
  noData: { "zh-CN": "无数据", "zh-HK": "沒有資料", "zh-TW": "沒有資料", "ja-JP": "データがありません" },
  mergeConfirm: {
    "zh-CN": "将合并本地与云端的对话（不丢失本地独有会话），确定？",
    "zh-HK": "將合併本機與雲端的對話（不會遺失本機獨有的對話），確定嗎？",
    "zh-TW": "將合併本機與雲端的對話（不會遺失本機獨有的對話），確定嗎？",
    "ja-JP": "端末とクラウドの会話を統合します（端末のみの会話も保持されます）。よろしいですか？",
  },

  // ── 公告 ──────────────────────────────────────────────
  announcement: { "zh-CN": "公告", "zh-HK": "公告", "zh-TW": "公告", "ja-JP": "お知らせ" },
  announcementUpdated: { "zh-CN": "更新于 {time}", "zh-HK": "更新於 {time}", "zh-TW": "更新於 {time}", "ja-JP": "更新: {time}" },

  // ── 角色 ──────────────────────────────────────────────
  profile: { "zh-CN": "角色资料", "zh-HK": "角色資料", "zh-TW": "角色資料", "ja-JP": "キャラクター情報" },
  character: { "zh-CN": "角色", "zh-HK": "角色", "zh-TW": "角色", "ja-JP": "キャラクター" },
  bioRole: { "zh-CN": "定位", "zh-HK": "定位", "zh-TW": "定位", "ja-JP": "ポジション" },
  bioTagline: { "zh-CN": "花语", "zh-HK": "花語", "zh-TW": "花語", "ja-JP": "花言葉" },
  bioMeta: { "zh-CN": "简介", "zh-HK": "簡介", "zh-TW": "簡介", "ja-JP": "プロフィール" },
  bioLikes: { "zh-CN": "喜好", "zh-HK": "喜好", "zh-TW": "喜好", "ja-JP": "好きなもの" },
  bioTrivia: { "zh-CN": "轶事", "zh-HK": "軼事", "zh-TW": "軼事", "ja-JP": "エピソード" },
  characterPhoto: { "zh-CN": "角色照", "zh-HK": "角色照", "zh-TW": "角色照", "ja-JP": "キャラ画像" },
  voiceActorPhoto: { "zh-CN": "声优照", "zh-HK": "聲優照", "zh-TW": "聲優照", "ja-JP": "声優写真" },

  // ── 放送日程 ──────────────────────────────────────────
  schedule: { "zh-CN": "放送日程", "zh-HK": "放送日程", "zh-TW": "放送日程", "ja-JP": "放送スケジュール" },
  aired: { "zh-CN": "已开播", "zh-HK": "已開播", "zh-TW": "已開播", "ja-JP": "放送済み" },
  nowAiring: { "zh-CN": "正在开播", "zh-HK": "正在播放", "zh-TW": "正在播放", "ja-JP": "放送中" },
  airCountdown: { "zh-CN": "开播倒计时", "zh-HK": "開播倒數", "zh-TW": "開播倒數", "ja-JP": "放送までのカウントダウン" },
  sourceLink: { "zh-CN": "来源", "zh-HK": "來源", "zh-TW": "來源", "ja-JP": "出典" },
  streamBubbleAiring: { "zh-CN": "📺 正在开播", "zh-HK": "📺 正在播放", "zh-TW": "📺 正在播放", "ja-JP": "📺 放送中" },
  streamBubbleCountdown: {
    "zh-CN": "⏰ {t} 后开播",
    "zh-HK": "⏰ {t} 後開播",
    "zh-TW": "⏰ {t} 後開播",
    "ja-JP": "⏰ あと {t} で放送",
  },

  // ── 知识库 ────────────────────────────────────────────
  archive: { "zh-CN": "知识库", "zh-HK": "知識庫", "zh-TW": "知識庫", "ja-JP": "アーカイブ" },
  spoiler: { "zh-CN": "剧透", "zh-HK": "劇透", "zh-TW": "劇透", "ja-JP": "ネタバレ" },
  spoilerMajor: { "zh-CN": "重度", "zh-HK": "重度", "zh-TW": "重度", "ja-JP": "重大" },
  spoilerMajorWarn: {
    "zh-CN": "本条目包含重度剧透内容",
    "zh-HK": "本條目包含重度劇透內容",
    "zh-TW": "本條目包含重度劇透內容",
    "ja-JP": "この項目には重大なネタバレが含まれています",
  },
  lastUpdated: { "zh-CN": "最后更新", "zh-HK": "最後更新", "zh-TW": "最後更新", "ja-JP": "最終更新" },
  related: { "zh-CN": "相关条目", "zh-HK": "相關條目", "zh-TW": "相關條目", "ja-JP": "関連項目" },
  all: { "zh-CN": "全部", "zh-HK": "全部", "zh-TW": "全部", "ja-JP": "すべて" },
  team: { "zh-CN": "乐队", "zh-HK": "樂隊", "zh-TW": "樂團", "ja-JP": "バンド" },
  world: { "zh-CN": "世界观", "zh-HK": "世界觀", "zh-TW": "世界觀", "ja-JP": "世界観" },
  location: { "zh-CN": "地点", "zh-HK": "地點", "zh-TW": "地點", "ja-JP": "場所" },
  plot: { "zh-CN": "剧情", "zh-HK": "劇情", "zh-TW": "劇情", "ja-JP": "ストーリー" },

  // ── 网络错误 ──────────────────────────────────────────
  errRateLimit: {
    "zh-CN": "请求过于频繁，请稍后再试",
    "zh-HK": "請求過於頻繁，請稍後再試",
    "zh-TW": "請求過於頻繁，請稍後再試",
    "ja-JP": "リクエストが多すぎます。しばらくしてから再試行してください",
  },
  errAuth: {
    "zh-CN": "接口鉴权失败，请检查 API Key",
    "zh-HK": "介面驗證失敗，請檢查 API Key",
    "zh-TW": "介面驗證失敗，請檢查 API Key",
    "ja-JP": "認証に失敗しました。API Key を確認してください",
  },
  errNotFound: {
    "zh-CN": "接口不存在（404）",
    "zh-HK": "介面不存在（404）",
    "zh-TW": "介面不存在（404）",
    "ja-JP": "エンドポイントが見つかりません (404)",
  },
  errServer: {
    "zh-CN": "服务器暂时不可用（{status}）",
    "zh-HK": "伺服器暫時無法使用（{status}）",
    "zh-TW": "伺服器暫時無法使用（{status}）",
    "ja-JP": "サーバーが一時的に利用できません ({status})",
  },
  errRequest: {
    "zh-CN": "请求失败（HTTP {status}）",
    "zh-HK": "請求失敗（HTTP {status}）",
    "zh-TW": "請求失敗（HTTP {status}）",
    "ja-JP": "リクエストに失敗しました (HTTP {status})",
  },
  errDownloadHttp: {
    "zh-CN": "下载失败：HTTP {status}",
    "zh-HK": "下載失敗：HTTP {status}",
    "zh-TW": "下載失敗：HTTP {status}",
    "ja-JP": "ダウンロードに失敗しました: HTTP {status}",
  },

  // ── 欢迎语 ────────────────────────────────────────────
  welcome: {
    "zh-CN": "嗨！我是YunoSeek",
    "zh-HK": "嗨！我是 YunoSeek",
    "zh-TW": "嗨！我是 YunoSeek",
    "ja-JP": "こんにちは！YunoSeek です",
  },
  selfTalkWelcome: {
    "zh-CN": "我有点讨厌自说自话...",
    "zh-HK": "我有點討厭自說自話...",
    "zh-TW": "我有點討厭自言自語...",
    "ja-JP": "独り言は少し嫌いなんだ…",
  },
};

let currentLocale: Locale = "zh-CN";

// ── 订阅机制：setLocale 后通知组件重渲染 ──────────────────
// 模块级 currentLocale 不是 React 状态，仅靠 store 订阅无法覆盖
// 所有调用 t() 的组件（例如不订阅 locale 的子组件）。
const listeners = new Set<() => void>();

export function isLocale(value: string): value is Locale {
  return (LOCALES as string[]).includes(value);
}

export function setLocale(locale: string) {
  if (!isLocale(locale) || locale === currentLocale) return;
  currentLocale = locale;
  listeners.forEach((fn) => fn());
}

export function getLocale(): Locale {
  return currentLocale;
}

function subscribe(fn: () => void): () => void {
  listeners.add(fn);
  return () => {
    listeners.delete(fn);
  };
}

/**
 * 订阅当前语言：语言变化时触发组件重渲染。
 * 任何直接调用 t() 且不订阅 store.locale 的组件都应调用一次。
 */
export function useLocale(): Locale {
  return useSyncExternalStore(subscribe, getLocale, getLocale);
}

/**
 * 取本地化文案。params 用于 {name} 占位插值。
 * 缺失 key 时回退 zh-CN，再缺失则返回 key 本身（dev 下告警）。
 */
export function t(key: string, params?: Record<string, string | number>): string {
  const entry = dict[key];
  let text = entry?.[currentLocale] ?? entry?.["zh-CN"];
  if (text == null) {
    if (__DEV__) console.warn(`[i18n] missing key: ${key}`);
    return key;
  }
  if (params) {
    for (const name of Object.keys(params)) {
      text = text.split(`{${name}}`).join(String(params[name]));
    }
  }
  return text;
}

/**
 * 日期/数字格式化用的 BCP-47 区域标识。
 * 港台不再回退到 zh-CN（此前 `locale === "ja-JP" ? "ja-JP" : "zh-CN"` 的写法
 * 会让繁体用户拿到简体中文的日期格式）。
 */
export function dateLocale(locale: Locale = currentLocale): string {
  return locale;
}

/**
 * 供 WebView 注入的文案表。
 * ConversationView 的渲染逻辑是静态模板字符串，无法直接调用 t()，
 * 故由 RN 侧把当前语言的文案注入进去（searchedPages 保留 {n} 占位，
 * 由 WebView 内的 fmt() 替换）。
 */
export function webViewStrings(): Record<string, string> {
  return {
    searchedPages: t("searchedPages"),
    thinking: t("thinkingEllipsis"),
    deepThought: t("deepThought"),
    retry: t("retry"),
  };
}
