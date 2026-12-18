package com.buildsbyaman.spendsense.ui.home

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.rememberPressScale
import com.buildsbyaman.spendsense.ui.guide.GuideAnchor
import com.buildsbyaman.spendsense.ui.guide.guideAnchor
import com.buildsbyaman.spendsense.ui.theme.DashboardOnAccent
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange

internal val LocalFloatingNavClearance = compositionLocalOf { 0.dp }

internal enum class HomeDestination(
    val label: String,
    val glyph: HomeGlyph,
    val guideAnchor: GuideAnchor? = null,
) {
    Home("Home", HomeGlyph.Home),
    History("History", HomeGlyph.History, GuideAnchor.NavHistory),
    Wallets("Wallets", HomeGlyph.Wallet, GuideAnchor.NavWallets),
    Profile("Profile", HomeGlyph.Profile),
}

internal val PrimaryDestinations = listOf(
    HomeDestination.Home,
    HomeDestination.History,
    HomeDestination.Wallets,
)

internal enum class Editor { Wallet, Transaction }

@Immutable
internal data class ScreenNavKey(
    val destination: HomeDestination,
    val filteredHistory: Boolean = false,
)

@Immutable
internal sealed interface HomeRootStage {
    data class Destination(val key: ScreenNavKey) : HomeRootStage
    data class TransactionEditor(
        val editId: Long?,
        val prefillType: TransactionType?,
        val prefillCategory: String?,
    ) : HomeRootStage
    data class WalletEditor(val editId: Long?) : HomeRootStage
    data object Currency : HomeRootStage
    data object ThemeColors : HomeRootStage
    data object Notifications : HomeRootStage
    data object Backup : HomeRootStage
    data object Restore : HomeRootStage
}

private val TransactionFabSize = 56.dp

@Composable
internal fun AddTransactionButton(enabled: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = Modifier
            .size(TransactionFabSize)
            .guideAnchor(GuideAnchor.AddTransactionButton, isCircle = true, paddingDp = 6f)
            .matchAppRefreshRate()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = "Add transaction"
                role = Role.Button
            },
        shape = CircleShape,
        color = DashboardOrange,
        contentColor = DashboardOnAccent,
        shadowElevation = 6.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            HomeIcon(HomeGlyph.Add, LocalContentColor.current, Modifier.size(24.dp))
        }
    }
}
