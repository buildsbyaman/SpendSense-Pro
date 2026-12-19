package com.buildsbyaman.spendsense.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.buildsbyaman.spendsense.platform.DisplayRefreshRateMode

// KTX edit(commit = true) discards the result. These callers must detect disk write failures.
@android.annotation.SuppressLint("UseKtx")
internal inline fun SharedPreferences.commitChanges(update: SharedPreferences.Editor.() -> Unit): Boolean {
    val editor = edit()
    editor.update()
    return editor.commit()
}

internal enum class ProfileAppearance { System, Light, Dark }

internal data class ProfileSettings(
    val appearance: ProfileAppearance = ProfileAppearance.Light,
    val refreshRate: DisplayRefreshRateMode = DisplayRefreshRateMode.Hz90,
    val monthStartDay: Int = 1,
    val appLock: Boolean = false,
    val avatarFile: String? = null,
    val expandWalletsOnScroll: Boolean = false,
    val primaryColorArgb: Long? = null,
    val secondaryColorArgb: Long? = null,
)

internal object ProfilePreferences {
    private const val PREFS_NAME = "profile"
    private const val KEY_NAME = "name"
    private const val KEY_APPEARANCE = "appearance"
    private const val KEY_REFRESH_RATE = "refresh_rate"
    private const val KEY_MONTH_START = "month_start"
    private const val KEY_APP_LOCK = "app_lock"
    private const val KEY_AVATAR = "avatar_file"
    private const val KEY_EXPAND_WALLETS_ON_SCROLL = "expand_wallets_on_scroll"
    private const val KEY_PRIMARY_COLOR = "primary_color"
    private const val KEY_SECONDARY_COLOR = "secondary_color"
    private const val KEY_PENDING_APP_GUIDE = "pending_app_guide"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadName(context: Context): String? =
        prefs(context).getString(KEY_NAME, null)

    fun saveName(context: Context, name: String) {
        prefs(context).edit { putString(KEY_NAME, name) }
    }

    fun isAppLockEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_APP_LOCK, false)

    fun hasSavedAppearance(context: Context): Boolean =
        prefs(context).contains(KEY_APPEARANCE)

    fun loadSettings(context: Context): ProfileSettings {
        val store = prefs(context)
        return ProfileSettings(
            appearance = ProfileAppearance.entries.firstOrNull {
                it.name == store.getString(KEY_APPEARANCE, null)
            } ?: ProfileAppearance.Light,
            refreshRate = DisplayRefreshRateMode.fromStorage(
                store.getString(KEY_REFRESH_RATE, null),
            ),
            monthStartDay = store.getInt(KEY_MONTH_START, 1).coerceIn(1, 31),
            appLock = store.getBoolean(KEY_APP_LOCK, false),
            avatarFile = store.getString(KEY_AVATAR, null),
            expandWalletsOnScroll = store.getBoolean(KEY_EXPAND_WALLETS_ON_SCROLL, false),
            primaryColorArgb = store.loadOptionalColorArgb(KEY_PRIMARY_COLOR),
            secondaryColorArgb = store.loadOptionalColorArgb(KEY_SECONDARY_COLOR),
        )
    }

    fun saveSettings(context: Context, settings: ProfileSettings) {
        prefs(context).edit { putSettings(settings) }
    }

    fun saveNewProfile(context: Context, name: String, settings: ProfileSettings) {
        prefs(context).edit {
            putString(KEY_NAME, name)
            putBoolean(KEY_PENDING_APP_GUIDE, true)
            putSettings(settings)
        }
    }

    fun isAppGuidePending(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PENDING_APP_GUIDE, false)

    fun setAppGuidePending(context: Context, pending: Boolean) {
        prefs(context).edit {
            if (pending) putBoolean(KEY_PENDING_APP_GUIDE, true)
            else remove(KEY_PENDING_APP_GUIDE)
        }
    }

    fun commitRestored(context: Context, name: String?, settings: ProfileSettings) {
        val saved = prefs(context).commitChanges {
            if (name != null) putString(KEY_NAME, name)
            remove(KEY_PENDING_APP_GUIDE)
            putSettings(settings)
        }
        check(saved) { "Couldn’t save restored profile settings." }
    }

    private fun SharedPreferences.loadOptionalColorArgb(key: String): Long? =
        if (contains(key)) (getLong(key, 0L) or 0xFF000000L) and 0xFFFFFFFFL else null

    private fun SharedPreferences.Editor.putSettings(settings: ProfileSettings) {
        putString(KEY_APPEARANCE, settings.appearance.name)
        putString(KEY_REFRESH_RATE, settings.refreshRate.name)
        putInt(KEY_MONTH_START, settings.monthStartDay)
        putBoolean(KEY_APP_LOCK, settings.appLock)
        putBoolean(KEY_EXPAND_WALLETS_ON_SCROLL, settings.expandWalletsOnScroll)
        if (settings.avatarFile != null) {
            putString(KEY_AVATAR, settings.avatarFile)
        } else {
            remove(KEY_AVATAR)
        }
        if (settings.primaryColorArgb != null) {
            putLong(KEY_PRIMARY_COLOR, (settings.primaryColorArgb or 0xFF000000L) and 0xFFFFFFFFL)
        } else {
            remove(KEY_PRIMARY_COLOR)
        }
        if (settings.secondaryColorArgb != null) {
            putLong(KEY_SECONDARY_COLOR, (settings.secondaryColorArgb or 0xFF000000L) and 0xFFFFFFFFL)
        } else {
            remove(KEY_SECONDARY_COLOR)
        }
    }

    fun clear(context: Context, durable: Boolean = false) {
        if (durable) {
            check(prefs(context).commitChanges { clear() }) { "Couldn’t clear profile settings." }
        } else {
            prefs(context).edit { clear() }
        }
    }
}
