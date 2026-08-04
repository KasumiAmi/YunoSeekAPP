package asia.ownbangdream.yunoseek.data.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ScheduleNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val scheduler = ScheduleNotificationScheduler(context.applicationContext)
        when (intent?.action) {
            ScheduleNotificationContract.ACTION_TRIGGER -> {
                val targetAtMs = intent.getLongExtra(
                    ScheduleNotificationContract.EXTRA_TARGET_AT_MS,
                    schedulerTargetFromStore(context)
                )
                scheduler.handleTrigger(targetAtMs)
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> scheduler.rescheduleStored()
        }
    }

    private fun schedulerTargetFromStore(context: Context): Long =
        ScheduleNotificationStore(context.applicationContext).load()?.targetAtMs ?: -1L
}
