package com.buildsbyaman.spendsense.ui.transactions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme

@Preview(showBackground = true, backgroundColor = 0xFFF8F7F5, widthDp = 393, heightDp = 820)
@Composable
private fun AddTransactionPreview() {
    SpendsenseTheme {
        TransactionEditorScreen(
            ledger = Ledger(
                "INR",
                listOf(
                    Wallet(1, "Everyday", WalletType.Bank, 0),
                    Wallet(2, "Cash", WalletType.Cash, 0),
                    Wallet(3, "Credit card", WalletType.Card, 0)
                ),
                emptyList()
            ),
            existing = null,
            saving = false,
            error = null,
            onBack = {},
            onSave = {},
            onDelete = {}
        )
    }
}
