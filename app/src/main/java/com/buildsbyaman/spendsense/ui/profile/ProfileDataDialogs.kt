package com.buildsbyaman.spendsense.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.time.Instant

@Composable
internal fun DeleteAllDataDialog(
    ledger: Ledger,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        DeleteAllDataDialogContent(
            ledger = ledger,
            busy = busy,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
    }
}

@Composable
private fun DeleteAllDataDialogContent(
    ledger: Ledger,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val summaryItems = buildList {
        if (ledger.wallets.isNotEmpty()) {
            add("${ledger.wallets.size} ${if (ledger.wallets.size == 1) "wallet" else "wallets"}")
        }
        if (ledger.transactions.isNotEmpty()) {
            add("${ledger.transactions.size} ${if (ledger.transactions.size == 1) "transaction" else "transactions"}")
        }
        if (ledger.budgets.isNotEmpty()) {
            add("${ledger.budgets.size} ${if (ledger.budgets.size == 1) "budget" else "budgets"}")
        }
        if (ledger.subscriptions.isNotEmpty()) {
            add("${ledger.subscriptions.size} ${if (ledger.subscriptions.size == 1) "subscription" else "subscriptions"}")
        }
        if (ledger.customCategories.isNotEmpty()) {
            add("${ledger.customCategories.size} custom ${if (ledger.customCategories.size == 1) "category" else "categories"}")
        }
    }
    val dataSummaryLine = if (summaryItems.isNotEmpty()) {
        summaryItems.joinToString(" · ")
    } else {
        "Wallets, transactions, budgets, subscriptions, categories, and settings"
    }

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
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .background(DashboardOrange.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(HomeGlyph.Delete, DashboardOrange, Modifier.size(21.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "Delete all data?",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                    )
                    Text(
                        "This is an irreversible action.",
                        style = dashboardType(13, color = DashboardMuted),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    "All of your data will be permanently deleted",
                    style = dashboardType(15, medium = true),
                )
                Text(
                    dataSummaryLine,
                    style = dashboardType(12, medium = true, color = DashboardInk.copy(alpha = 0.88f)),
                )
                Text(
                    "Your profile, preferences, reminders, and app lock will also be reset. This cannot be undone.",
                    style = dashboardType(12, color = DashboardMuted),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(DashboardInk.copy(alpha = 0.06f))
                        .clickable(enabled = !busy, role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = onConfirm,
                    enabled = !busy,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardOrange,
                        contentColor = Color.White,
                        disabledContainerColor = DashboardOrange.copy(alpha = 0.5f),
                        disabledContentColor = Color.White,
                    ),
                ) {
                    Text(
                        if (busy) "Deleting…" else "Delete all",
                        style = dashboardType(14, medium = true, color = Color.Unspecified),
                    )
                }
            }
        }
    }
}

@Preview(name = "Delete all data dialog light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun DeleteAllDataDialogPreviewLight() {
    val tx = Transaction(1L, "Groceries", 38_460L, TransactionType.Expense, "Food & drink", Instant.now(), 1L)
    val ledger = Ledger(
        currencyCode = "INR",
        wallets = listOf(Wallet(1L, "Main Bank", WalletType.Bank, 100_000L)),
        transactions = listOf(tx),
        currencySymbol = "₹",
    )
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(vertical = 24.dp)) {
            DeleteAllDataDialogContent(
                ledger = ledger,
                busy = false,
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}

@Preview(name = "Delete all data dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun DeleteAllDataDialogPreviewDark() {
    val tx = Transaction(1L, "Groceries", 38_460L, TransactionType.Expense, "Food & drink", Instant.now(), 1L)
    val ledger = Ledger(
        currencyCode = "INR",
        wallets = listOf(Wallet(1L, "Main Bank", WalletType.Bank, 100_000L)),
        transactions = listOf(tx),
        currencySymbol = "₹",
    )
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Box(Modifier.padding(vertical = 24.dp)) {
                DeleteAllDataDialogContent(
                    ledger = ledger,
                    busy = false,
                    onDismiss = {},
                    onConfirm = {},
                )
            }
        }
    }
}
