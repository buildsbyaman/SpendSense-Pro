package com.buildsbyaman.spendsense.ui.backup

import android.content.Context
import com.buildsbyaman.spendsense.finance.BackupAppPreferences
import com.buildsbyaman.spendsense.demo.DemoDataSupport
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.readTransactionReminders
import com.buildsbyaman.spendsense.finance.toReminderJson
import com.buildsbyaman.spendsense.finance.LedgerSnapshot
import com.buildsbyaman.spendsense.finance.LedgerStore
import com.buildsbyaman.spendsense.finance.RestoredBackupResult
import com.buildsbyaman.spendsense.notifications.ReminderAlertStyle
import com.buildsbyaman.spendsense.notifications.ReminderFrequency
import com.buildsbyaman.spendsense.notifications.ReminderPreferences
import com.buildsbyaman.spendsense.notifications.ReminderSettings
import com.buildsbyaman.spendsense.notifications.ReminderType
import com.buildsbyaman.spendsense.notifications.cancelReminder
import com.buildsbyaman.spendsense.notifications.ensureReminderChannels
import com.buildsbyaman.spendsense.notifications.scheduleReminder
import com.buildsbyaman.spendsense.platform.DisplayRefreshRateMode
import com.buildsbyaman.spendsense.preferences.ProfileAppearance
import com.buildsbyaman.spendsense.preferences.ProfilePreferences
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.preferences.deleteProfileAvatar
import com.buildsbyaman.spendsense.preferences.deleteAllProfileAvatars
import com.buildsbyaman.spendsense.support.SupportReminders
import com.buildsbyaman.spendsense.preferences.restoreProfileAvatarFromBase64
import android.util.Log
import java.time.DayOfWeek
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val restoreCommitLock = Mutex()

internal class RestorePreferencesPendingException(cause: Exception) : IllegalStateException(
    "Ledger restored, but settings still need to be applied. Restart SpendSense Pro to retry.",
    cause,
)

internal class UnsupportedBackupSettingException(setting: String) :
    IllegalArgumentException("This backup uses an unsupported $setting setting.")

private inline fun <reified T : Enum<T>> restoreSetting(name: String, setting: String): T =
    enumValues<T>().firstOrNull { it.name.equals(name, ignoreCase = true) }
        ?: throw UnsupportedBackupSettingException(setting)

private data class RestorePreferences(
    val name: String?,
    val profile: ProfileSettings,
    val previousAvatar: String?,
    val reminder: ReminderSettings?,
) {
    fun encode(): String = JSONObject().apply {
        put("name", name)
        put("appearance", profile.appearance.name)
        put("refreshRate", profile.refreshRate.name)
        put("monthStartDay", profile.monthStartDay)
        put("appLock", profile.appLock)
        put("expandWalletsOnScroll", profile.expandWalletsOnScroll)
        profile.primaryColorArgb?.let { put("primaryColorArgb", it) }
        profile.secondaryColorArgb?.let { put("secondaryColorArgb", it) }
        put("avatar", profile.avatarFile)
        put("previousAvatar", previousAvatar)
        reminder?.let { settings ->
            put("reminder", JSONObject().apply {
                put("enabled", settings.enabled)
                put("hour", settings.hour)
                put("minute", settings.minute)
                put("type", settings.type.name)
                put("frequency", settings.frequency.name)
                put("weeklyDay", settings.weeklyDay.name)
                put("alertStyle", settings.alertStyle.name)
                put("skipIfLoggedToday", settings.skipIfLoggedToday)
                put("expenseCheckIn", settings.expenseCheckIn)
                put("budgetAlerts", settings.budgetAlerts)
                put("subscriptionAlerts", settings.subscriptionAlerts)
                put("cardBillAlerts", settings.cardBillAlerts)
                put("cardDueAlerts", settings.cardDueAlerts)
                put("cardBillDaysBefore", settings.cardBillDaysBefore)
                put("cardDueDaysBefore", settings.cardDueDaysBefore)
                put("subscriptionDaysBefore", settings.subscriptionDaysBefore)
                put("transactionReminders", settings.transactionReminders.toReminderJson())
            })
        }
    }.toString()

    companion object {
        fun decode(payload: String): RestorePreferences = JSONObject(payload).let { data ->
            RestorePreferences(
                name = data.optString("name").takeIf { data.has("name") },
                profile = ProfileSettings(
                    appearance = ProfileAppearance.valueOf(data.getString("appearance")),
                    refreshRate = DisplayRefreshRateMode.valueOf(data.getString("refreshRate")),
                    monthStartDay = data.getInt("monthStartDay"),
                    appLock = data.getBoolean("appLock"),
                    expandWalletsOnScroll = data.optBoolean("expandWalletsOnScroll", false),
                    primaryColorArgb = if (data.has("primaryColorArgb") && !data.isNull("primaryColorArgb")) {
                        data.getLong("primaryColorArgb")
                    } else null,
                    secondaryColorArgb = if (data.has("secondaryColorArgb") && !data.isNull("secondaryColorArgb")) {
                        data.getLong("secondaryColorArgb")
                    } else null,
                    avatarFile = data.optString("avatar").takeIf { data.has("avatar") },
                ),
                previousAvatar = data.optString("previousAvatar").takeIf { data.has("previousAvatar") },
                reminder = data.optJSONObject("reminder")?.let { b ->
                    ReminderSettings(
                        enabled = b.getBoolean("enabled"),
                        hour = b.getInt("hour"),
                        minute = b.getInt("minute"),
                        type = ReminderType.valueOf(b.getString("type")),
                        frequency = ReminderFrequency.valueOf(b.getString("frequency")),
                        weeklyDay = DayOfWeek.valueOf(b.getString("weeklyDay")),
                        alertStyle = ReminderAlertStyle.valueOf(b.getString("alertStyle")),
                        skipIfLoggedToday = b.getBoolean("skipIfLoggedToday"),
                        expenseCheckIn = b.optBoolean("expenseCheckIn", true),
                        budgetAlerts = b.optBoolean("budgetAlerts", false),
                        subscriptionAlerts = b.optBoolean("subscriptionAlerts", false),
                        cardBillAlerts = b.optBoolean("cardBillAlerts", false),
                        cardDueAlerts = b.optBoolean("cardDueAlerts", false),
                        cardBillDaysBefore = b.optInt(
                            "cardBillDaysBefore",
                            b.optInt("cardReminderDaysBefore", 1),
                        ).coerceIn(1, 14),
                        cardDueDaysBefore = b.optInt(
                            "cardDueDaysBefore",
                            b.optInt("cardReminderDaysBefore", 1),
                        ).coerceIn(1, 14),
                        subscriptionDaysBefore = b.optInt("subscriptionDaysBefore", 1).coerceIn(1, 14),
                        transactionReminders = readTransactionReminders(b.optJSONArray("transactionReminders")),
                    )
                },
            )
        }
    }
}

