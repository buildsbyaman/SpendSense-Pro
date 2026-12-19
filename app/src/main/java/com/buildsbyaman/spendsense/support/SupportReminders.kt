package com.buildsbyaman.spendsense.support

import android.content.Context
import android.os.SystemClock
import androidx.core.content.edit
import com.buildsbyaman.spendsense.preferences.commitChanges
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal data class ReminderCycle(
    val count: Int = 0,
    val extended: Boolean = false,
    val due: Boolean = false,
) {
    fun open(): ReminderCycle {
        val next = (count + 1) % (if (extended) 30 else 5)
        return copy(count = next, due = next == 0)
    }

    fun supported() = ReminderCycle(extended = true)
}

internal fun cooldownElapsed(last: Long, now: Long): Boolean =
    last <= 0 || last > now || now - last >= Duration.ofDays(7).toMillis()

// Main-thread only. Visibility belongs to this opening and survives activity recreation.
internal object SupportReminders {
    private var cycle by mutableStateOf(ReminderCycle())
    var enabled by mutableStateOf(true)
        private set
    val visible get() = cycle.due && enabled
    private var newOpening = true
    private var stoppedAtElapsed: Long? = null
    var checkoutActive = false

    fun start(context: Context) {
        val stoppedAt = stoppedAtElapsed
        stoppedAtElapsed = null
        checkoutActive = false
        if (!newOpening || (stoppedAt != null && SystemClock.elapsedRealtime() - stoppedAt < 60_000L)) {
            newOpening = false
            return
        }
        newOpening = false
        val preferences = preferences(context)
        enabled = preferences.getBoolean("enabled", true)
        cycle = ReminderCycle(
            preferences.getInt("count", 0),
            preferences.getBoolean("extended", false),
        ).open()
        preferences.edit { putInt("count", cycle.count) }
    }

    fun stop() {
        newOpening = !checkoutActive
        stoppedAtElapsed = if (newOpening) SystemClock.elapsedRealtime() else null
    }

    fun dismiss() {
        cycle = cycle.copy(due = false)
    }

    fun eligible(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        val last = preferences(context).getLong("last_shown", 0L)
        return visible && cooldownElapsed(last, now)
    }

    fun shown(context: Context, now: Long = System.currentTimeMillis()) {
        preferences(context).edit { putLong("last_shown", now) }
    }

    fun setEnabled(context: Context, value: Boolean) {
        enabled = value
        dismiss()
        preferences(context).edit { putBoolean("enabled", value) }
    }

    suspend fun clear(context: Context) {
        withContext(Dispatchers.IO) {
            check(preferences(context).commitChanges { clear() }) { "Couldn’t clear support reminders." }
        }
        withContext(Dispatchers.Main) {
            cycle = ReminderCycle()
            enabled = true
        }
    }

    fun supported(context: Context) {
        cycle = cycle.supported()
        preferences(context).edit {
            putBoolean("extended", true)
            putInt("count", 0)
        }
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences("support_reminders", Context.MODE_PRIVATE)
}
