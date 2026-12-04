package com.buildsbyaman.spendsense.ui.backup

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.finance.calculateBalances
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import java.time.Instant

private fun previewLedgerForExport(): Ledger {
    val wallets = listOf(
        Wallet(1, "Everyday Bank", WalletType.Bank, 50_000_00),
        Wallet(2, "Cash", WalletType.Cash, 4_500_00),
        Wallet(3, "Travel Card", WalletType.Card, 0),
    )
    val transactions = listOf(
        Transaction(1, "Monthly Salary", 85_000_00, TransactionType.Income, "Salary", Instant.parse("2026-12-01T09:00:00Z"), 1),
        Transaction(2, "Groceries", 2_450_00, TransactionType.Expense, "Food & drink", Instant.parse("2026-12-01T14:30:00Z"), 1),
        Transaction(3, "Coffee", 320_00, TransactionType.Expense, "Food & drink", Instant.parse("2026-11-28T10:15:00Z"), 2),
        Transaction(4, "Card top-up", 5_000_00, TransactionType.Transfer, "Transfer", Instant.parse("2026-11-25T16:00:00Z"), 1, 3),
    )
    return Ledger("INR", calculateBalances(wallets, transactions), transactions)
}

@Preview(name = "Export screen light", showBackground = true, widthDp = 393, heightDp = 820)
@Composable
private fun ExportScreenPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas, contentColor = DashboardInk) { insets ->
            ExportScreen(
                ledger = previewLedgerForExport(),
                modifier = Modifier.padding(insets),
                onBack = {},
            )
        }
    }
}

@Preview(name = "Export screen dark", showBackground = true, widthDp = 393, heightDp = 820)
@Composable
private fun ExportScreenPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(containerColor = DashboardCanvas, contentColor = DashboardInk) { insets ->
                ExportScreen(
                    ledger = previewLedgerForExport(),
                    modifier = Modifier.padding(insets),
                    onBack = {},
                )
            }
        }
    }
}