internal suspend fun withStableLedgerSnapshot(
    store: LedgerStore,
    snapshot: suspend () -> LedgerSnapshot,
): LedgerSnapshot = restoreCommitLock.withLock {
    check(store.pendingRestorePreferences() == null) { "Restart SpendSense Pro to finish recovering data before backing up." }
    snapshot()
}

internal suspend fun applyDemoLedgerChange(
    context: Context,
    store: LedgerStore,
    enabled: Boolean,
    prepare: suspend () -> Pair<Ledger, Map<Long, String>>,
): Ledger = withContext(NonCancellable) {
    restoreCommitLock.withLock {
        check(store.pendingRestorePreferences() == null) { "A previous restore is still being recovered." }
        val (ledger, walletNumbers) = prepare()
        val payload = JSONObject().put("demoModeEnabled", enabled).toString()
        val saved = store.restoreBackup(ledger, walletNumbers, pendingPreferences = payload)
        commitPendingRestorePreferences(context, store)
        saved
    }
}

/** The ledger and this recovery record are committed together by SQLite. */
internal suspend fun resetLocalData(context: Context, store: LedgerStore) = withContext(NonCancellable) {
    restoreCommitLock.withLock {
        store.deleteAllData(pendingReset = JSONObject().put("resetLocalData", true).toString())
        commitPendingRestorePreferences(context, store)
    }
}

internal suspend fun finishPendingBackupRestore(context: Context, store: LedgerStore) {
    restoreCommitLock.withLock { commitPendingRestorePreferences(context, store) }
}

private suspend fun commitPendingRestorePreferences(context: Context, store: LedgerStore) =
    withContext(Dispatchers.IO) {
        val payload = store.pendingRestorePreferences() ?: return@withContext
        val data = JSONObject(payload)
        if (data.optBoolean("resetLocalData")) {
            ReminderPreferences.clear(context, durable = true)
            cancelReminder(context)
            deleteAllProfileAvatars(context)
            DemoDataSupport.clearState(context, durable = true)
            ProfilePreferences.clear(context, durable = true)
            context.cacheDir.listFiles {_, name -> name.startsWith("spendsense-full-backup-") }
                ?.forEach { it.delete() }
            SupportReminders.clear(context)
            store.clearPendingRestorePreferences(payload)
            return@withContext
        }
        if (data.has("demoModeEnabled")) {
            DemoDataSupport.commitDemoEnabled(context, data.getBoolean("demoModeEnabled"))
            store.clearPendingRestorePreferences(payload)
            return@withContext
        }
        val pending = RestorePreferences.decode(payload)
        ProfilePreferences.commitRestored(context, pending.name, pending.profile)
        pending.reminder?.let { ReminderPreferences.save(context, it, durable = true) }
        DemoDataSupport.finishDemoAfterRestore(context)
        if (pending.previousAvatar != pending.profile.avatarFile) {
            deleteProfileAvatar(context, pending.previousAvatar)
        }
        pending.reminder?.let { reminder ->
            // Android alarm permission and availability remain local to the device.
            try {
                if (reminder.enabled) {
                    ensureReminderChannels(context)
                    scheduleReminder(context, reminder)
                } else {
                    cancelReminder(context)
                }
            } catch (_: SecurityException) {
                Log.w("SpendSenseRestore", "Could not update the reminder alarm after restoring settings.")
            }
        }
        store.clearPendingRestorePreferences(payload)
    }

