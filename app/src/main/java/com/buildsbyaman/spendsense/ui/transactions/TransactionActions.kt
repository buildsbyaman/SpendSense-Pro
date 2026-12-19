package com.buildsbyaman.spendsense.ui.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.ui.components.ExpandableInlineActions
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.home.TransactionRow
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.platform.LocalConfiguration

@Composable
internal fun TransactionInlineActions(
    visible: Boolean,
    startIndent: Dp,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    endIndent: Dp = 0.dp,
) {
    ExpandableInlineActions(
        visible = visible,
        startIndent = startIndent,
        onEdit = onEdit,
        onDelete = onDelete,
        modifier = modifier,
        endIndent = endIndent,
    )
}

@Composable
internal fun DeleteTransactionDialog(
    transaction: Transaction,
    ledger: Ledger,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        DeleteTransactionDialogContent(
            transaction = transaction,
            ledger = ledger,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
    }
}

@Composable
private fun DeleteTransactionDialogContent(
    transaction: Transaction,
    ledger: Ledger,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val sign = when (transaction.type) {
        TransactionType.Income -> "+"
        TransactionType.Expense -> "−"
        TransactionType.Transfer -> ""
    }
    val walletNames = ledger.wallets.associateBy({ it.id }) { it.name }
    val walletLabel = walletNames[transaction.walletId] ?: "Wallet"
    val dateText = transaction.date
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("d MMM yyyy", LocalConfiguration.current.locales[0]))
    val detailLine = if (transaction.type == TransactionType.Transfer) {
        val destination = transaction.destinationId?.let { walletNames[it] } ?: "Wallet"
        "$walletLabel → $destination · $dateText"
    } else {
        "${transaction.category} · $walletLabel · $dateText"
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
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .background(DashboardDanger.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(HomeGlyph.Delete, DashboardDanger, Modifier.size(21.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "Delete transaction?",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                    )
                    Text(
                        "This updates your wallet balance.",
                        style = dashboardType(13, color = DashboardMuted),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        transaction.title,
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        style = dashboardType(15, medium = true),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        sign + ledger.formatAmount(transaction.amount),
                        style = dashboardType(15, medium = true),
                    )
                }
                Text(
                    detailLine,
                    style = dashboardType(12, color = DashboardMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardDanger,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Delete", style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }
}

@Preview(name = "Expanded transaction actions light", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun TransactionInlineActionsPreviewLight() {
    val tx = Transaction(1, "Groceries", 38_460, TransactionType.Expense, "Food & drink", Instant.now(), 1)
    val ledger = Ledger("USD", listOf(Wallet(1, "Cash", WalletType.Cash, 100_000)), listOf(tx))
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
            TransactionRow(
                transaction = tx,
                ledger = ledger,
                expanded = true,
                onClick = {},
                onEdit = {},
                onDelete = {},
            )
        }
    }
}

@Preview(name = "Delete transaction dialog dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun DeleteTransactionDialogPreviewDark() {
    val tx = Transaction(1, "Groceries", 38_460, TransactionType.Expense, "Food & drink", Instant.now(), 1)
    val ledger = Ledger("USD", listOf(Wallet(1, "Cash", WalletType.Cash, 100_000)), listOf(tx))
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            DeleteTransactionDialogContent(
                transaction = tx,
                ledger = ledger,
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}
