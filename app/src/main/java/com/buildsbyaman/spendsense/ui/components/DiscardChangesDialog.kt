package com.buildsbyaman.spendsense.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

@Composable
internal fun rememberDraftDismiss(dirty: Boolean, enabled: Boolean = true, onDismiss: () -> Unit): () -> Unit {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val request = {
        if (enabled) {
            if (dirty) confirm = true else onDismiss()
        }
    }
    val latestRequest by rememberUpdatedState(request)
    val guard = LocalDialogDismissGuard.current
    DisposableEffect(guard) {
        val callback: () -> Unit = { latestRequest() }
        guard?.request = callback
        onDispose { if (guard?.request === callback) guard.request = null }
    }
    if (confirm) DiscardChangesDialog(onKeepEditing = { confirm = false }, onDiscard = {
        confirm = false
        onDismiss()
    })
    return request
}

@Composable
internal fun DiscardChangesDialog(onKeepEditing: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeepEditing,
        title = { Text("Discard changes?") },
        text = { Text("Your unsaved changes will be lost.") },
        dismissButton = { TextButton(onClick = onKeepEditing) { Text("Keep editing") } },
        confirmButton = { TextButton(onClick = onDiscard) { Text("Discard") } },
    )
}