internal suspend fun applyRestoredBackup(
    context: Context,
    store: LedgerStore,
    restoredResult: RestoredBackupResult,
    profileName: String,
    profileSettings: ProfileSettings,
    isWelcomeRestore: Boolean,
    onLedgerUpdated: (Ledger) -> Unit,
    onRename: (String) -> Unit,
    onRestoredProfileSettingsChange: (ProfileSettings) -> Unit,
    onReminderSettingsUpdated: (ReminderSettings) -> Unit,
) {
    withContext(NonCancellable) {
        restoreCommitLock.withLock {
            check(store.pendingRestorePreferences() == null) { "A previous restore is still being recovered. Restart SpendSense Pro to retry." }
            val restoredPrefs = restoredResult.preferences ?: BackupAppPreferences()
            val appearance = restoredPrefs.appearance?.let { restoreSetting<ProfileAppearance>(it, "appearance") }
                ?: profileSettings.appearance
            val refreshRate = restoredPrefs.refreshRate?.let {
                restoreSetting<DisplayRefreshRateMode>(it, "refresh rate")
            } ?: profileSettings.refreshRate
            val nextReminder = restoredPrefs.reminder?.let { rem ->
                ReminderSettings(
                    enabled = rem.enabled,
                    hour = rem.hour,
                    minute = rem.minute,
                    type = restoreSetting<ReminderType>(rem.type, "reminder message"),
                    frequency = restoreSetting<ReminderFrequency>(rem.frequency, "reminder frequency"),
                    weeklyDay = restoreSetting<DayOfWeek>(rem.weeklyDay, "reminder weekday"),
                    alertStyle = restoreSetting<ReminderAlertStyle>(rem.alertStyle, "reminder alert style"),
                    skipIfLoggedToday = rem.skipIfLoggedToday,
                    expenseCheckIn = rem.expenseCheckIn,
                    budgetAlerts = rem.budgetAlerts,
                    subscriptionAlerts = rem.subscriptionAlerts,
                    cardBillAlerts = rem.cardBillAlerts,
                    cardDueAlerts = rem.cardDueAlerts,
                    cardBillDaysBefore = rem.cardBillDaysBefore,
                    cardDueDaysBefore = rem.cardDueDaysBefore,
                    subscriptionDaysBefore = rem.subscriptionDaysBefore,
                    transactionReminders = rem.transactionReminders,
                ).normalized()
            }
            val stagedAvatar = restoredPrefs.avatarBase64?.let { base64 ->
                requireNotNull(restoreProfileAvatarFromBase64(context, base64)) {
                    "The backup contains an invalid profile photo."
                }
            }
            val nextProfile = profileSettings.copy(
                avatarFile = when {
                    stagedAvatar != null -> stagedAvatar
                    restoredPrefs.includesAvatar -> null
                    else -> profileSettings.avatarFile
                },
                appearance = appearance,
                refreshRate = refreshRate,
                monthStartDay = restoredPrefs.monthStartDay ?: profileSettings.monthStartDay,
                appLock = restoredPrefs.appLock ?: profileSettings.appLock,
                expandWalletsOnScroll = restoredPrefs.expandWalletsOnScroll ?: profileSettings.expandWalletsOnScroll,
                primaryColorArgb = if (restoredPrefs.includesThemeColors) {
                    restoredPrefs.primaryColorArgb
                } else {
                    profileSettings.primaryColorArgb
                },
                secondaryColorArgb = if (restoredPrefs.includesThemeColors) {
                    restoredPrefs.secondaryColorArgb
                } else {
                    profileSettings.secondaryColorArgb
                },
            )
            val nextName = restoredPrefs.profileName ?: profileName.takeIf { isWelcomeRestore }
            val pending = RestorePreferences(nextName, nextProfile, profileSettings.avatarFile, nextReminder)
            val savedLedger = try {
                store.restoreBackup(restoredResult.ledger, restoredResult.walletNumbers, pending.encode())
            } catch (error: Exception) {
                withContext(Dispatchers.IO) { deleteProfileAvatar(context, stagedAvatar) }
                throw error
            }
            try {
                commitPendingRestorePreferences(context, store)
            } catch (error: Exception) {
                onLedgerUpdated(savedLedger)
                throw RestorePreferencesPendingException(error)
            }
            nextName?.let(onRename)
            onRestoredProfileSettingsChange(nextProfile)
            nextReminder?.let(onReminderSettingsUpdated)
            onLedgerUpdated(savedLedger)
        }
    }
}
