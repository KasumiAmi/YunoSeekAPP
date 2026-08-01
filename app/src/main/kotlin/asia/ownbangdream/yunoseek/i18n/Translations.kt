// app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt
package asia.ownbangdream.yunoseek.i18n

/**
 * 158 词条 × 4 语言翻译表（spec 8.1）。
 *
 * 从 main 分支 lib/i18n.ts 转换。
 * 转换命令：git show main:lib/i18n.ts
 */
object Translations {

    val dict: Map<String, Map<Locale, String>> = mapOf(
        // ── 通用 ──────────────────────────────────────────────
        "appName" to mapOf(Locale.ZH_CN to "YunoSeek", Locale.ZH_HK to "YunoSeek", Locale.ZH_TW to "YunoSeek", Locale.JA_JP to "YunoSeek"),
        "confirm" to mapOf(Locale.ZH_CN to "确定", Locale.ZH_HK to "確定", Locale.ZH_TW to "確定", Locale.JA_JP to "決定"),
        "cancel" to mapOf(Locale.ZH_CN to "取消", Locale.ZH_HK to "取消", Locale.ZH_TW to "取消", Locale.JA_JP to "キャンセル"),
        "close" to mapOf(Locale.ZH_CN to "关闭", Locale.ZH_HK to "關閉", Locale.ZH_TW to "關閉", Locale.JA_JP to "閉じる"),
        "ok" to mapOf(Locale.ZH_CN to "好的", Locale.ZH_HK to "好的", Locale.ZH_TW to "好的", Locale.JA_JP to "OK"),
        "tip" to mapOf(Locale.ZH_CN to "提示", Locale.ZH_HK to "提示", Locale.ZH_TW to "提示", Locale.JA_JP to "お知らせ"),
        "unknown" to mapOf(Locale.ZH_CN to "未知", Locale.ZH_HK to "未知", Locale.ZH_TW to "未知", Locale.JA_JP to "不明"),
        "generating" to mapOf(Locale.ZH_CN to "正在生成...", Locale.ZH_HK to "正在生成...", Locale.ZH_TW to "正在產生...", Locale.JA_JP to "生成中..."),
        "tryAgainLater" to mapOf(Locale.ZH_CN to "请稍后重试", Locale.ZH_HK to "請稍後重試", Locale.ZH_TW to "請稍後重試", Locale.JA_JP to "しばらくしてから再試行してください"),

        // ── 聊天 ──────────────────────────────────────────────
        "newChat" to mapOf(Locale.ZH_CN to "开启新对话", Locale.ZH_HK to "開始新對話", Locale.ZH_TW to "開始新對話", Locale.JA_JP to "新しい会話"),
        "send" to mapOf(Locale.ZH_CN to "发送", Locale.ZH_HK to "傳送", Locale.ZH_TW to "傳送", Locale.JA_JP to "送信"),
        "attach" to mapOf(Locale.ZH_CN to "添加附件", Locale.ZH_HK to "新增附件", Locale.ZH_TW to "新增附件", Locale.JA_JP to "添付"),
        "camera" to mapOf(Locale.ZH_CN to "拍照", Locale.ZH_HK to "拍照", Locale.ZH_TW to "拍照", Locale.JA_JP to "カメラ"),
        "gallery" to mapOf(Locale.ZH_CN to "相册", Locale.ZH_HK to "相簿", Locale.ZH_TW to "相簿", Locale.JA_JP to "ギャラリー"),
        "inputPlaceholder" to mapOf(Locale.ZH_CN to "发消息", Locale.ZH_HK to "傳訊息", Locale.ZH_TW to "傳訊息", Locale.JA_JP to "メッセージを入力"),
        "thinking" to mapOf(Locale.ZH_CN to "思考中", Locale.ZH_HK to "思考中", Locale.ZH_TW to "思考中", Locale.JA_JP to "思考中"),
        "thinkingEllipsis" to mapOf(Locale.ZH_CN to "思考中...", Locale.ZH_HK to "思考中...", Locale.ZH_TW to "思考中...", Locale.JA_JP to "思考中..."),
        "deepThought" to mapOf(Locale.ZH_CN to "深度思考", Locale.ZH_HK to "深度思考", Locale.ZH_TW to "深度思考", Locale.JA_JP to "深い思考"),
        "visionMode" to mapOf(Locale.ZH_CN to "识图模式", Locale.ZH_HK to "識圖模式", Locale.ZH_TW to "辨識圖片", Locale.JA_JP to "画像認識"),
        "webSearch" to mapOf(Locale.ZH_CN to "智能搜索", Locale.ZH_HK to "智能搜尋", Locale.ZH_TW to "智慧搜尋", Locale.JA_JP to "ウェブ検索"),
        "search" to mapOf(Locale.ZH_CN to "搜索", Locale.ZH_HK to "搜尋", Locale.ZH_TW to "搜尋", Locale.JA_JP to "検索"),
        "searchResults" to mapOf(Locale.ZH_CN to "搜索结果", Locale.ZH_HK to "搜尋結果", Locale.ZH_TW to "搜尋結果", Locale.JA_JP to "検索結果"),
        "searchedPages" to mapOf(Locale.ZH_CN to "已搜索到 {n} 个网页", Locale.ZH_HK to "已搜尋到 {n} 個網頁", Locale.ZH_TW to "已搜尋到 {n} 個網頁", Locale.JA_JP to "{n} 件のウェブページを検索しました"),
        "reasoningEffort" to mapOf(Locale.ZH_CN to "思考强度", Locale.ZH_HK to "思考強度", Locale.ZH_TW to "思考強度", Locale.JA_JP to "思考の深さ"),
        "low" to mapOf(Locale.ZH_CN to "低", Locale.ZH_HK to "低", Locale.ZH_TW to "低", Locale.JA_JP to "低"),
        "medium" to mapOf(Locale.ZH_CN to "中", Locale.ZH_HK to "中", Locale.ZH_TW to "中", Locale.JA_JP to "中"),
        "high" to mapOf(Locale.ZH_CN to "高", Locale.ZH_HK to "高", Locale.ZH_TW to "高", Locale.JA_JP to "高"),
        "error" to mapOf(Locale.ZH_CN to "出错了", Locale.ZH_HK to "發生錯誤", Locale.ZH_TW to "發生錯誤", Locale.JA_JP to "エラーが発生しました"),
        "retry" to mapOf(Locale.ZH_CN to "重试", Locale.ZH_HK to "重試", Locale.ZH_TW to "重試", Locale.JA_JP to "再試行"),
        "stop" to mapOf(Locale.ZH_CN to "停止", Locale.ZH_HK to "停止", Locale.ZH_TW to "停止", Locale.JA_JP to "停止"),
        "copy" to mapOf(Locale.ZH_CN to "复制", Locale.ZH_HK to "複製", Locale.ZH_TW to "複製", Locale.JA_JP to "コピー"),
        "copied" to mapOf(Locale.ZH_CN to "已复制", Locale.ZH_HK to "已複製", Locale.ZH_TW to "已複製", Locale.JA_JP to "コピーしました"),
        "edit" to mapOf(Locale.ZH_CN to "编辑", Locale.ZH_HK to "編輯", Locale.ZH_TW to "編輯", Locale.JA_JP to "編集"),
        "regenerate" to mapOf(Locale.ZH_CN to "重新生成", Locale.ZH_HK to "重新生成", Locale.ZH_TW to "重新產生", Locale.JA_JP to "再生成"),
        "chatTokenCount" to mapOf(Locale.ZH_CN to "Token: {count}", Locale.ZH_HK to "Token: {count}", Locale.ZH_TW to "Token: {count}", Locale.JA_JP to "トークン: {count}"),

        // 相机/相册权限
        "permissionDenied" to mapOf(Locale.ZH_CN to "权限不足", Locale.ZH_HK to "權限不足", Locale.ZH_TW to "權限不足", Locale.JA_JP to "権限がありません"),
        "cameraPermissionHint" to mapOf(Locale.ZH_CN to "需要相机权限才能拍照", Locale.ZH_HK to "需要相機權限才能拍照", Locale.ZH_TW to "需要相機權限才能拍照", Locale.JA_JP to "写真を撮るにはカメラの権限が必要です"),
        "galleryPermissionHint" to mapOf(Locale.ZH_CN to "需要相册权限才能选择图片", Locale.ZH_HK to "需要相簿權限才能選擇圖片", Locale.ZH_TW to "需要相簿權限才能選擇圖片", Locale.JA_JP to "画像を選ぶにはギャラリーの権限が必要です"),

        // ── 侧栏 ──────────────────────────────────────────────
        "history" to mapOf(Locale.ZH_CN to "历史对话", Locale.ZH_HK to "歷史對話", Locale.ZH_TW to "歷史對話", Locale.JA_JP to "会話履歴"),
        "searchConversationPlaceholder" to mapOf(Locale.ZH_CN to "搜索对话内容...", Locale.ZH_HK to "搜尋對話內容...", Locale.ZH_TW to "搜尋對話內容...", Locale.JA_JP to "会話を検索..."),
        "noConversations" to mapOf(Locale.ZH_CN to "暂无对话", Locale.ZH_HK to "暫無對話", Locale.ZH_TW to "暫無對話", Locale.JA_JP to "会話がありません"),
        "groupToday" to mapOf(Locale.ZH_CN to "今天", Locale.ZH_HK to "今天", Locale.ZH_TW to "今天", Locale.JA_JP to "今日"),
        "groupWeek" to mapOf(Locale.ZH_CN to "7 天内", Locale.ZH_HK to "7 天內", Locale.ZH_TW to "7 天內", Locale.JA_JP to "過去 7 日間"),
        "groupMonth" to mapOf(Locale.ZH_CN to "30 天内", Locale.ZH_HK to "30 天內", Locale.ZH_TW to "30 天內", Locale.JA_JP to "過去 30 日間"),
        "groupOlder" to mapOf(Locale.ZH_CN to "更早", Locale.ZH_HK to "更早", Locale.ZH_TW to "更早", Locale.JA_JP to "それ以前"),
        "delete" to mapOf(Locale.ZH_CN to "删除", Locale.ZH_HK to "刪除", Locale.ZH_TW to "刪除", Locale.JA_JP to "削除"),
        "rename" to mapOf(Locale.ZH_CN to "重命名", Locale.ZH_HK to "重新命名", Locale.ZH_TW to "重新命名", Locale.JA_JP to "名前を変更"),
        "pin" to mapOf(Locale.ZH_CN to "置顶", Locale.ZH_HK to "置頂", Locale.ZH_TW to "置頂", Locale.JA_JP to "ピン留め"),
        "unpin" to mapOf(Locale.ZH_CN to "取消置顶", Locale.ZH_HK to "取消置頂", Locale.ZH_TW to "取消置頂", Locale.JA_JP to "ピン留めを解除"),
        "deleteConversationConfirm" to mapOf(Locale.ZH_CN to "确定删除此对话？此操作不可撤销。", Locale.ZH_HK to "確定刪除此對話？此操作無法復原。", Locale.ZH_TW to "確定刪除此對話？此操作無法復原。", Locale.JA_JP to "この会話を削除しますか？この操作は取り消せません。"),
        "archiveShort" to mapOf(Locale.ZH_CN to "档案", Locale.ZH_HK to "檔案", Locale.ZH_TW to "檔案", Locale.JA_JP to "アーカイブ"),
        "webVersion" to mapOf(Locale.ZH_CN to "Web 版", Locale.ZH_HK to "Web 版", Locale.ZH_TW to "Web 版", Locale.JA_JP to "Web 版"),
        "currentHandoffHint" to mapOf(Locale.ZH_CN to "当前引继码 · 点击进入管理", Locale.ZH_HK to "目前引繼碼 · 點擊進入管理", Locale.ZH_TW to "目前引繼碼 · 點擊進入管理", Locale.JA_JP to "現在の引き継ぎコード · タップで管理"),
        "syncing" to mapOf(Locale.ZH_CN to "同步中...", Locale.ZH_HK to "同步中...", Locale.ZH_TW to "同步中...", Locale.JA_JP to "同期中..."),
        "syncSessions" to mapOf(Locale.ZH_CN to "同步会话", Locale.ZH_HK to "同步對話", Locale.ZH_TW to "同步對話", Locale.JA_JP to "会話を同期"),
        "synced" to mapOf(Locale.ZH_CN to "已同步", Locale.ZH_HK to "已同步", Locale.ZH_TW to "已同步", Locale.JA_JP to "同期しました"),
        "syncFailed" to mapOf(Locale.ZH_CN to "同步失败", Locale.ZH_HK to "同步失敗", Locale.ZH_TW to "同步失敗", Locale.JA_JP to "同期に失敗しました"),

        // ── 设置 ──────────────────────────────────────────────
        "settings" to mapOf(Locale.ZH_CN to "设置", Locale.ZH_HK to "設定", Locale.ZH_TW to "設定", Locale.JA_JP to "設定"),
        "groupAppearance" to mapOf(Locale.ZH_CN to "外观", Locale.ZH_HK to "外觀", Locale.ZH_TW to "外觀", Locale.JA_JP to "外観"),
        "groupPerformance" to mapOf(Locale.ZH_CN to "性能", Locale.ZH_HK to "效能", Locale.ZH_TW to "效能", Locale.JA_JP to "パフォーマンス"),
        "groupConversation" to mapOf(Locale.ZH_CN to "对话", Locale.ZH_HK to "對話", Locale.ZH_TW to "對話", Locale.JA_JP to "会話"),
        "groupAbout" to mapOf(Locale.ZH_CN to "关于", Locale.ZH_HK to "關於", Locale.ZH_TW to "關於", Locale.JA_JP to "このアプリについて"),
        "theme" to mapOf(Locale.ZH_CN to "主题", Locale.ZH_HK to "主題", Locale.ZH_TW to "主題", Locale.JA_JP to "テーマ"),
        "themeDark" to mapOf(Locale.ZH_CN to "深色", Locale.ZH_HK to "深色", Locale.ZH_TW to "深色", Locale.JA_JP to "ダーク"),
        "themeLight" to mapOf(Locale.ZH_CN to "浅色", Locale.ZH_HK to "淺色", Locale.ZH_TW to "淺色", Locale.JA_JP to "ライト"),
        "themeSystem" to mapOf(Locale.ZH_CN to "跟随系统", Locale.ZH_HK to "跟隨系統", Locale.ZH_TW to "跟隨系統", Locale.JA_JP to "システムに従う"),
        "language" to mapOf(Locale.ZH_CN to "语言", Locale.ZH_HK to "語言", Locale.ZH_TW to "語言", Locale.JA_JP to "言語"),
        "liquidGlass" to mapOf(Locale.ZH_CN to "液态玻璃效果（实验性）", Locale.ZH_HK to "液態玻璃效果（實驗性）", Locale.ZH_TW to "液態玻璃效果（實驗性）", Locale.JA_JP to "リキッドグラス効果（実験的）"),
        "liquidGlassDegradedHint" to mapOf(Locale.ZH_CN to "您的系统版本不支持液态玻璃效果，已降级为高斯模糊", Locale.ZH_HK to "您的系統版本不支援液態玻璃效果，已降級為高斯模糊", Locale.ZH_TW to "您的系統版本不支援液態玻璃效果，已降級為高斯模糊", Locale.JA_JP to "お使いのシステムバージョンはリキッドグラス効果に対応していません。ガウシアンぼかしに切り替えました"),
        "serviceStatus" to mapOf(Locale.ZH_CN to "服务状态", Locale.ZH_HK to "服務狀態", Locale.ZH_TW to "服務狀態", Locale.JA_JP to "サービス状態"),
        "connectivity" to mapOf(Locale.ZH_CN to "连通性", Locale.ZH_HK to "連線狀態", Locale.ZH_TW to "連線狀態", Locale.JA_JP to "接続状況"),
        "latency" to mapOf(Locale.ZH_CN to "延迟", Locale.ZH_HK to "延遲", Locale.ZH_TW to "延遲", Locale.JA_JP to "レイテンシ"),
        "connected" to mapOf(Locale.ZH_CN to "已连接", Locale.ZH_HK to "已連線", Locale.ZH_TW to "已連線", Locale.JA_JP to "接続済み"),
        "disconnected" to mapOf(Locale.ZH_CN to "未连接", Locale.ZH_HK to "未連線", Locale.ZH_TW to "未連線", Locale.JA_JP to "未接続"),
        "routePrimary" to mapOf(Locale.ZH_CN to "主路由", Locale.ZH_HK to "主要路由", Locale.ZH_TW to "主要路由", Locale.JA_JP to "メインルート"),
        "routeFallback" to mapOf(Locale.ZH_CN to "备用路由", Locale.ZH_HK to "備用路由", Locale.ZH_TW to "備用路由", Locale.JA_JP to "バックアップルート"),
        "routeOutage" to mapOf(Locale.ZH_CN to "通道中断", Locale.ZH_HK to "通道中斷", Locale.ZH_TW to "通道中斷", Locale.JA_JP to "チャネル不通"),
        "routeChecking" to mapOf(Locale.ZH_CN to "检测中", Locale.ZH_HK to "偵測中", Locale.ZH_TW to "偵測中", Locale.JA_JP to "確認中"),

        // 自定义 API
        "customApi" to mapOf(Locale.ZH_CN to "自定义 API", Locale.ZH_HK to "自訂 API", Locale.ZH_TW to "自訂 API", Locale.JA_JP to "カスタム API"),
        "enableCustomApi" to mapOf(Locale.ZH_CN to "启用自定义接口", Locale.ZH_HK to "啟用自訂介面", Locale.ZH_TW to "啟用自訂介面", Locale.JA_JP to "カスタム API を有効化"),
        "customApiHint" to mapOf(Locale.ZH_CN to "启用后聊天请求将通过服务端代理转发到你配置的接口，绕过内置模型", Locale.ZH_HK to "啟用後，聊天請求會經由伺服器代理轉發至你設定的介面，繞過內建模型", Locale.ZH_TW to "啟用後，聊天請求會經由伺服器代理轉發至你設定的介面，繞過內建模型", Locale.JA_JP to "有効にすると、チャットのリクエストはサーバー経由で指定の API に転送され、内蔵モデルを使用しません"),
        "apiFormat" to mapOf(Locale.ZH_CN to "接口格式", Locale.ZH_HK to "介面格式", Locale.ZH_TW to "介面格式", Locale.JA_JP to "API 形式"),
        "model" to mapOf(Locale.ZH_CN to "模型", Locale.ZH_HK to "模型", Locale.ZH_TW to "模型", Locale.JA_JP to "モデル"),
        "fetchModels" to mapOf(Locale.ZH_CN to "获取模型", Locale.ZH_HK to "取得模型", Locale.ZH_TW to "取得模型", Locale.JA_JP to "モデルを取得"),
        "fillBaseUrlAndKey" to mapOf(Locale.ZH_CN to "请先填写 Base URL 和 API Key", Locale.ZH_HK to "請先填寫 Base URL 和 API Key", Locale.ZH_TW to "請先填寫 Base URL 和 API Key", Locale.JA_JP to "先に Base URL と API Key を入力してください"),
        "noModelsFound" to mapOf(Locale.ZH_CN to "未获取到可用模型，请检查 Base URL 和 API Key 是否正确", Locale.ZH_HK to "未取得可用模型，請檢查 Base URL 和 API Key 是否正確", Locale.ZH_TW to "未取得可用模型，請檢查 Base URL 和 API Key 是否正確", Locale.JA_JP to "利用可能なモデルを取得できません。Base URL と API Key を確認してください"),
        "availableModels" to mapOf(Locale.ZH_CN to "可用模型", Locale.ZH_HK to "可用模型", Locale.ZH_TW to "可用模型", Locale.JA_JP to "利用可能なモデル"),
        "modelsCount" to mapOf(Locale.ZH_CN to "共 {n} 个模型：", Locale.ZH_HK to "共 {n} 個模型：", Locale.ZH_TW to "共 {n} 個模型：", Locale.JA_JP to "モデル {n} 件："),
        "modelsMore" to mapOf(Locale.ZH_CN to "... 等 {n} 个", Locale.ZH_HK to "... 等 {n} 個", Locale.ZH_TW to "... 等 {n} 個", Locale.JA_JP to "... 他 {n} 件"),
        "useModel" to mapOf(Locale.ZH_CN to "使用: {m}", Locale.ZH_HK to "使用：{m}", Locale.ZH_TW to "使用：{m}", Locale.JA_JP to "使用: {m}"),
        "fetchFailed" to mapOf(Locale.ZH_CN to "获取失败", Locale.ZH_HK to "取得失敗", Locale.ZH_TW to "取得失敗", Locale.JA_JP to "取得に失敗しました"),

        // ── 更新 ──────────────────────────────────────────────
        "checkUpdate" to mapOf(Locale.ZH_CN to "检查更新", Locale.ZH_HK to "檢查更新", Locale.ZH_TW to "檢查更新", Locale.JA_JP to "アップデートを確認"),
        "restartToApply" to mapOf(Locale.ZH_CN to "重启生效", Locale.ZH_HK to "重新啟動生效", Locale.ZH_TW to "重新啟動生效", Locale.JA_JP to "再起動で適用"),
        "newVersionAvailable" to mapOf(Locale.ZH_CN to "新版本可用", Locale.ZH_HK to "有新版本", Locale.ZH_TW to "有新版本", Locale.JA_JP to "新しいバージョンがあります"),
        "upToDate" to mapOf(Locale.ZH_CN to "已是最新", Locale.ZH_HK to "已是最新", Locale.ZH_TW to "已是最新", Locale.JA_JP to "最新です"),
        "upToDateMessage" to mapOf(Locale.ZH_CN to "当前已是最新版本", Locale.ZH_HK to "目前已是最新版本", Locale.ZH_TW to "目前已是最新版本", Locale.JA_JP to "すでに最新バージョンです"),
        "mustUpdate" to mapOf(Locale.ZH_CN to "必须更新", Locale.ZH_HK to "必須更新", Locale.ZH_TW to "必須更新", Locale.JA_JP to "アップデートが必要です"),
        "newVersionFound" to mapOf(Locale.ZH_CN to "发现新版本", Locale.ZH_HK to "發現新版本", Locale.ZH_TW to "發現新版本", Locale.JA_JP to "新しいバージョン"),
        "newVersionMessage" to mapOf(Locale.ZH_CN to "新版本 {v} 可用", Locale.ZH_HK to "新版本 {v} 已推出", Locale.ZH_TW to "新版本 {v} 已推出", Locale.JA_JP to "新しいバージョン {v} が利用可能です"),
        "downloadNow" to mapOf(Locale.ZH_CN to "立即下载", Locale.ZH_HK to "立即下載", Locale.ZH_TW to "立即下載", Locale.JA_JP to "今すぐダウンロード"),
        "later" to mapOf(Locale.ZH_CN to "稍后", Locale.ZH_HK to "稍後", Locale.ZH_TW to "稍後", Locale.JA_JP to "あとで"),
        "updateReady" to mapOf(Locale.ZH_CN to "更新已就绪", Locale.ZH_HK to "更新已就緒", Locale.ZH_TW to "更新已就緒", Locale.JA_JP to "アップデートの準備ができました"),
        "otaReadyMessage" to mapOf(Locale.ZH_CN to "热更新已下载，点击下方按钮立即重启应用", Locale.ZH_HK to "熱更新已下載，點擊下方按鈕立即重新啟動應用程式", Locale.ZH_TW to "熱更新已下載，點擊下方按鈕立即重新啟動應用程式", Locale.JA_JP to "アップデートをダウンロードしました。下のボタンでアプリを再起動してください"),
        "checkFailed" to mapOf(Locale.ZH_CN to "检查失败", Locale.ZH_HK to "檢查失敗", Locale.ZH_TW to "檢查失敗", Locale.JA_JP to "確認に失敗しました"),
        "downloadFailed" to mapOf(Locale.ZH_CN to "下载失败", Locale.ZH_HK to "下載失敗", Locale.ZH_TW to "下載失敗", Locale.JA_JP to "ダウンロードに失敗しました"),
        "downloadingUpdate" to mapOf(Locale.ZH_CN to "正在下载更新", Locale.ZH_HK to "正在下載更新", Locale.ZH_TW to "正在下載更新", Locale.JA_JP to "アップデートをダウンロード中"),
        "installing" to mapOf(Locale.ZH_CN to "安装中", Locale.ZH_HK to "安裝中", Locale.ZH_TW to "安裝中", Locale.JA_JP to "インストール中"),
        "androidOnly" to mapOf(Locale.ZH_CN to "仅支持 Android 设备", Locale.ZH_HK to "僅支援 Android 裝置", Locale.ZH_TW to "僅支援 Android 裝置", Locale.JA_JP to "Android 端末のみ対応しています"),

        // ── 关于 ──────────────────────────────────────────────
        "about" to mapOf(Locale.ZH_CN to "关于", Locale.ZH_HK to "關於", Locale.ZH_TW to "關於", Locale.JA_JP to "このアプリについて"),
        "appTagline" to mapOf(Locale.ZH_CN to "不止由乃", Locale.ZH_HK to "不只由乃", Locale.ZH_TW to "不只由乃", Locale.JA_JP to "由乃だけじゃない"),
        "version" to mapOf(Locale.ZH_CN to "版本", Locale.ZH_HK to "版本", Locale.ZH_TW to "版本", Locale.JA_JP to "バージョン"),
        "buildTime" to mapOf(Locale.ZH_CN to "构建时间", Locale.ZH_HK to "建置時間", Locale.ZH_TW to "建置時間", Locale.JA_JP to "ビルド日時"),
        "openSourceLicenses" to mapOf(Locale.ZH_CN to "开放源代码许可", Locale.ZH_HK to "開放原始碼授權", Locale.ZH_TW to "開放原始碼授權", Locale.JA_JP to "オープンソースライセンス"),
        "bilibiliHome" to mapOf(Locale.ZH_CN to "我的哔哩哔哩主页", Locale.ZH_HK to "我的嗶哩嗶哩主頁", Locale.ZH_TW to "我的嗶哩嗶哩首頁", Locale.JA_JP to "私の bilibili ページ"),
        "licensesIntro" to mapOf(Locale.ZH_CN to "YunoSeek 基于以下开源项目构建，感谢开源社区的贡献。", Locale.ZH_HK to "YunoSeek 基於以下開源項目建構，感謝開源社群的貢獻。", Locale.ZH_TW to "YunoSeek 基於以下開源專案建構，感謝開源社群的貢獻。", Locale.JA_JP to "YunoSeek は以下のオープンソースプロジェクトを利用しています。コミュニティに感謝します。"),
        "licensesFooterLine1" to mapOf(Locale.ZH_CN to "所有许可均为 MIT 协议。", Locale.ZH_HK to "所有授權均為 MIT 條款。", Locale.ZH_TW to "所有授權均為 MIT 條款。", Locale.JA_JP to "すべて MIT ライセンスです。"),
        "licensesFooterLine2" to mapOf(Locale.ZH_CN to "点击卡片可查看项目源码。", Locale.ZH_HK to "點擊卡片可查看項目原始碼。", Locale.ZH_TW to "點擊卡片可檢視專案原始碼。", Locale.JA_JP to "カードをタップするとソースコードを表示します。"),

        // ── 引继码 ────────────────────────────────────────────
        "handoff" to mapOf(Locale.ZH_CN to "引继码", Locale.ZH_HK to "引繼碼", Locale.ZH_TW to "引繼碼", Locale.JA_JP to "引き継ぎコード"),
        "handoffSync" to mapOf(Locale.ZH_CN to "同步", Locale.ZH_HK to "同步", Locale.ZH_TW to "同步", Locale.JA_JP to "同期"),
        "handoffRestore" to mapOf(Locale.ZH_CN to "恢复", Locale.ZH_HK to "復原", Locale.ZH_TW to "復原", Locale.JA_JP to "復元"),
        "noHandoffToken" to mapOf(Locale.ZH_CN to "暂无引继码", Locale.ZH_HK to "暫無引繼碼", Locale.ZH_TW to "暫無引繼碼", Locale.JA_JP to "引き継ぎコードがありません"),
        "createHandoff" to mapOf(Locale.ZH_CN to "创建引继码", Locale.ZH_HK to "建立引繼碼", Locale.ZH_TW to "建立引繼碼", Locale.JA_JP to "引き継ぎコードを作成"),
        "handoffRotate" to mapOf(Locale.ZH_CN to "更换引继码", Locale.ZH_HK to "更換引繼碼", Locale.ZH_TW to "更換引繼碼", Locale.JA_JP to "コードを再発行"),
        "currentHandoff" to mapOf(Locale.ZH_CN to "当前引继码", Locale.ZH_HK to "目前引繼碼", Locale.ZH_TW to "目前引繼碼", Locale.JA_JP to "現在の引き継ぎコード"),
        "restoreFromHandoff" to mapOf(Locale.ZH_CN to "从引继码恢复", Locale.ZH_HK to "從引繼碼復原", Locale.ZH_TW to "從引繼碼復原", Locale.JA_JP to "引き継ぎコードから復元"),
        "handoffPlaceholder" to mapOf(Locale.ZH_CN to "输入引继码", Locale.ZH_HK to "輸入引繼碼", Locale.ZH_TW to "輸入引繼碼", Locale.JA_JP to "引き継ぎコードを入力"),
        "handoffRotated" to mapOf(Locale.ZH_CN to "引继码已更换", Locale.ZH_HK to "引繼碼已更換", Locale.ZH_TW to "引繼碼已更換", Locale.JA_JP to "引き継ぎコードを再発行しました"),
        "syncedToCloud" to mapOf(Locale.ZH_CN to "已同步到云端", Locale.ZH_HK to "已同步至雲端", Locale.ZH_TW to "已同步至雲端", Locale.JA_JP to "クラウドに同期しました"),
        "restoreSuccess" to mapOf(Locale.ZH_CN to "恢复成功", Locale.ZH_HK to "復原成功", Locale.ZH_TW to "復原成功", Locale.JA_JP to "復元しました"),
        "noData" to mapOf(Locale.ZH_CN to "无数据", Locale.ZH_HK to "沒有資料", Locale.ZH_TW to "沒有資料", Locale.JA_JP to "データがありません"),
        "mergeConfirm" to mapOf(Locale.ZH_CN to "将合并本地与云端的对话（不丢失本地独有会话），确定？", Locale.ZH_HK to "將合併本機與雲端的對話（不會遺失本機獨有的對話），確定嗎？", Locale.ZH_TW to "將合併本機與雲端的對話（不會遺失本機獨有的對話），確定嗎？", Locale.JA_JP to "端末とクラウドの会話を統合します（端末のみの会話も保持されます）。よろしいですか？"),

        // ── 公告 ──────────────────────────────────────────────
        "announcement" to mapOf(Locale.ZH_CN to "公告", Locale.ZH_HK to "公告", Locale.ZH_TW to "公告", Locale.JA_JP to "お知らせ"),
        "announcementUpdated" to mapOf(Locale.ZH_CN to "更新于 {time}", Locale.ZH_HK to "更新於 {time}", Locale.ZH_TW to "更新於 {time}", Locale.JA_JP to "更新: {time}"),

        // ── 角色 ──────────────────────────────────────────────
        "profile" to mapOf(Locale.ZH_CN to "角色资料", Locale.ZH_HK to "角色資料", Locale.ZH_TW to "角色資料", Locale.JA_JP to "キャラクター情報"),
        "character" to mapOf(Locale.ZH_CN to "角色", Locale.ZH_HK to "角色", Locale.ZH_TW to "角色", Locale.JA_JP to "キャラクター"),
        "bioRole" to mapOf(Locale.ZH_CN to "定位", Locale.ZH_HK to "定位", Locale.ZH_TW to "定位", Locale.JA_JP to "ポジション"),
        "bioTagline" to mapOf(Locale.ZH_CN to "花语", Locale.ZH_HK to "花語", Locale.ZH_TW to "花語", Locale.JA_JP to "花言葉"),
        "bioMeta" to mapOf(Locale.ZH_CN to "简介", Locale.ZH_HK to "簡介", Locale.ZH_TW to "簡介", Locale.JA_JP to "プロフィール"),
        "bioLikes" to mapOf(Locale.ZH_CN to "喜好", Locale.ZH_HK to "喜好", Locale.ZH_TW to "喜好", Locale.JA_JP to "好きなもの"),
        "bioTrivia" to mapOf(Locale.ZH_CN to "轶事", Locale.ZH_HK to "軼事", Locale.ZH_TW to "軼事", Locale.JA_JP to "エピソード"),
        "characterPhoto" to mapOf(Locale.ZH_CN to "角色照", Locale.ZH_HK to "角色照", Locale.ZH_TW to "角色照", Locale.JA_JP to "キャラ画像"),
        "voiceActorPhoto" to mapOf(Locale.ZH_CN to "声优照", Locale.ZH_HK to "聲優照", Locale.ZH_TW to "聲優照", Locale.JA_JP to "声優写真"),

        // ── 放送日程 ──────────────────────────────────────────
        "schedule" to mapOf(Locale.ZH_CN to "放送日程", Locale.ZH_HK to "放送日程", Locale.ZH_TW to "放送日程", Locale.JA_JP to "放送スケジュール"),
        "aired" to mapOf(Locale.ZH_CN to "已开播", Locale.ZH_HK to "已開播", Locale.ZH_TW to "已開播", Locale.JA_JP to "放送済み"),
        "nowAiring" to mapOf(Locale.ZH_CN to "正在开播", Locale.ZH_HK to "正在播放", Locale.ZH_TW to "正在播放", Locale.JA_JP to "放送中"),
        "airCountdown" to mapOf(Locale.ZH_CN to "开播倒计时", Locale.ZH_HK to "開播倒數", Locale.ZH_TW to "開播倒數", Locale.JA_JP to "放送までのカウントダウン"),
        "sourceLink" to mapOf(Locale.ZH_CN to "来源", Locale.ZH_HK to "來源", Locale.ZH_TW to "來源", Locale.JA_JP to "出典"),
        "streamBubbleAiring" to mapOf(Locale.ZH_CN to "📺 正在开播", Locale.ZH_HK to "📺 正在播放", Locale.ZH_TW to "📺 正在播放", Locale.JA_JP to "📺 放送中"),
        "streamBubbleCountdown" to mapOf(Locale.ZH_CN to "⏰ {t} 后开播", Locale.ZH_HK to "⏰ {t} 後開播", Locale.ZH_TW to "⏰ {t} 後開播", Locale.JA_JP to "⏰ あと {t} で放送"),

        // ── 知识库 ────────────────────────────────────────────
        "archive" to mapOf(Locale.ZH_CN to "知识库", Locale.ZH_HK to "知識庫", Locale.ZH_TW to "知識庫", Locale.JA_JP to "アーカイブ"),
        "spoiler" to mapOf(Locale.ZH_CN to "剧透", Locale.ZH_HK to "劇透", Locale.ZH_TW to "劇透", Locale.JA_JP to "ネタバレ"),
        "spoilerMajor" to mapOf(Locale.ZH_CN to "重度", Locale.ZH_HK to "重度", Locale.ZH_TW to "重度", Locale.JA_JP to "重大"),
        "spoilerMajorWarn" to mapOf(Locale.ZH_CN to "本条目包含重度剧透内容", Locale.ZH_HK to "本條目包含重度劇透內容", Locale.ZH_TW to "本條目包含重度劇透內容", Locale.JA_JP to "この項目には重大なネタバレが含まれています"),
        "lastUpdated" to mapOf(Locale.ZH_CN to "最后更新", Locale.ZH_HK to "最後更新", Locale.ZH_TW to "最後更新", Locale.JA_JP to "最終更新"),
        "related" to mapOf(Locale.ZH_CN to "相关条目", Locale.ZH_HK to "相關條目", Locale.ZH_TW to "相關條目", Locale.JA_JP to "関連項目"),
        "all" to mapOf(Locale.ZH_CN to "全部", Locale.ZH_HK to "全部", Locale.ZH_TW to "全部", Locale.JA_JP to "すべて"),
        "team" to mapOf(Locale.ZH_CN to "乐队", Locale.ZH_HK to "樂隊", Locale.ZH_TW to "樂團", Locale.JA_JP to "バンド"),
        "world" to mapOf(Locale.ZH_CN to "世界观", Locale.ZH_HK to "世界觀", Locale.ZH_TW to "世界觀", Locale.JA_JP to "世界観"),
        "location" to mapOf(Locale.ZH_CN to "地点", Locale.ZH_HK to "地點", Locale.ZH_TW to "地點", Locale.JA_JP to "場所"),
        "plot" to mapOf(Locale.ZH_CN to "剧情", Locale.ZH_HK to "劇情", Locale.ZH_TW to "劇情", Locale.JA_JP to "ストーリー"),

        // ── 网络错误 ──────────────────────────────────────────
        "errRateLimit" to mapOf(Locale.ZH_CN to "请求过于频繁，请稍后再试", Locale.ZH_HK to "請求過於頻繁，請稍後再試", Locale.ZH_TW to "請求過於頻繁，請稍後再試", Locale.JA_JP to "リクエストが多すぎます。しばらくしてから再試行してください"),
        "errAuth" to mapOf(Locale.ZH_CN to "接口鉴权失败，请检查 API Key", Locale.ZH_HK to "介面驗證失敗，請檢查 API Key", Locale.ZH_TW to "介面驗證失敗，請檢查 API Key", Locale.JA_JP to "認証に失敗しました。API Key を確認してください"),
        "errNotFound" to mapOf(Locale.ZH_CN to "接口不存在（404）", Locale.ZH_HK to "介面不存在（404）", Locale.ZH_TW to "介面不存在（404）", Locale.JA_JP to "エンドポイントが見つかりません (404)"),
        "errServer" to mapOf(Locale.ZH_CN to "服务器暂时不可用（{status}）", Locale.ZH_HK to "伺服器暫時無法使用（{status}）", Locale.ZH_TW to "伺服器暫時無法使用（{status}）", Locale.JA_JP to "サーバーが一時的に利用できません ({status})"),
        "errRequest" to mapOf(Locale.ZH_CN to "请求失败（HTTP {status}）", Locale.ZH_HK to "請求失敗（HTTP {status}）", Locale.ZH_TW to "請求失敗（HTTP {status}）", Locale.JA_JP to "リクエストに失敗しました (HTTP {status})"),
        "errDownloadHttp" to mapOf(Locale.ZH_CN to "下载失败：HTTP {status}", Locale.ZH_HK to "下載失敗：HTTP {status}", Locale.ZH_TW to "下載失敗：HTTP {status}", Locale.JA_JP to "ダウンロードに失敗しました: HTTP {status}"),

        // ── 欢迎语 ────────────────────────────────────────────
        "welcome" to mapOf(Locale.ZH_CN to "嗨！我是YunoSeek", Locale.ZH_HK to "嗨！我是 YunoSeek", Locale.ZH_TW to "嗨！我是 YunoSeek", Locale.JA_JP to "こんにちは！YunoSeek です"),
        "next" to mapOf(Locale.ZH_CN to "下一步", Locale.ZH_HK to "下一步", Locale.ZH_TW to "下一步", Locale.JA_JP to "次へ"),
        "skip" to mapOf(Locale.ZH_CN to "跳过", Locale.ZH_HK to "跳過", Locale.ZH_TW to "跳過", Locale.JA_JP to "スキップ"),
        "migrationWelcomeDesc" to mapOf(Locale.ZH_CN to "检测到这是首次启动，你可以从旧版本引继数据，或直接开始使用", Locale.ZH_HK to "偵測到首次啟動，你可以從舊版本引繼資料，或直接開始使用", Locale.ZH_TW to "偵測到首次啟動，你可以從舊版本引繼資料，或直接開始使用", Locale.JA_JP to "初回起動です。旧バージョンからデータを引き継ぐか、そのまま使い始められます"),
        "migrationGuideTitle" to mapOf(Locale.ZH_CN to "从旧版本引继", Locale.ZH_HK to "從舊版本引繼", Locale.ZH_TW to "從舊版本引繼", Locale.JA_JP to "旧バージョンから引き継ぐ"),
        "migrationGuideDesc" to mapOf(Locale.ZH_CN to "请在旧版本中打开设置页面，点击引继码管理，创建引继码后将代码输入下方", Locale.ZH_HK to "請在舊版本中打開設定頁面，點擊引繼碼管理，建立引繼碼後將代碼輸入下方", Locale.ZH_TW to "請在舊版本中打開設定頁面，點擊引繼碼管理，建立引繼碼後將代碼輸入下方", Locale.JA_JP to "旧バージョンで設定を開き、引き継ぎコード管理からコードを作成して下に入力してください"),
        "selfTalkWelcome" to mapOf(Locale.ZH_CN to "我有点讨厌自说自话...", Locale.ZH_HK to "我有點討厭自說自話...", Locale.ZH_TW to "我有點討厭自言自語...", Locale.JA_JP to "独り言は少し嫌いなんだ…"),
    )
}
