package com.buildsbyaman.spendsense

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buildsbyaman.spendsense.finance.TransactionReminder
import com.buildsbyaman.spendsense.finance.TransactionReminderCadence
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.ui.reminders.TransactionReminderEditor
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TransactionReminderEditorTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun editorCreatesIncomeReminderWithSelectedFrequency() {
        var saved: TransactionReminder? = null
        compose.setContent {
            SpendsenseTheme(darkTheme = false, dynamicColor = false) {
                TransactionReminderEditor(
                    existing = null,
                    onDismiss = {},
                    onSave = { saved = it },
                    onRemove = {},
                )
            }
        }

        compose.onNodeWithText("Save reminder").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextInput("Payday")
        compose.onNodeWithText("Income").performScrollTo().performClick()
        compose.onNodeWithText("Weekly").performScrollTo().performClick()
        compose.onNodeWithText("Save reminder").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals("Payday", saved?.label)
            assertEquals(TransactionType.Income, saved?.type)
            assertEquals(TransactionReminderCadence.Weekly, saved?.cadence)
            assertEquals(true, saved?.enabled)
        }
    }
}
