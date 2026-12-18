package com.buildsbyaman.spendsense.ui.backup

import android.net.Uri
import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.buildsbyaman.spendsense.demo.DemoDataSupport
import com.buildsbyaman.spendsense.finance.BackupAppPreferences
import com.buildsbyaman.spendsense.finance.FullBackup
import com.buildsbyaman.spendsense.platform.inspectBackupDocument
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.MinimumBackupPasswordLength
import com.buildsbyaman.spendsense.finance.RestoredBackupResult
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.finance.calculateBalances
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerEditorHeader
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.StatusMessageDialog
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardNegative
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import com.buildsbyaman.spendsense.ui.theme.negativeBalanceColor
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

import com.buildsbyaman.spendsense.finance.BackupEnvelope

internal data class PendingRestorePreview(
    val fileName: String,
    val result: RestoredBackupResult,
)

@Composable
internal fun RestoreScreen(
    ledger: Ledger,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onRestoreSuccess: (String) -> Unit = {},
    onRestore: suspend (RestoredBackupResult) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var busy by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<PendingRestorePreview?>(null) }
    var encryptedBackup by remember { mutableStateOf<Pair<String, JSONObject>?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun inspectRestoreUri(uri: Uri?) {
        if (uri == null || busy) return
        busy = true
        scope.launch {
            try {
                val file = inspectBackupDocument(context, uri)
                when (val envelope = file.second) {
                    is BackupEnvelope.Encrypted -> {
                        passwordError = null
                        encryptedBackup = file.first to envelope.json
                    }
                    is BackupEnvelope.LegacyUnencrypted -> {
                        val result = withContext(Dispatchers.IO) { FullBackup.readLegacy(envelope.json) }
                        pendingRestore = PendingRestorePreview(file.first, result)
                    }
                    is BackupEnvelope.JsonExport -> {
                        val result = withContext(Dispatchers.IO) { FullBackup.readExport(envelope.json) }
                        pendingRestore = PendingRestorePreview(file.first, result)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage = (error as? IllegalArgumentException)?.message
                    ?: "SpendSense Pro couldn’t read this backup file."
            } finally {
                busy = false
            }
        }
    }

    fun unlockBackup(file: Pair<String, JSONObject>, password: String) {
        if (busy) return
        busy = true
        passwordError = null
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { FullBackup.read(file.second, password) }
                encryptedBackup = null
                pendingRestore = PendingRestorePreview(file.first, result)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                passwordError = if (error is IllegalArgumentException) error.message else null
                if (passwordError == null) passwordError = "This encrypted backup could not be opened."
            } finally {
                busy = false
            }
        }
    }

    fun confirmRestore(pending: PendingRestorePreview) {
        if (busy) return
        pendingRestore = null
        busy = true
        scope.launch {
            try {
                onRestore(pending.result)
                onRestoreSuccess(
                    when {
                        pending.result.isLegacy -> "Legacy backup restored"
                        pending.result.missingDetails.isNotEmpty() -> "Exported JSON restored"
                        else -> "Full backup restored"
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage = when {
                    error is RestorePreferencesPendingException || error is UnsupportedBackupSettingException -> error.message
                    error.message == "The backup contains an invalid profile photo." -> error.message
                    else -> "SpendSense Pro couldn’t apply this backup."
                }
            } finally {
                busy = false
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        inspectRestoreUri(it)
    }

    encryptedBackup?.let { file ->
        BackupPasswordDialog(
            creating = false,
            busy = busy,
            error = passwordError,
            onDismiss = { if (!busy) encryptedBackup = null },
            onSubmit = { unlockBackup(file, it) },
        )
    }

    BackHandler {
        when {
            pendingRestore != null && !busy -> pendingRestore = null
            errorMessage != null -> errorMessage = null
            !busy -> onBack()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DashboardCanvas),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            LedgerEditorHeader(
                title = "Restore",
                onBack = onBack,
                enabled = !busy,
            )

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Current ledger overview
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(DashboardCard)
                        .background(DashboardSurface)
                        .border(1.dp, DashboardBorder, DashboardCard)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Current ledger", style = dashboardType(12, medium = true, color = DashboardMuted))
                        Text(ledger.unit.label, style = dashboardType(12, medium = true))
                    }
                    Text(countSummary(ledger), style = dashboardType(18, medium = true))
                    val currentBalance = ledger.wallets.sumOf { it.balance }
                    Text(
                        buildAnnotatedString {
                            append("Total balance ")
                            if (currentBalance < 0L) {
                                withStyle(SpanStyle(color = DashboardNegative)) {
                                    append(ledger.formatAmount(currentBalance))
                                }
                            } else {
                                append(ledger.formatAmount(currentBalance))
                            }
                        },
                        style = dashboardType(13, medium = true),
                    )
                    Text(
                        "An encrypted full backup can restore saved account and card numbers and your profile photo.",
                        style = dashboardType(12, color = DashboardMuted),
                    )
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(DashboardCard)
                        .border(1.dp, DashboardBorder, DashboardCard)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Restore from backup",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(16, medium = true),
                        )
                        Text(
                            "Choose a SpendSense Pro backup or exported JSON file to review its contents. Encrypted backups require their original password.",
                            style = dashboardType(12, color = DashboardMuted),
                        )
                    }

                    HorizontalDivider(color = DashboardBorder)

                    Text(
                        "Restoring replaces current wallets, transactions, categories, budgets, subscriptions, and saved preferences.",
                        style = dashboardType(12, color = DashboardMuted),
                    )

                    Button(
                        onClick = {
                            restoreLauncher.launch(arrayOf("application/json", "application/octet-stream"))
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DashboardInk,
                            contentColor = DashboardCanvas,
                            disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                            disabledContentColor = DashboardMuted,
                        ),
                    ) {
                        Text(
                            if (busy) "Working…" else "Choose backup",
                            style = dashboardType(14, medium = true, color = Color.Unspecified),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    SpendSenseDialogHost(
        targetState = pendingRestore,
        onDismissRequest = { if (!busy) pendingRestore = null },
    ) { pending ->
        RestoreConfirmDialog(
            preview = pending,
            onDismiss = { if (!busy) pendingRestore = null },
            onConfirm = { confirmRestore(pending) },
        )
    }

    SpendSenseDialogHost(
        targetState = errorMessage,
        onDismissRequest = { errorMessage = null },
    ) { message ->
        StatusMessageDialog(
            title = "Couldn’t process file",
            glyph = HomeGlyph.Database,
            message = message,
            onDismiss = { errorMessage = null },
        )
    }
}

@Composable
private fun RestoreConfirmDialog(
    preview: PendingRestorePreview,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        RestoreConfirmDialogContent(
            preview = preview,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
    }
}

@Composable
internal fun RestoreConfirmDialogContent(
    preview: PendingRestorePreview,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val restored = preview.result.ledger
    val totalBalanceAmount = restored.wallets.sumOf { it.balance }
    val totalBalance = restored.formatAmount(totalBalanceAmount)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .widthIn(max = 400.dp),
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp,
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .background(DashboardSurface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(HomeGlyph.Database, DashboardInk, Modifier.size(22.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Replace your ledger?",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(21, medium = true),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BackupDetailRow("File", preview.fileName)
                BackupDetailRow("Contents", countSummary(restored, hasPreferences = preview.result.preferences != null))
                BackupDetailRow("Currency", restored.unit.label)
                BackupDetailRow(
                    "Balance",
                    totalBalance,
                    valueColor = negativeBalanceColor(totalBalanceAmount, DashboardInk),
                )
            }

            if (preview.result.missingDetails.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(DashboardSurface)
                        .border(1.dp, DashboardBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "What will be missing",
                        style = dashboardType(12, medium = true, color = DashboardDanger),
                    )
                    preview.result.missingDetails.forEach { detail ->
                        Text(
                            "• $detail",
                            style = dashboardType(12, color = DashboardMuted),
                        )
                    }
                }
            }

            val demoActive = DemoDataSupport.isDemoDataEnabled(LocalContext.current)
            Text(
                when {
                    preview.result.missingDetails.isNotEmpty() ->
                        "This replaces your current ledger with the contents of this exported JSON file."
                    preview.result.isLegacy -> "This replaces your current ledger. Legacy backups preserve wallet endings where present. You’ll need to re-enter any full wallet numbers."
                    demoActive -> "This replaces your personal ledger and exits Demo Mode."
                    else -> "This replaces your current ledger and saved wallet numbers with the contents of the file."
                },
                style = dashboardType(12, color = DashboardMuted),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(CircleShape)
                        .background(DashboardInk.copy(alpha = 0.06f))
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                    ),
                ) {
                    Text("Restore", style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }
}

@Composable
private fun BackupDetailRow(
    label: String,
    value: String,
    valueColor: Color = DashboardInk,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            modifier = Modifier.widthIn(min = 66.dp),
            style = dashboardType(12, color = DashboardMuted),
        )
        Text(
            value,
            modifier = Modifier.weight(1f),
            style = dashboardType(13, medium = true, color = valueColor),
        )
    }
}

private fun countSummary(
    ledger: Ledger,
    includeDetails: Boolean = true,
    hasPreferences: Boolean = false,
): String = buildList {
    val w = ledger.wallets.size
    val t = ledger.transactions.size
    add("$w ${if (w == 1) "wallet" else "wallets"}")
    add("$t ${if (t == 1) "transaction" else "transactions"}")
    if (includeDetails) {
        if (ledger.budgets.isNotEmpty()) {
            val b = ledger.budgets.size
            add("$b ${if (b == 1) "budget" else "budgets"}")
        }
        if (ledger.subscriptions.isNotEmpty()) {
            val s = ledger.subscriptions.size
            add("$s ${if (s == 1) "subscription" else "subscriptions"}")
        }
        if (ledger.customCategories.isNotEmpty()) {
            val c = ledger.customCategories.size
            add("$c custom ${if (c == 1) "category" else "categories"}")
        }
        if (hasPreferences) {
            add("Settings")
        }
    }
}.joinToString(" · ")

@Composable
internal fun BackupPasswordDialog(
    creating: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
    busy: Boolean = false,
    error: String? = null,
) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val mismatch = confirmation.isNotEmpty() && password != confirmation
    val valid = if (creating) password.length >= MinimumBackupPasswordLength &&
        password.isNotBlank() && password == confirmation else password.isNotEmpty()

    SpendSenseDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = !busy, dismissOnClickOutside = !busy),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier.size(42.dp).background(DashboardSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Lock, DashboardInk, Modifier.size(20.dp))
                    }
                    Text(
                        if (creating) "Set a backup password" else "Unlock backup",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(21, medium = true),
                    )
                }
                if (creating) {
                    Text(
                        "Use at least $MinimumBackupPasswordLength characters. Keep this password to restore your backup.",
                        style = dashboardType(13, color = DashboardMuted),
                    )
                }
                BackupPasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Backup password",
                    visibilityLabel = "backup password",
                    enabled = !busy,
                )
                if (creating) {
                    BackupPasswordField(
                        value = confirmation,
                        onValueChange = { confirmation = it },
                        label = "Confirm password",
                        visibilityLabel = "confirmation password",
                        enabled = !busy,
                        mismatch = mismatch,
                    )
                }
                if (error != null) Text(error, style = dashboardType(13, color = DashboardDanger))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !busy,
                        colors = ButtonDefaults.textButtonColors(contentColor = DashboardInk),
                    ) {
                        Text("Cancel", style = dashboardType(14, medium = true, color = Color.Unspecified))
                    }
                    Button(
                        enabled = valid && !busy,
                        onClick = {
                            val entered = password
                            password = ""
                            confirmation = ""
                            onSubmit(entered)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = DashboardInk, contentColor = DashboardCanvas),
                    ) {
                        Text(
                            if (creating) "Choose where to save" else if (busy) "Unlocking…" else "Unlock",
                            style = dashboardType(14, medium = true, color = Color.Unspecified),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visibilityLabel: String,
    enabled: Boolean,
    mismatch: Boolean = false,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(enabled) {
        if (!enabled) visible = false
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(label) },
        singleLine = true,
        isError = mismatch,
        supportingText = if (mismatch) {
            { Text("Passwords don’t match.") }
        } else null,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(
                onClick = { visible = !visible },
                enabled = enabled,
                modifier = Modifier.semantics {
                    contentDescription = if (visible) "Hide $visibilityLabel" else "Show $visibilityLabel"
                },
            ) {
                HomeIcon(
                    if (visible) HomeGlyph.EyeOff else HomeGlyph.Eye,
                    if (enabled) DashboardInk else DashboardMuted,
                    Modifier.size(21.dp),
                )
            }
        },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = DashboardInk,
            unfocusedTextColor = DashboardInk,
            focusedBorderColor = DashboardInk,
            unfocusedBorderColor = DashboardBorder,
            focusedLabelColor = DashboardInk,
            unfocusedLabelColor = DashboardMuted,
            cursorColor = DashboardInk,
        ),
    )
}

