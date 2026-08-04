package asia.ownbangdream.yunoseek.data.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

object ScheduleNotificationContract {
    const val ACTION_TRIGGER = "asia.ownbangdream.yunoseek.action.SCHEDULE_NOTIFICATION"
    const val EXTRA_TARGET_AT_MS = "schedule_target_at_ms"
    const val EXTRA_OPEN_SCHEDULE = "open_schedule"
    const val CHANNEL_ID = "anime_schedule"
    const val NOTIFICATION_ID = 2200
}

@Singleton
class ScheduleNotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val store = ScheduleNotificationStore(context)

    fun schedule(plan: ScheduleNotificationPlan) {
        ensureNotificationChannel()
        cancelAlarm()
        store.save(plan)
        scheduleAlarm(plan.targetAtMs)
    }

    fun cancel() {
        cancelAlarm()
        store.clear()
    }

    fun rescheduleStored() {
        val stored = store.load() ?: return
        var candidate = stored
        val now = System.currentTimeMillis()
        while (candidate.targetAtMs <= now) {
            candidate = nextWeeklyPlan(candidate)
        }
        schedule(candidate)
    }

    internal fun handleTrigger(targetAtMs: Long) {
        val plan = store.load() ?: return
        if (plan.targetAtMs != targetAtMs) return

        if (!store.wasNotified(targetAtMs)) {
            if (postNotification(plan)) {
                store.markNotified(targetAtMs)
            }
        }
        schedule(nextWeeklyPlan(plan))
    }

    private fun postNotification(plan: ScheduleNotificationPlan): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val copy = scheduleNotificationCopy(plan)
        val openScheduleIntent = scheduleNotificationOpenIntent(context)
        val contentIntent = PendingIntent.getActivity(
            context,
            ScheduleNotificationContract.NOTIFICATION_ID,
            openScheduleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, ScheduleNotificationContract.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(copy.title)
            .setContentText(copy.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(copy.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        return try {
            NotificationManagerCompat.from(context)
                .notify(ScheduleNotificationContract.NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                ScheduleNotificationContract.CHANNEL_ID,
                "放送日程",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "番剧放送开始提醒"
                enableVibration(true)
            }
        )
    }

    private fun scheduleAlarm(targetAtMs: Long) {
        val pendingIntent = alarmPendingIntent(targetAtMs)
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms() ->
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    targetAtMs,
                    pendingIntent
                )

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ->
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    targetAtMs,
                    pendingIntent
                )

            else -> alarmManager.set(AlarmManager.RTC_WAKEUP, targetAtMs, pendingIntent)
        }
    }

    private fun cancelAlarm() {
        alarmManager.cancel(alarmPendingIntent())
    }

    private fun alarmPendingIntent(targetAtMs: Long = 0L): PendingIntent {
        val intent = Intent(context, ScheduleNotificationReceiver::class.java)
            .setAction(ScheduleNotificationContract.ACTION_TRIGGER)
            .putExtra(ScheduleNotificationContract.EXTRA_TARGET_AT_MS, targetAtMs)
        return PendingIntent.getBroadcast(
            context,
            ScheduleNotificationContract.NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
