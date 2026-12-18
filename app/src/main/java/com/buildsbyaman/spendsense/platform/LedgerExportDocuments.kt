package com.buildsbyaman.spendsense.platform

import android.content.Context
import android.net.Uri
import com.buildsbyaman.spendsense.finance.BackupAppPreferences
import com.buildsbyaman.spendsense.finance.BackupReminderPreferences
import com.buildsbyaman.spendsense.finance.ExportFormat
import com.buildsbyaman.spendsense.finance.ExportRequest
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.finance.writeExport
import com.buildsbyaman.spendsense.notifications.ReminderSettings
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.preferences.encodeProfileAvatarBase64
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun exportBackupPreferences(
    context: Context,
    name: String,
    settings: ProfileSettings,
    reminder: ReminderSettings,
    includeAvatar: Boolean,
    fullBackup: Boolean,
): BackupAppPreferences {
    val avatar = if (includeAvatar) encodeProfileAvatarBase64(context, settings.avatarFile) else null
    if (fullBackup && settings.avatarFile != null) {
        checkNotNull(avatar) { "The saved profile photo could not be read." }
    }
    return BackupAppPreferences(
        profileName = name.takeIf { it.isNotBlank() },
        appearance = settings.appearance.name,
        refreshRate = settings.refreshRate.name,
        monthStartDay = settings.monthStartDay,
        appLock = settings.appLock,
        expandWalletsOnScroll = settings.expandWalletsOnScroll,
        primaryColorArgb = settings.primaryColorArgb,
        secondaryColorArgb = settings.secondaryColorArgb,
        includesThemeColors = true,
        avatarBase64 = avatar,
        includesAvatar = includeAvatar && (avatar != null || settings.avatarFile == null),
        reminder = BackupReminderPreferences(
            enabled = reminder.enabled,
            hour = reminder.hour,
            minute = reminder.minute,
            type = reminder.type.name,
            frequency = reminder.frequency.name,
            weeklyDay = reminder.weeklyDay.name,
            alertStyle = reminder.alertStyle.name,
            skipIfLoggedToday = reminder.skipIfLoggedToday,
            expenseCheckIn = reminder.expenseCheckIn,
            budgetAlerts = reminder.budgetAlerts,
            subscriptionAlerts = reminder.subscriptionAlerts,
            cardBillAlerts = reminder.cardBillAlerts,
            cardDueAlerts = reminder.cardDueAlerts,
            cardBillDaysBefore = reminder.cardBillDaysBefore,
            cardDueDaysBefore = reminder.cardDueDaysBefore,
            subscriptionDaysBefore = reminder.subscriptionDaysBefore,
            transactionReminders = reminder.transactionReminders,
        ),
    )
}

internal suspend fun saveLedgerExport(
    context: Context,
    uri: Uri,
    ledger: Ledger,
    request: ExportRequest,
    zone: ZoneId,
    store: LedgerStore?,
    profileName: String,
    profileSettings: ProfileSettings,
    reminderSettings: ReminderSettings,
) = withContext(Dispatchers.IO) {
    val preferences = if (request.includePreferences) {
        exportBackupPreferences(
            context, profileName, profileSettings, reminderSettings,
            includeAvatar = request.format == ExportFormat.Json,
            fullBackup = false,
        )
    } else {
        null
    }
    val stream = checkNotNull(context.contentResolver.openOutputStream(uri, "wt"))
    stream.bufferedWriter(Charsets.UTF_8).use { writer ->
        if (store != null) {
            store.writeExport(ledger, writer, request, zone, preferences)
        } else {
            ledger.writeExport(writer, request, zone, preferences = preferences)
        }
    }
}
