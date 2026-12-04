package com.buildsbyaman.spendsense.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.preferences.ProfileAppearance
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme

@Preview(name = "Profile screen light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun ProfileScreenPreviewLight() {
    val ledger = Ledger(
        currencyCode = "INR",
        wallets = listOf(Wallet(1L, "Main Bank", WalletType.Bank, 100_000L)),
        transactions = emptyList(),
        currencySymbol = "₹",
    )
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        ProfileScreen(
            name = "Aman",
            ledger = ledger,
            settings = ProfileSettings(),
            onRename = {},
            onSettingsChange = { true },
            onOpenCurrency = {},
            onOpenBackup = {},
            onOpenRestore = {},
            onBack = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview(name = "Profile screen dark", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun ProfileScreenPreviewDark() {
    val ledger = Ledger(
        currencyCode = "INR",
        wallets = listOf(Wallet(1L, "Main Bank", WalletType.Bank, 100_000L)),
        transactions = emptyList(),
        currencySymbol = "₹",
    )
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            ProfileScreen(
                name = "Aman",
                ledger = ledger,
                settings = ProfileSettings(appearance = ProfileAppearance.Dark),
                onRename = {},
                onSettingsChange = { true },
                onOpenCurrency = {},
                onOpenBackup = {},
                onOpenRestore = {},
                onBack = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
