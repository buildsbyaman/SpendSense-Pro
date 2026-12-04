package com.buildsbyaman.spendsense.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.buildsbyaman.spendsense.platform.DisplayRefreshRateMode

internal enum class ProfileAppearance { System, Light, Dark }

internal data class ProfileSettings(
    val appearance: ProfileAppearance = ProfileAppearance.System,
    val refreshRate: DisplayRefreshRateMode = DisplayRefreshRateMode.Hz90,
    val monthStartDay: Int = 1,
    val appLock: Boolean = false,
    val avatarFile: String? = null,
)

internal object ProfilePreferences {
    private const val PREFS_NAME = "profile"
    private const val KEY_NAME = "name"
    private const val KEY_APPEARANCE = "appearance"
    private const val KEY_REFRESH_RATE = "refresh_rate"
    private const val KEY_MONTH_START = "month_start"
    private const val KEY_APP_LOCK = "app_lock"
    private const val KEY_AVATAR = "avatar_file"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadName(context: Context): String? =
        prefs(context).getString(KEY_NAME, null)

    fun saveName(context: Context, name: String) {
        prefs(context).edit { putString(KEY_NAME, name) }
    }

    fun isAppLockEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_APP_LOCK, false)

    fun loadSettings(context: Context): ProfileSettings {
        val store = prefs(context)
        return ProfileSettings(
            appearance = ProfileAppearance.entries.firstOrNull {
                it.name == store.getString(KEY_APPEARANCE, null)
            } ?: ProfileAppearance.System,
            refreshRate = DisplayRefreshRateMode.fromStorage(
                store.getString(KEY_REFRESH_RATE, null),
            ),
            monthStartDay = store.getInt(KEY_MONTH_START, 1).coerceIn(1, 31),
            appLock = store.getBoolean(KEY_APP_LOCK, false),
            avatarFile = store.getString(KEY_AVATAR, null),
        )
    }

    fun saveSettings(context: Context, settings: ProfileSettings) {
        prefs(context).edit { putSettings(settings) }
    }

    fun saveNewProfile(context: Context, name: String, settings: ProfileSettings) {
        prefs(context).edit {
            putString(KEY_NAME, name)
            putSettings(settings)
        }
    }

    fun commitRestored(context: Context, name: String?, settings: ProfileSettings) {
        val editor = prefs(context).edit()
        if (name != null) editor.putString(KEY_NAME, name)
        editor.putSettings(settings)
        check(editor.commit()) { "Couldn’t save restored profile settings." }
    }

    private fun SharedPreferences.Editor.putSettings(settings: ProfileSettings) {
        putString(KEY_APPEARANCE, settings.appearance.name)
        putString(KEY_REFRESH_RATE, settings.refreshRate.name)
        putInt(KEY_MONTH_START, settings.monthStartDay)
        putBoolean(KEY_APP_LOCK, settings.appLock)
        if (settings.avatarFile != null) {
            putString(KEY_AVATAR, settings.avatarFile)
        } else {
            remove(KEY_AVATAR)
        }
    }

    fun clear(context: Context) {
        prefs(context).edit { clear() }
    }
}
