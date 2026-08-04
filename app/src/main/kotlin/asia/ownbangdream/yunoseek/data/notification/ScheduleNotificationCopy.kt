package asia.ownbangdream.yunoseek.data.notification

import asia.ownbangdream.yunoseek.i18n.Locale

data class NotificationCopy(
    val title: String,
    val body: String
)

data class PermissionPromptCopy(
    val title: String,
    val message: String,
    val confirm: String,
    val dismiss: String
)

fun scheduleNotificationCopy(plan: ScheduleNotificationPlan): NotificationCopy {
    val title = when (plan.locale) {
        Locale.JA_JP -> "放送スケジュール"
        else -> "放送日程"
    }
    val episode = when (plan.locale) {
        Locale.JA_JP -> "第 ${plan.episodeNumber} 話"
        Locale.ZH_HK, Locale.ZH_TW -> "第 ${plan.episodeNumber} 話"
        Locale.ZH_CN -> "第 ${plan.episodeNumber} 话"
    }
    val started = when (plan.locale) {
        Locale.JA_JP -> "新しい話が放送開始"
        Locale.ZH_HK, Locale.ZH_TW -> "新一話開播啦"
        Locale.ZH_CN -> "新一话开播啦"
    }
    val episodeTitle = when (plan.locale) {
        Locale.JA_JP -> plan.episodeTitleJa ?: plan.episodeTitleZh
        else -> plan.episodeTitleZh ?: plan.episodeTitleJa
    }?.takeIf { it.isNotBlank() }
    val detail = listOf(episode, episodeTitle).filterNotNull().joinToString(" · ")
    return NotificationCopy(
        title = title,
        body = listOf(started, detail).filter { it.isNotBlank() }.joinToString(" · ")
    )
}

fun notificationPermissionPrompt(profileKey: String, locale: Locale): PermissionPromptCopy {
    val japanese = locale == Locale.JA_JP
    val traditional = locale == Locale.ZH_HK || locale == Locale.ZH_TW
    val copy = when (profileKey) {
        "yuno" -> if (japanese) {
            "……次の話が始まるとき、私が知らせる。見逃したくないなら、通知を許可して。"
        } else if (traditional) {
            "……下一話開播的時候，我會叫你。別錯過就好。"
        } else {
            "……下一话开播的时候，我会叫你。别错过就好。"
        }
        "miyako" -> if (japanese) {
            "次の放送を忘れないように、私がちゃんとお知らせしますね。通知を許可していただけますか？"
        } else if (traditional) {
            "為了不錯過下一話，我會好好提醒你的。要讓我發通知嗎？"
        } else {
            "为了不让你错过下一话，我会好好提醒你的。要让我发通知吗？"
        }
        "ritsu" -> if (japanese) {
            "放送開始の時刻を、きちんとお知らせします。通知を許可していただけると助かります。"
        } else if (traditional) {
            "我會在放送開始時準時通知你。可以把提醒交給我嗎？"
        } else {
            "我会在开播时准时通知你。可以把提醒交给我吗？"
        }
        "arale" -> if (japanese) {
            "新しい話が始まるよ！ ぼくがすぐに教えるから、通知をオンにしてね！"
        } else if (traditional) {
            "新一話要開播啦！我會馬上叫你的，把通知交給我吧！"
        } else {
            "新一话要开播啦！我会马上叫你的，把通知交给我吧！"
        }
        "nonoka" -> if (japanese) {
            "次の話を一緒に見られるように、放送が始まったらお知らせしてもいい？"
        } else if (traditional) {
            "為了和你一起看下一話，開播時讓我提醒你，好嗎？"
        } else {
            "为了和你一起看下一话，开播时让我提醒你，好吗？"
        }
        "viola" -> if (japanese) {
            "放送開始の知らせを届けます。よろしければ、通知の使用を許可してください。"
        } else if (traditional) {
            "我會替你送上放送開始的消息。若你願意，請允許通知。"
        } else {
            "我会替你送上开播的消息。若你愿意，请允许通知。"
        }
        else -> if (japanese) {
            "放送開始をお知らせします。通知を許可してください。"
        } else if (traditional) {
            "我會在開播時提醒你，請允許通知。"
        } else {
            "我会在开播时提醒你，请允许通知。"
        }
    }
    return PermissionPromptCopy(
        title = if (japanese) "放送のお知らせ" else if (traditional) "放送提醒" else "放送提醒",
        message = copy,
        confirm = if (japanese) "通知をオンにする" else if (traditional) "開啟提醒" else "开启提醒",
        dismiss = if (japanese) "今はしない" else if (traditional) "暫時不用" else "暂时不用"
    )
}
