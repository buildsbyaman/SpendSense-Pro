package com.buildsbyaman.spendsense.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

internal sealed interface LedgerReportState<out T> {
    data object Loading : LedgerReportState<Nothing>
    data class Ready<T>(val value: T) : LedgerReportState<T>
    data class Failed(val retry: () -> Unit) : LedgerReportState<Nothing>
}

@Composable
internal fun <T> rememberLedgerReport(
    enabled: Boolean,
    vararg keys: Any?,
    load: suspend () -> T,
): LedgerReportState<T> {
    var lastReadyValue by remember { mutableStateOf<T?>(null) }
    var result by remember(enabled, *keys) {
        mutableStateOf<LedgerReportState<T>>(
            lastReadyValue?.let { LedgerReportState.Ready(it) } ?: LedgerReportState.Loading,
        )
    }
    var attempt by remember(enabled, *keys) { mutableIntStateOf(0) }
    val latestLoad by rememberUpdatedState(load)
    LaunchedEffect(enabled, attempt, *keys) {
        if (!enabled) return@LaunchedEffect
        if (result is LedgerReportState.Failed) {
            result = LedgerReportState.Loading
        }
        try {
            val loaded = latestLoad()
            lastReadyValue = loaded
            result = LedgerReportState.Ready(loaded)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (result !is LedgerReportState.Ready) {
                result = LedgerReportState.Failed { attempt++ }
            }
        }
    }
    return result
}

@Composable
internal fun LedgerReportIndicator(
    state: LedgerReportState<*>,
    loading: @Composable () -> Unit = { LoadingSummarySkeleton("Loading data") },
) {
    when (state) {
        LedgerReportState.Loading -> loading()
        is LedgerReportState.Failed -> Box(
            Modifier.fillMaxWidth().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            TextButton(onClick = state.retry) { Text("Retry loading data") }
        }
        is LedgerReportState.Ready -> Unit
    }
}