private fun previewBackupLedger(): Ledger {
    val wallets = listOf(
        Wallet(1, "Everyday Bank", WalletType.Bank, 50_000_00),
        Wallet(2, "Cash", WalletType.Cash, 4_500_00),
    )
    val transactions = listOf(
        Transaction(1, "Salary", 85_000_00, TransactionType.Income, "Salary", Instant.parse("2026-12-01T09:00:00Z"), 1),
        Transaction(2, "Groceries", 2_450_00, TransactionType.Expense, "Food & drink", Instant.parse("2026-12-01T14:30:00Z"), 1),
    )
    return Ledger("INR", calculateBalances(wallets, transactions), transactions)
}

@Preview(name = "Restore light", showBackground = true, widthDp = 393, heightDp = 820)
@Composable
private fun RestoreScreenPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas, contentColor = DashboardInk) { insets ->
            RestoreScreen(
                ledger = previewBackupLedger(),
                modifier = Modifier.padding(insets),
                onBack = {},
                onRestore = {},
            )
        }
    }
}

@Preview(name = "Restore dark", showBackground = true, widthDp = 393, heightDp = 820)
@Composable
private fun RestoreScreenPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(containerColor = DashboardCanvas, contentColor = DashboardInk) { insets ->
                RestoreScreen(
                    ledger = previewBackupLedger(),
                    modifier = Modifier.padding(insets),
                    onBack = {},
                    onRestore = {},
                )
            }
        }
    }
}

@Preview(name = "Restore confirm dialog light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun RestoreConfirmDialogPreviewLight() {
    val ledger = previewBackupLedger()
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(vertical = 24.dp)) {
            RestoreConfirmDialogContent(
                preview = PendingRestorePreview(
                    fileName = "spendsense-full-backup-2026-12-02.json",
                    result = RestoredBackupResult(ledger, "encrypted full backup", BackupAppPreferences()),
                ),
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}
