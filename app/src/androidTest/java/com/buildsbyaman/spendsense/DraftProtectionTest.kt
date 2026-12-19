package com.buildsbyaman.spendsense

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.Role
import com.buildsbyaman.spendsense.ui.backup.BackupPasswordDialog
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.rememberDraftDismiss
import org.junit.Rule
import org.junit.Test

class DraftProtectionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun backupPasswordControlsRemainReachableWithLargeText() {
        var submitted = ""
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                SpendsenseTheme(darkTheme = true, dynamicColor = false) {
                    BackupPasswordDialog(creating = false, onDismiss = {}, onSubmit = { submitted = it })
                }
            }
        }
        val password = compose.onNode(hasText("Backup password") and hasSetTextAction())
        password.performScrollTo().performTextInput("test-password")
        password.assert(SemanticsMatcher.expectValue(SemanticsProperties.IsPasswordObfuscated, true))
        compose.onNodeWithText("Unlock").performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals("test-password", submitted) }
    }

    @Test fun changedDraftCanStayOrBeDiscardedAtLargeFontScale() {
        compose.setContent {
            var editing by remember { mutableStateOf(true) }
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                Box(Modifier.size(width = 320.dp, height = 420.dp)) {
                    SpendSenseDialogHost(visible = editing, onDismissRequest = { editing = false }) {
                        val dismiss = rememberDraftDismiss(dirty = true, onDismiss = { editing = false })
                        Button(onClick = dismiss) { Text("Close editor") }
                    }
                }
            }
        }
        compose.onNodeWithText("Close editor").performClick()
        compose.onNodeWithText("Keep editing").assertIsDisplayed().performClick()
        compose.onNodeWithText("Close editor").assertIsDisplayed().performClick()
        compose.onNodeWithText("Discard").assertIsDisplayed().performClick()
        compose.onNodeWithText("Close editor").assertDoesNotExist()
    }
}
