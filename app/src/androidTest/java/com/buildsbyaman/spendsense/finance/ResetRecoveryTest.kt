package com.buildsbyaman.spendsense.finance

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.platform.app.InstrumentationRegistry
import com.buildsbyaman.spendsense.preferences.ProfilePreferences
import com.buildsbyaman.spendsense.ui.backup.finishPendingBackupRestore
import com.buildsbyaman.spendsense.ui.backup.resetLocalData
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ResetRecoveryTest {
    @Test fun recoveryMarkerSurvivesFailedPreferenceCommit() = runBlocking {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val suffix = UUID.randomUUID().toString()
        val dbName = "reset-$suffix.db"
        var failCommit = false
        val context = object : ContextWrapper(base) {
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
                val prefs = base.getSharedPreferences("$name-$suffix", mode)
                return object : SharedPreferences by prefs {
                    override fun edit(): SharedPreferences.Editor {
                        val editor = prefs.edit()
                        return object : SharedPreferences.Editor by editor {
                            override fun commit(): Boolean = if (failCommit) false else editor.commit()
                        }
                    }
                }
            }
        }
        try {
            LedgerStore(base, dbName).use { store ->
                ProfilePreferences.saveName(context, "Test name")
                failCommit = true
                assertTrue(runCatching { resetLocalData(context, store) }.isFailure)
                assertNotNull(store.pendingRestorePreferences())
                failCommit = false
                finishPendingBackupRestore(context, store)
                assertNull(store.pendingRestorePreferences())
                assertNull(ProfilePreferences.loadName(context))
            }
        } finally {
            base.deleteDatabase(dbName)
            for (name in listOf("reminders", "local_alert_delivery", "profile", "support_reminders", "demo_data")) {
                base.deleteSharedPreferences("$name-$suffix")
            }
        }
    }
}
