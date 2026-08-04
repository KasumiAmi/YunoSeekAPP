package asia.ownbangdream.yunoseek.data.notification

import android.content.Context
import android.content.Intent
import asia.ownbangdream.yunoseek.MainActivity
import asia.ownbangdream.yunoseek.ui.navigation.Routes

internal fun notificationOpenRoute(intent: Intent?): String? =
    if (intent?.getBooleanExtra(ScheduleNotificationContract.EXTRA_OPEN_SCHEDULE, false) == true) {
        Routes.SCHEDULE
    } else {
        null
    }

fun scheduleNotificationOpenIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java)
        .putExtra(ScheduleNotificationContract.EXTRA_OPEN_SCHEDULE, true)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
