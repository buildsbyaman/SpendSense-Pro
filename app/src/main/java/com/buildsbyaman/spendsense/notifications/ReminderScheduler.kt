package com.buildsbyaman.spendsense.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.buildsbyaman.spendsense.MainActivity
import com.buildsbyaman.spendsense.R
import java.time.ZonedDateTime

internal const val EXTRA_SCHEDULED_REMINDER = "scheduled_reminder"
internal const val ACTION_REMINDER_TRIGGER = "com.buildsbyaman.spendsense.action.REMINDER_TRIGGER"
internal const val EXTRA_OPEN_ADD_TRANSACTION = "open_add_transaction"
private const val REMINDER_REQUEST_CODE = 4201
private const val REMINDER_NOTIFICATION_ID = 4201
private const val TEST_NOTIFICATION_ID = 4202

internal fun ensureReminderChannels(context: Context): Boolean = reminderOperation {
    val manager = context.getSystemService(NotificationManager::class.java) ?: return@reminderOperation false
    val alertChannel = NotificationChannel(
        ReminderAlertStyle.Standard.channelId,
        "Expense reminders",
        NotificationManager.IMPORTANCE_HIGH,
    ).apply {
        description = "Scheduled reminders to log your expenses and ledger updates"
    }
    val silentChannel = NotificationChannel(
        ReminderAlertStyle.Silent.channelId,
        "Silent expense reminders",
        NotificationManager.IMPORTANCE_LOW,
    ).apply {
        description = "Quiet scheduled reminders without sound or pop-up banner"
        setSound(null, null)
        enableVibration(false)
    }
    manager.createNotificationChannel(alertChannel)
    manager.createNotificationChannel(silentChannel)
    ensureFinancialAlertChannels(manager)
    true
}

internal fun hasNotificationPermission(context: Context): Boolean = reminderOperation {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return@reminderOperation false
    }
    NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private inline fun reminderOperation(block: () -> Boolean): Boolean = try {
    block()
} catch (_: RuntimeException) {
    false
}

internal enum class ReminderScheduleResult { Scheduled, Kept, NoAlarm, Failed }

internal inline fun attemptReminderSchedule(block: () -> ReminderScheduleResult): ReminderScheduleResult = try {
    block()
} catch (_: RuntimeException) {
    ReminderScheduleResult.Failed
}

@Synchronized
internal fun scheduleReminder(
    context: Context,
    settings: ReminderSettings,
    now: ZonedDateTime = ZonedDateTime.now(),
    keepExisting: Boolean = false,
): ReminderScheduleResult = attemptReminderSchedule {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(AlarmManager::class.java)
        ?: return@attemptReminderSchedule ReminderScheduleResult.Failed
    val nextTrigger = settings.nextAlarmAt(now)
    if (nextTrigger != null && keepExisting && existingReminderIntent(appContext, oneShot = true) != null) {
        return@attemptReminderSchedule ReminderScheduleResult.Kept
    }
    if (nextTrigger == null) {
        clearReminderAlarm(appContext, alarmManager)
        return@attemptReminderSchedule ReminderScheduleResult.NoAlarm
    }
    val previous = existingReminderIntent(appContext, oneShot = true)

    val whenMillis = nextTrigger.toInstant().toEpochMilli()
    val delivery = Intent(appContext, ReminderReceiver::class.java)
        .setAction(ACTION_REMINDER_TRIGGER)
        .putExtra(EXTRA_SCHEDULED_REMINDER, whenMillis)
    val pendingIntent = PendingIntent.getBroadcast(
        appContext, REMINDER_REQUEST_CODE, delivery,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    try {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMillis, pendingIntent)
    } catch (failure: RuntimeException) {
        if (previous == null) pendingIntent.cancel()
        throw failure
    }
    existingReminderIntent(appContext, oneShot = false)?.let { legacy ->
        alarmManager.cancel(legacy)
        legacy.cancel()
    }
    ReminderScheduleResult.Scheduled
}

@Synchronized
internal fun cancelReminder(context: Context): Boolean = reminderOperation {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(AlarmManager::class.java)
    val alarmCleared = reminderOperation {
        clearReminderAlarm(appContext, alarmManager)
        true
    }
    NotificationManagerCompat.from(appContext).apply {
        cancel(REMINDER_NOTIFICATION_ID)
        cancel(TEST_NOTIFICATION_ID)
        FinancialAlert.entries.forEach { cancel(it.id) }
        appContext.getSystemService(NotificationManager::class.java)?.activeNotifications
            ?.filter { status ->
                val tag = status.tag ?: return@filter false
                tag.startsWith(TRANSACTION_REMINDER_TAG) ||
                    tag.startsWith(CARD_BILL_ALERT_TAG) ||
                    tag.startsWith(CARD_DUE_ALERT_TAG)
            }
            ?.forEach { cancel(it.tag, it.id) }
    }
    alarmCleared
}

@SuppressLint("MissingPermission")
internal fun showReminderNotification(
    context: Context,
    settings: ReminderSettings,
    isTest: Boolean = false,
): Boolean = reminderOperation {
    val appContext = context.applicationContext
    if (!ensureReminderChannels(appContext) || !hasNotificationPermission(appContext)) return@reminderOperation false
    val manager = appContext.getSystemService(NotificationManager::class.java) ?: return@reminderOperation false
    val channel = manager.getNotificationChannel(settings.alertStyle.channelId) ?: return@reminderOperation false
    if (channel.importance == NotificationManager.IMPORTANCE_NONE) return@reminderOperation false

    val tapIntent = Intent(appContext, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_OPEN_ADD_TRANSACTION, true)
    }
    val contentIntent = PendingIntent.getActivity(
        appContext,
        REMINDER_REQUEST_CODE,
        tapIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val priority = when (settings.alertStyle) {
        ReminderAlertStyle.Standard -> NotificationCompat.PRIORITY_HIGH
        ReminderAlertStyle.Silent -> NotificationCompat.PRIORITY_LOW
    }

    val title = if (isTest) "${settings.type.notificationTitle} (Test)" else settings.type.notificationTitle
    val notification = NotificationCompat.Builder(appContext, settings.alertStyle.channelId)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(title)
        .setContentText(settings.type.notificationBody)
        .setStyle(NotificationCompat.BigTextStyle().bigText(settings.type.notificationBody))
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setPriority(priority)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    NotificationManagerCompat.from(appContext).notify(
        if (isTest) TEST_NOTIFICATION_ID else REMINDER_NOTIFICATION_ID,
        notification,
    )
    true
}

private fun existingReminderIntent(context: Context, oneShot: Boolean): PendingIntent? {
    val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMINDER_TRIGGER)
    val identityFlags = PendingIntent.FLAG_IMMUTABLE or if (oneShot) PendingIntent.FLAG_ONE_SHOT else 0
    return PendingIntent.getBroadcast(
        context, REMINDER_REQUEST_CODE, intent, identityFlags or PendingIntent.FLAG_NO_CREATE,
    )
}

private fun clearReminderAlarm(context: Context, manager: AlarmManager?) {
    // Cancel both the current one-shot token and any alarm scheduled by a previous app version.
    existingReminderIntent(context, oneShot = true)?.cancel()
    existingReminderIntent(context, oneShot = false)?.let { legacy ->
        manager?.cancel(legacy)
        legacy.cancel()
    }
}
