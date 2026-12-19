package com.buildsbyaman.spendsense.ui.wallets

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.Wallet
import com.buildsbyaman.spendsense.finance.WalletType
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.LedgerReportState
import com.buildsbyaman.spendsense.ui.components.LoadingLine
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.ordinalDay
import com.buildsbyaman.spendsense.ui.components.rememberLedgerReport
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.components.walletGlyph
import com.buildsbyaman.spendsense.ui.guide.GuideAnchor
import com.buildsbyaman.spendsense.ui.guide.guideAnchor
import com.buildsbyaman.spendsense.ui.home.AddTransactionButton
import com.buildsbyaman.spendsense.ui.home.EmptyDashboardCard
import com.buildsbyaman.spendsense.ui.home.FloatingNavOverlay
import com.buildsbyaman.spendsense.ui.home.HomeDestination
import com.buildsbyaman.spendsense.ui.home.LocalFloatingNavClearance
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import com.buildsbyaman.spendsense.ui.theme.negativeBalanceColor
import com.buildsbyaman.spendsense.ui.transactions.formatApproximateSpend
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

private val WalletTypeOrder = listOf(WalletType.Cash, WalletType.Bank, WalletType.Digital, WalletType.Card)

private val WalletCardShape = RoundedCornerShape(22.dp)
private val WalletCardBaseHeight = 164.dp
private val WalletCardStackedStep = 86.dp
private val WalletCardUnfoldedGap = 12.dp
private val WalletUnfoldScrollDistance = 210.dp
private val WalletFooterTopGap = 14.dp
private const val WalletBalanceCompactScale = 0.72f

@Composable
internal fun WalletsScreen(
    ledger: Ledger,
    modifier: Modifier = Modifier,
    saving: Boolean = false,
    error: String? = null,
    expandWalletsOnScroll: Boolean = false,
    onAddWallet: () -> Unit,
    onEditWallet: (Wallet) -> Unit,
    onDeleteWallet: (Wallet) -> Unit,
    onSaveOrder: (List<Long>) -> Unit = {},
    loadTransactionCount: (suspend (Long) -> Long)? = null,
    onMoveSubscriptionsAndDelete: ((Wallet, Long) -> Unit)? = null,
) {
    val wallets = ledger.wallets
    val walletsById = remember(wallets) { wallets.associateBy(Wallet::id) }
    val walletIds = remember(wallets) { wallets.map(Wallet::id) }
    val listState = rememberLazyListState()
    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current
    val walletCoordinates = remember(walletsById.keys) { mutableMapOf<Long, LayoutCoordinates>() }
    var reorderStartTops by remember { mutableStateOf<Map<Long, Float>>(emptyMap()) }
    var expandedWalletId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<Wallet?>(null) }
    var reordering by rememberSaveable { mutableStateOf(value = false) }
    var exitingWithDraftOrder by rememberSaveable { mutableStateOf(false) }
    var savedDraftOrder by rememberSaveable(walletIds) { mutableStateOf(walletIds) }
    val draftOrder = remember(savedDraftOrder, walletIds) {
        // The Wallets tab can restore a draft saved before the ledger was replaced.
        savedDraftOrder.takeIf { it.size == walletIds.size && it.toSet() == walletsById.keys } ?: walletIds
    }
    var draggingWalletId by remember { mutableStateOf<Long?>(null) }
    var draggingOffsetY by remember { mutableFloatStateOf(0f) }
    var savedScrollIndex by remember { mutableIntStateOf(0) }
    var savedScrollOffset by remember { mutableIntStateOf(0) }
    val coroutineScope = rememberCoroutineScope()
    var unfoldProgress by rememberSaveable { mutableFloatStateOf(0f) }
    var savedUnfoldProgress by rememberSaveable { mutableFloatStateOf(0f) }
    val unfoldDistancePx = with(density) { WalletUnfoldScrollDistance.toPx() }

    val walletCount = wallets.size
    val deckScrollConnection = remember(reordering, walletCount, unfoldDistancePx, expandWalletsOnScroll) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (reordering || !expandWalletsOnScroll || walletCount <= 1) return Offset.Zero
                val dy = available.y
                if (dy < 0f && unfoldProgress < 1f) {
                    val progressDelta = -dy / unfoldDistancePx
                    unfoldProgress = (unfoldProgress + progressDelta).coerceIn(0f, 1f)
                    return Offset(0f, dy)
                }
                if (dy > 0f && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                    if (unfoldProgress > 0f) {
                        val progressDelta = dy / unfoldDistancePx
                        unfoldProgress = (unfoldProgress - progressDelta).coerceIn(0f, 1f)
                        return Offset(0f, dy)
                    }
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(expandWalletsOnScroll) {
        if (!expandWalletsOnScroll) {
            unfoldProgress = 0f
            savedUnfoldProgress = 0f
        }
    }

    LaunchedEffect(wallets.size) {
        if (wallets.size < 2 && reordering) {
            exitingWithDraftOrder = false
            reordering = false
            draggingWalletId = null
            draggingOffsetY = 0f
        }
    }

    LaunchedEffect(walletIds) {
        exitingWithDraftOrder = false
    }

    fun enterReorderMode() {
        savedScrollIndex = listState.firstVisibleItemIndex
        savedScrollOffset = listState.firstVisibleItemScrollOffset
        savedUnfoldProgress = unfoldProgress
        reorderStartTops = if (reducedMotion) emptyMap() else walletCoordinates
            .filterValues { it.isAttached }
            .mapValues { (_, coordinates) -> coordinates.positionInRoot().y }
        expandedWalletId = null
        exitingWithDraftOrder = false
        savedDraftOrder = walletIds
        draggingWalletId = null
        draggingOffsetY = 0f
        reordering = true
    }

    fun exitReorder(keepDraftOrder: Boolean) {
        exitingWithDraftOrder = keepDraftOrder
        reordering = false
        draggingWalletId = null
        draggingOffsetY = 0f
        coroutineScope.launch {
            try {
                listState.scrollToItem(savedScrollIndex, savedScrollOffset)
                unfoldProgress = savedUnfoldProgress
            } catch (_: Exception) {}
        }
    }

    fun cancelReorder() = exitReorder(keepDraftOrder = false)

    fun moveDraftWallet(fromIndex: Int, toIndex: Int, order: List<Long> = draftOrder) {
        if (fromIndex == toIndex || fromIndex !in order.indices || toIndex !in order.indices) return
        val mutable = order.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        savedDraftOrder = mutable
    }

    BackHandler(enabled = reordering || (expandedWalletId != null && pendingDelete == null)) {
        if (reordering) {
            cancelReorder()
        } else {
            expandedWalletId = null
        }
    }

    val reorderProgress = animateFloatAsState(
        targetValue = if (reordering) 1f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.88f, stiffness = 280f)
        },
        label = "Wallet reorder placement",
    )
    val navClearance = LocalFloatingNavClearance.current
    val bottomPadding = 16.dp + navClearance

    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 840.dp
        val summary: @Composable () -> Unit = {
            WalletBalanceSummary(ledger, Modifier.padding(top = 4.dp, bottom = 8.dp))
        }
        Row(
            modifier = Modifier.widthIn(max = if (wide) 1120.dp else 560.dp).fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(if (wide) 24.dp else 0.dp),
        ) {
            if (wide) {
                Column(
                    modifier = Modifier.width(320.dp).fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 18.dp, top = 28.dp, bottom = LocalFloatingNavClearance.current),
                ) {
                    summary()
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Column(Modifier.padding(horizontal = 24.dp).padding(top = 12.dp)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .guideAnchor(GuideAnchor.WalletsHeaderActions, cornerRadiusDp = 20f, paddingDp = 6f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "Wallets.",
                            modifier = Modifier.weight(1f).semantics { heading() },
                            style = dashboardType(26, medium = true),
                        )
                        if (!reordering) {
                            IconButton(
                                onClick = onAddWallet,
                                enabled = !saving,
                                modifier = Modifier.size(48.dp).semantics { contentDescription = "Add wallet" },
                            ) {
                                Box(
                                    Modifier.size(40.dp).background(DashboardSurface, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    HomeIcon(HomeGlyph.Add, DashboardInk, Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                    if (!wide) {
                        val availableHeight = this@BoxWithConstraints.maxHeight
                        val constrained = availableHeight < 480.dp || LocalDensity.current.fontScale >= 1.5f
                        val summaryModifier = if (constrained) {
                            Modifier.heightIn(max = availableHeight * 0.45f).verticalScroll(rememberScrollState())
                        } else {
                            Modifier
                        }
                        Box(Modifier.padding(top = 12.dp).then(summaryModifier)) {
                            summary()
                        }
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth().nestedScroll(deckScrollConnection).matchAppRefreshRate(),
                    contentPadding = PaddingValues(
                        start = 24.dp,
                        end = 24.dp,
                        top = 12.dp,
                        bottom = bottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "wallets-section-header", contentType = "section-header") {
                        HorizontalDivider(color = DashboardBorder)
                        AnimatedContent(
                            targetState = reordering,
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                            transitionSpec = {
                                if (reducedMotion) {
                                    (fadeIn(snap()) togetherWith fadeOut(snap()))
                                        .using(SizeTransform { _, _ -> snap() })
                                } else {
                                    (fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(150, easing = FastOutSlowInEasing)))
                                        .using(SizeTransform { _, _ -> tween(420, easing = FastOutSlowInEasing) })
                                }
                            },
                            label = "Wallet reorder controls",
                        ) { showReorderControls ->
                            if (showReorderControls) {
                                WalletReorderModeBar(
                                    saving = saving || !reordering,
                                    onCancel = ::cancelReorder,
                                    onSave = {
                                        val orderToSave = draftOrder
                                        exitReorder(keepDraftOrder = true)
                                        onSaveOrder(orderToSave)
                                    },
                                )
                            } else {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            "Your wallets",
                                            modifier = Modifier.semantics { heading() },
                                            style = dashboardType(18, medium = true),
                                        )
                                        val quantity = if (wallets.size == 1) "1 wallet" else "${wallets.size} wallets"
                                        Text(quantity, style = dashboardType(12, color = DashboardMuted))
                                    }
                                    if (wallets.size > 1) {
                                        WalletReorderTriggerPill(
                                            enabled = !saving && !reordering,
                                            onClick = ::enterReorderMode,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (error != null) {
                        item(key = "wallets-error", contentType = "error") {
                            Text(
                                error,
                                modifier = Modifier.padding(vertical = 4.dp),
                                style = dashboardType(13, medium = true, color = DashboardDanger),
                            )
                        }
                    }
                    if (wallets.isEmpty()) {
                        item(key = "wallets-empty", contentType = "empty") {
                            EmptyDashboardCard("No wallets yet", "Add a wallet to track its balance.", HomeGlyph.Wallet)
                        }
                        item(key = "wallets-add-footer", contentType = "footer") {
                            WalletAddFooter(
                                empty = true,
                                enabled = !saving,
                                onAddWallet = onAddWallet,
                            )
                        }
                    } else {
                        item(key = "wallets-deck", contentType = "wallet-deck") {
                            val deckTargetOrder = if (reordering || exitingWithDraftOrder) draftOrder else walletIds
                            WalletDeckSection(
                                deckOrder = deckTargetOrder,
                                reorderOrder = draftOrder,
                                walletsById = walletsById,
                                ledger = ledger,
                                expandedWalletId = expandedWalletId,
                                saving = saving,
                                reordering = reordering,
                                reorderProgress = reorderProgress.value,
                                expandOnScroll = expandWalletsOnScroll,
                                unfoldProgress = unfoldProgress,
                                savedUnfoldProgress = savedUnfoldProgress,
                                draggingWalletId = draggingWalletId,
                                draggingOffsetY = draggingOffsetY,
                                onCardPositioned = { walletId, coordinates -> walletCoordinates[walletId] = coordinates },
                                onToggleExpand = { wallet ->
                                    expandedWalletId = if (expandedWalletId == wallet.id) null else wallet.id
                                },
                                onEditWallet = onEditWallet,
                                onDeleteWallet = { pendingDelete = it },
                                onMoveUp = { index -> moveDraftWallet(index, index - 1) },
                                onMoveDown = { index -> moveDraftWallet(index, index + 1) },
                                onDragStart = { walletId ->
                                    savedDraftOrder = draftOrder
                                    draggingWalletId = walletId
                                    draggingOffsetY = 0f
                                },
                                onDragDelta = { deltaY ->
                                    val activeId = draggingWalletId ?: return@WalletDeckSection
                                    val order = savedDraftOrder
                                    val currentIndex = order.indexOf(activeId)
                                    if (currentIndex == -1) return@WalletDeckSection
                                    val nextOffsetY = draggingOffsetY + deltaY
                                    val clampedOffsetY = when {
                                        currentIndex == 0 && nextOffsetY < 0f -> 0f
                                        currentIndex == order.lastIndex && nextOffsetY > 0f -> 0f
                                        else -> nextOffsetY
                                    }
                                    draggingOffsetY = clampedOffsetY
                                    if (clampedOffsetY == 0f) return@WalletDeckSection
                                    val direction = if (clampedOffsetY > 0f) 1 else -1
                                    val nextIndex = currentIndex + direction
                                    if (nextIndex !in order.indices) return@WalletDeckSection

                                    val upperCard = order[minOf(currentIndex, nextIndex)]
                                    val height = walletCoordinates[upperCard]?.takeIf { it.isAttached }?.size?.height
                                    val step = with(density) {
                                        (height?.toFloat() ?: WalletCardBaseHeight.toPx()) + WalletCardUnfoldedGap.toPx()
                                    }
                                    if (kotlin.math.abs(clampedOffsetY) > step / 2f) {
                                        moveDraftWallet(currentIndex, nextIndex, order)
                                        draggingOffsetY -= direction * step
                                    }
                                },
                                onDragEnd = { walletId ->
                                    if (draggingWalletId == walletId) {
                                        draggingWalletId = null
                                        draggingOffsetY = 0f
                                    }
                                },
                                onAddWallet = onAddWallet,
                            )
                        }
                    }
                }
            }
        }
    }

    SpendSenseDialogHost(
        targetState = pendingDelete,
        onDismissRequest = { pendingDelete = null },
    ) { target ->
        val count = rememberLedgerReport(true, target.id, ledger.transactions) {
            loadTransactionCount?.invoke(target.id) ?: ledger.transactions.count {
                it.walletId == target.id || it.destinationId == target.id
            }.toLong()
        }
        val linkedSubscriptions = ledger.subscriptions.count { it.walletId == target.id }
        var replacementId by remember(target.id) { mutableStateOf<Long?>(null) }
        val warning = when (count) {
            is LedgerReportState.Ready -> {
                val transactionCount = count.value
                if (transactionCount > 0) {
                    val plural = if (transactionCount == 1L) "transaction" else "transactions"
                    "This will permanently delete this wallet and $transactionCount $plural linked to it."
                } else "This will permanently delete this wallet."
            }
            is LedgerReportState.Failed -> "This will permanently delete this wallet and its linked transactions."
            LedgerReportState.Loading -> null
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
                            .size(44.dp)
                            .background(DashboardDanger.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Delete, DashboardDanger, Modifier.size(20.dp))
                    }
                    Text(
                        "Delete ${target.name}?",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                    )
                }
                if (warning == null) {
                    LoadingLine("Loading linked transaction count")
                } else {
                    Text(warning, style = dashboardType(14, color = DashboardMuted))
                }
                if (linkedSubscriptions > 0) {
                    Text(
                        "$linkedSubscriptions linked subscriptions will be paused unless you move them to another wallet.",
                        style = dashboardType(14, color = DashboardMuted),
                    )
                    if (onMoveSubscriptionsAndDelete != null) {
                        TextButton(onClick = { replacementId = null }) {
                            Text(if (replacementId == null) "✓ Pause subscriptions" else "Pause subscriptions")
                        }
                        wallets.filter { it.id != target.id }.forEach { wallet ->
                            TextButton(onClick = { replacementId = wallet.id }) {
                                Text(if (replacementId == wallet.id) "✓ Move to ${wallet.name}" else "Move to ${wallet.name}")
                            }
                        }
                    }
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
                            .clickable(role = Role.Button, onClick = { pendingDelete = null }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Cancel", style = dashboardType(14, medium = true))
                    }
                    Button(
                        enabled = count !is LedgerReportState.Loading,
                        onClick = {
                            expandedWalletId = null
                            pendingDelete = null
                            val replacement = replacementId
                            if (replacement == null) onDeleteWallet(target)
                            else onMoveSubscriptionsAndDelete?.invoke(target, replacement)
                        },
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
}

@Composable
private fun WalletAddFooter(
    empty: Boolean,
    enabled: Boolean,
    onAddWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().padding(top = 2.dp), contentAlignment = Alignment.Center) {
        TextButton(onClick = onAddWallet, enabled = enabled) {
            HomeIcon(HomeGlyph.Add, DashboardOrange, Modifier.size(16.dp))
            Text(
                if (empty) "Add a wallet" else "Add another wallet",
                modifier = Modifier.padding(start = 8.dp),
                style = dashboardType(13, medium = true),
            )
        }
    }
}

private class WalletReorderSlideState {
    var prevReorderIndex: Int? = null
    var prevReorderY: Float? = null
    var animOffset by mutableFloatStateOf(0f)
    var job: Job? = null
}

@Composable
private fun WalletDeckSection(
    deckOrder: List<Long>,
    reorderOrder: List<Long>,
    walletsById: Map<Long, Wallet>,
    ledger: Ledger,
    expandedWalletId: Long?,
    saving: Boolean,
    reordering: Boolean,
    reorderProgress: Float,
    expandOnScroll: Boolean,
    unfoldProgress: Float,
    savedUnfoldProgress: Float,
    draggingWalletId: Long?,
    draggingOffsetY: Float,
    onCardPositioned: (Long, LayoutCoordinates) -> Unit,
    onToggleExpand: (Wallet) -> Unit,
    onEditWallet: (Wallet) -> Unit,
    onDeleteWallet: (Wallet) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onDragStart: (Long) -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Long) -> Unit,
    onAddWallet: () -> Unit,
) {
    val density = LocalDensity.current
    val baseHeightPx = with(density) { WalletCardBaseHeight.toPx() }
    val stackedStepPx = with(density) { WalletCardStackedStep.toPx() }
    val gapPx = with(density) { WalletCardUnfoldedGap.toPx() }
    val footerTopGapPx = with(density) { WalletFooterTopGap.toPx() }

    val orderedWallets = remember(deckOrder, walletsById) {
        deckOrder.map { walletsById.getValue(it) }
    }
    val reorderIndexById = remember(reorderOrder) {
        reorderOrder.withIndex().associate { (index, id) -> id to index }
    }

    val reducedMotion = rememberReducedMotion()
    val reorderSlideStates = remember(walletsById.keys) { mutableMapOf<Long, WalletReorderSlideState>() }
    val reorderAnimScope = rememberCoroutineScope()
    val expandProgressById = buildMap(orderedWallets.size) {
        orderedWallets.forEach { wallet ->
            key(wallet.id) {
                val state = animateFloatAsState(
                    targetValue = if (expandedWalletId == wallet.id) 1f else 0f,
                    animationSpec = if (reducedMotion) {
                        snap()
                    } else {
                        spring(dampingRatio = 0.88f, stiffness = 360f)
                    },
                    label = "walletExpand-${wallet.id}",
                )
                put(wallet.id, state)
            }
        }
    }

    var latestUnfoldProgress by remember { mutableFloatStateOf(if (orderedWallets.size <= 1) 1f else 0f) }

    Layout(
        modifier = Modifier.fillMaxWidth().matchAppRefreshRate(),
        content = {
            orderedWallets.forEach { wallet ->
                key(wallet.id) {
                    val expanded = expandedWalletId == wallet.id
                    val expandState = expandProgressById.getValue(wallet.id)
                    val actionsEnabled = !reordering && (orderedWallets.size <= 1 || latestUnfoldProgress >= 0.99f || expanded)
                    val isDragging = draggingWalletId == wallet.id
                    val reorderIndex = reorderIndexById.getValue(wallet.id)
                    WalletCard(
                        wallet = wallet,
                        amount = ledger.formatAmount(wallet.balance),
                        expanded = expanded,
                        reordering = reordering,
                        reorderProgress = reorderProgress,
                        isDragging = isDragging,
                        dragTranslationY = if (isDragging) draggingOffsetY else 0f,
                        canMoveUp = reorderIndex > 0,
                        canMoveDown = reorderIndex < orderedWallets.lastIndex,
                        actionsEnabled = actionsEnabled,
                        balanceProgressProvider = {
                            if (orderedWallets.size <= 1) 1f else maxOf(latestUnfoldProgress, expandState.value)
                        },
                        onClick = { onToggleExpand(wallet) },
                        onEdit = { onEditWallet(wallet) },
                        onDelete = { onDeleteWallet(wallet) },
                        onMoveUp = { onMoveUp(reorderIndex) },
                        onMoveDown = { onMoveDown(reorderIndex) },
                        onDragStart = { onDragStart(wallet.id) },
                        onDragDelta = onDragDelta,
                        onDragEnd = { onDragEnd(wallet.id) },
                        modifier = Modifier.onGloballyPositioned { onCardPositioned(wallet.id, it) },
                    )
                }
            }
            WalletAddFooter(
                empty = false,
                enabled = !saving && reorderProgress == 0f,
                onAddWallet = onAddWallet,
            )
        },
    ) { measurables, constraints ->
        val cardCount = orderedWallets.size
        val childConstraints = constraints.copy(
            minWidth = constraints.maxWidth,
            maxWidth = constraints.maxWidth,
            minHeight = 0,
            maxHeight = Constraints.Infinity,
        )
        val placeables = measurables.map { it.measure(childConstraints) }
        val cardPlaceables = placeables.subList(0, cardCount)
        val footerPlaceable = placeables[cardCount]
        val placeableById = HashMap<Long, androidx.compose.ui.layout.Placeable>(cardCount)
        for (i in 0 until cardCount) {
            placeableById[orderedWallets[i].id] = cardPlaceables[i]
        }

        val unfoldProgressFinal = if (cardCount <= 1) {
            1f
        } else if (reordering || reorderProgress > 0f) {
            lerp(savedUnfoldProgress, 1f, reorderProgress)
        } else {
            unfoldProgress
        }
        latestUnfoldProgress = unfoldProgressFinal

        val deckYById = HashMap<Long, Float>(cardCount)
        var currentDeckY = 0f
        var extraHeightSum = 0f
        for (i in 0 until deckOrder.size) {
            val id = deckOrder[i]
            val cardPlaceable = placeableById.getValue(id)
            deckYById[id] = currentDeckY
            val cardHeight = cardPlaceable.height.toFloat()
            val extraH = (cardHeight - baseHeightPx).coerceAtLeast(0f)
            extraHeightSum += extraH
            if (i < deckOrder.lastIndex) {
                val nextId = deckOrder[i + 1]
                val clearance = maxOf(unfoldProgressFinal, expandProgressById.getValue(id).value)
                val nextHeight = placeableById.getValue(nextId).height.toFloat()
                val stackedOverflow = (cardHeight - nextHeight - stackedStepPx).coerceAtLeast(0f)
                val step = lerp(
                    stackedStepPx + stackedOverflow,
                    maxOf(cardHeight, baseHeightPx) + gapPx,
                    clearance,
                )
                currentDeckY += step
            }
        }

        val reorderYById = HashMap<Long, Float>(cardCount)
        var currentReorderY = 0f
        for (i in 0 until reorderOrder.size) {
            val id = reorderOrder[i]
            val cardPlaceable = placeableById.getValue(id)
            reorderYById[id] = currentReorderY
            currentReorderY += cardPlaceable.height.toFloat() + gapPx
        }

        val cardYs = IntArray(cardCount)
        var lastCardBottom = 0
        for (i in 0 until cardCount) {
            val id = orderedWallets[i].id
            val y = lerp(
                deckYById.getValue(id),
                reorderYById.getValue(id),
                reorderProgress,
            ).roundToInt()
            cardYs[i] = y
            lastCardBottom = maxOf(lastCardBottom, y + cardPlaceables[i].height)
        }

        val footerY = lastCardBottom + footerTopGapPx.roundToInt()
        val contentHeight = footerY + footerPlaceable.height

        val unfoldedTotalHeight = (
            cardCount * baseHeightPx +
                (cardCount - 1).coerceAtLeast(0) * gapPx +
                extraHeightSum +
                footerTopGapPx +
                footerPlaceable.height
            ).roundToInt()

        val clampedReorderProgress = reorderProgress.coerceIn(0f, 1f)
        for (i in 0 until cardCount) {
            val id = orderedWallets[i].id
            val newIndex = reorderIndexById.getValue(id)
            val newReorderY = reorderYById.getValue(id)
            val slideState = reorderSlideStates.getOrPut(id) { WalletReorderSlideState() }
            val prevIndex = slideState.prevReorderIndex
            val prevY = slideState.prevReorderY
            slideState.prevReorderIndex = newIndex
            slideState.prevReorderY = newReorderY
            if (!reordering || reducedMotion) {
                if (!reordering && clampedReorderProgress <= 0f) {
                    slideState.job?.cancel()
                    slideState.animOffset = 0f
                    slideState.prevReorderIndex = null
                    slideState.prevReorderY = null
                } else if (reducedMotion) {
                    slideState.job?.cancel()
                    slideState.animOffset = 0f
                }
            } else if (id == draggingWalletId) {
                slideState.job?.cancel()
                slideState.animOffset = 0f
            } else if (prevIndex != null && prevY != null && prevIndex != newIndex) {
                slideState.job?.cancel()
                val startOffset = slideState.animOffset + (prevY - newReorderY)
                slideState.animOffset = startOffset
                slideState.job = reorderAnimScope.launch {
                    Animatable(startOffset).animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                    ) {
                        slideState.animOffset = value
                    }
                }
            }
        }

        val layoutHeight = if (expandOnScroll) {
            val targetUnfoldedHeight = lerp(
                unfoldedTotalHeight.toFloat(),
                contentHeight.toFloat(),
                clampedReorderProgress,
            ).roundToInt()
            maxOf(contentHeight, targetUnfoldedHeight)
        } else {
            contentHeight
        }
        layout(constraints.maxWidth, layoutHeight) {
            for (i in 0 until cardCount) {
                val id = orderedWallets[i].id
                val slideState = reorderSlideStates[id]
                val z = when {
                    draggingWalletId == id -> 100f
                    reordering -> reorderIndexById.getValue(id).toFloat()
                    else -> i.toFloat()
                }
                cardPlaceables[i].placeRelativeWithLayer(0, cardYs[i], zIndex = z) {
                    translationY = (slideState?.animOffset ?: 0f) * clampedReorderProgress
                }
            }
            footerPlaceable.placeRelative(0, footerY, zIndex = cardCount.toFloat())
        }
    }
}

@Composable
private fun WalletBalanceSummary(ledger: Ledger, modifier: Modifier = Modifier) {
    val wallets = ledger.wallets
    val signedAmounts = remember(wallets) {
        wallets.groupBy { it.type }.mapValues { (_, group) ->
            group.sumOf { it.balance }
        }
    }
    val amounts = remember(wallets) {
        wallets.groupBy { it.type }.mapValues { (_, group) ->
            group.sumOf { it.balance.toDouble().absoluteValue }
        }
    }
    val orderedTypes = remember(amounts) {
        WalletTypeOrder
            .asSequence()
            .filter { it in amounts }
            .sortedByDescending { amounts.getValue(it) }
            .toList()
    }
    val nonZeroTypes = orderedTypes.filter { amounts.getValue(it) > 0 }
    val total = nonZeroTypes.sumOf { amounts.getValue(it) }
    val totalBalance = signedAmounts.values.sum()
    val isDark = LocalDashboardDark.current
    val typeStyles = remember(orderedTypes, isDark) {
        orderedTypes.associateWith { walletCardStyle(it, isDark) }
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Total across wallets", style = dashboardType(14, color = DashboardMuted))
            Text(
                text = ledger.formatAmount(totalBalance),
                style = dashboardType(
                    42,
                    medium = true,
                    color = walletBalanceColor(totalBalance, DashboardInk, darkSurface = isDark),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (nonZeroTypes.isEmpty()) {
            val singleStyle = orderedTypes.singleOrNull()?.let { typeStyles.getValue(it) }
            val barColor = singleStyle?.container ?: DashboardInk.copy(alpha = 0.12f)
            val barBorder = singleStyle?.rim ?: DashboardBorder
            Box(
                Modifier.fillMaxWidth().height(7.dp)
                    .background(barColor, CircleShape)
                    .border(0.75.dp, barBorder, CircleShape),
            )
        } else {
            val reducedMotion = rememberReducedMotion()
            Row(
                modifier = Modifier.fillMaxWidth().height(7.dp).semantics {
                    contentDescription = "Relative balance sizes by wallet type"
                },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                nonZeroTypes.forEach { type ->
                    val style = typeStyles.getValue(type)
                    val targetWeight = (amounts.getValue(type) / total).toFloat().coerceAtLeast(0.015f)
                    val animatedWeight by animateFloatAsState(
                        targetValue = targetWeight,
                        animationSpec = if (reducedMotion) {
                            snap()
                        } else {
                            spring(dampingRatio = 0.92f, stiffness = 360f)
                        },
                        label = "walletSummaryWeight-${type.name}",
                    )
                    Box(
                        Modifier.weight(animatedWeight.coerceAtLeast(0.015f))
                            .height(7.dp)
                            .background(style.container, CircleShape)
                            .border(0.75.dp, style.rim, CircleShape),
                    )
                }
            }
        }
        if (orderedTypes.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                orderedTypes.forEach { type ->
                    val style = typeStyles.getValue(type)
                    val signedAmount = signedAmounts.getValue(type)
                    val amountColor = walletBalanceColor(signedAmount, DashboardMuted, darkSurface = isDark)
                    val label = buildAnnotatedString {
                        append(type.name)
                        if (signedAmount != 0L) {
                            append(' ')
                            withStyle(SpanStyle(color = amountColor)) {
                                append(formatApproximateSpend(signedAmount, ledger))
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            Modifier.size(8.dp)
                                .background(style.container, CircleShape)
                                .border(0.75.dp, style.rim, CircleShape),
                        )
                        Text(label, style = dashboardType(12, color = DashboardMuted))
                    }
                }
            }
        }
    }
}

private val WalletDarkNegative = Color(0xFFFF7369)

private fun walletBalanceColor(
    balance: Long,
    defaultColor: Color,
    darkSurface: Boolean,
): Color = when {
    balance >= 0L -> defaultColor
    darkSurface -> WalletDarkNegative
    else -> negativeBalanceColor(balance, defaultColor)
}

private data class WalletCardStyle(
    val container: Color,
    val ink: Color,
    val darkSurface: Boolean,
    val muted: Color,
    val badgeBg: Color,
    val rim: Color,
    val arcRing: Color,
    val shadow: Color,
    val actionGrayInk: Color,
    val actionGrayBg: Color,
    val actionGrayBorder: Color,
)

@Composable
private fun rememberWalletCardStyle(type: WalletType): WalletCardStyle {
    val isDark = LocalDashboardDark.current
    return remember(type, isDark) { walletCardStyle(type, isDark) }
}

private fun walletCardStyle(type: WalletType, isDark: Boolean): WalletCardStyle {
    val (container, ink, darkSurface) = when (type) {
        WalletType.Bank -> Triple(
            if (isDark) Color(0xFF2B2C31) else Color(0xFF232428),
            Color(0xFFF6F5F3),
            true,
        )
        WalletType.Card -> if (isDark) {
            Triple(Color(0xFF24344B), Color(0xFFF3F6FA), true)
        } else {
            Triple(Color(0xFFDCE6F4), Color(0xFF141C28), false)
        }
        WalletType.Digital -> if (isDark) {
            Triple(Color(0xFF23392D), Color(0xFFF1F6F2), true)
        } else {
            Triple(Color(0xFFCFE0D5), Color(0xFF17221B), false)
        }
        WalletType.Cash -> if (isDark) {
            Triple(Color(0xFF382F24), Color(0xFFF7F4EE), true)
        } else {
            Triple(Color(0xFFE9DFCE), Color(0xFF221D15), false)
        }
    }
    return if (darkSurface) {
        WalletCardStyle(
            container = container,
            ink = ink,
            darkSurface = true,
            muted = ink.copy(alpha = 0.72f),
            badgeBg = Color.White.copy(alpha = 0.12f),
            rim = Color.White.copy(alpha = 0.14f),
            arcRing = Color.White.copy(alpha = 0.075f),
            shadow = Color.Black.copy(alpha = 0.36f),
            actionGrayInk = Color(0xFFA8A8B0),
            actionGrayBg = Color.White.copy(alpha = 0.08f),
            actionGrayBorder = Color.White.copy(alpha = 0.14f),
        )
    } else {
        WalletCardStyle(
            container = container,
            ink = ink,
            darkSurface = false,
            muted = ink.copy(alpha = 0.68f),
            badgeBg = ink.copy(alpha = 0.08f),
            rim = ink.copy(alpha = 0.11f),
            arcRing = ink.copy(alpha = 0.065f),
            shadow = ink.copy(alpha = 0.14f),
            actionGrayInk = Color(0xFF636368),
            actionGrayBg = Color(0xFF000000).copy(alpha = 0.055f),
            actionGrayBorder = Color(0xFF000000).copy(alpha = 0.09f),
        )
    }
}

private fun Modifier.matteWalletCardSurface(
    style: WalletCardStyle,
    elevation: androidx.compose.ui.unit.Dp,
): Modifier = this
    .graphicsLayer {
        shadowElevation = elevation.toPx()
        shape = WalletCardShape
        clip = true
        ambientShadowColor = style.shadow
        spotShadowColor = style.shadow
    }
    .background(style.container)
    .drawWithContent {
        val maxRingRadius = minOf(
            size.height * 0.74f,
            size.width * 0.36f,
            122.dp.toPx(),
        )
        val ringCenter = Offset(
            x = size.width * 0.89f,
            y = size.height + 6.dp.toPx(),
        )
        val ringStroke = Stroke(width = 1.dp.toPx())
        drawCircle(
            color = style.arcRing,
            radius = maxRingRadius * 0.37f,
            center = ringCenter,
            style = ringStroke,
        )
        drawCircle(
            color = style.arcRing,
            radius = maxRingRadius * 0.58f,
            center = ringCenter,
            style = ringStroke,
        )
        drawCircle(
            color = style.arcRing,
            radius = maxRingRadius * 0.79f,
            center = ringCenter,
            style = ringStroke,
        )
        drawCircle(
            color = style.arcRing,
            radius = maxRingRadius,
            center = ringCenter,
            style = ringStroke,
        )
        drawContent()
    }
    .border(1.dp, style.ink.copy(alpha = 0.32f), WalletCardShape)

@Composable
private fun WalletReorderTriggerPill(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(CircleShape)
            .background(DashboardInk.copy(alpha = 0.05f))
            .border(1.dp, DashboardBorder, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        HomeIcon(HomeGlyph.Reorder, DashboardInk, Modifier.size(13.dp))
        Text("Reorder", style = dashboardType(12, medium = true))
    }
}

@Composable
private fun WalletReorderModeBar(
    saving: Boolean,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                "Reorder wallets",
                modifier = Modifier.semantics { heading() },
                style = dashboardType(16, medium = true),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Drag or tap arrows",
                style = dashboardType(12, color = DashboardMuted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .clip(CircleShape)
                    .background(DashboardInk.copy(alpha = 0.06f))
                    .border(1.dp, DashboardBorder, CircleShape)
                    .clickable(enabled = !saving, role = Role.Button, onClick = onCancel)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Cancel",
                    style = dashboardType(12, medium = true),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .clip(CircleShape)
                    .background(DashboardInk)
                    .clickable(enabled = !saving, role = Role.Button, onClick = onSave)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .semantics { contentDescription = "Save wallet order" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Save",
                    style = dashboardType(12, medium = true, color = DashboardCanvas),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun WalletReorderStepButton(
    glyph: HomeGlyph,
    label: String,
    tint: Color,
    badgeBg: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (enabled) badgeBg else badgeBg.copy(alpha = 0.45f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        HomeIcon(
            glyph = glyph,
            color = if (enabled) tint else tint.copy(alpha = 0.28f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun WalletCard(
    wallet: Wallet,
    amount: String,
    expanded: Boolean,
    reordering: Boolean,
    reorderProgress: Float,
    isDragging: Boolean,
    dragTranslationY: Float,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    actionsEnabled: Boolean,
    balanceProgressProvider: () -> Float,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = rememberWalletCardStyle(wallet.type)
    val glyph = walletGlyph(wallet.type)
    val interactionSource = remember { MutableInteractionSource() }
    val reducedMotion = rememberReducedMotion()

    val latestDragStart by rememberUpdatedState(onDragStart)
    val latestDragDelta by rememberUpdatedState(onDragDelta)
    val latestDragEnd by rememberUpdatedState(onDragEnd)
    val dragEnabled = reordering && reorderProgress >= 0.99f

    val dragScaleState = animateFloatAsState(
        targetValue = if (isDragging) 1.018f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.88f, stiffness = 460f),
        label = "reorderWalletDragScale",
    )
    val dragReleaseTranslationY by animateFloatAsState(
        targetValue = if (isDragging) dragTranslationY else 0f,
        animationSpec = if (isDragging || reducedMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.88f, stiffness = 420f)
        },
        label = "reorderWalletDragSettle",
    )

    val cardModifier = if (reorderProgress > 0.01f) {
        modifier
            .fillMaxWidth()
            .matchAppRefreshRate()
            .graphicsLayer {
                translationY = if (isDragging) dragTranslationY else dragReleaseTranslationY
                val dragScale = dragScaleState.value
                scaleX = dragScale
                scaleY = dragScale
            }
            .semantics {
                contentDescription = "Wallet: ${wallet.name}"
            }
            .matteWalletCardSurface(
                style = style,
                elevation = if (isDragging) 12.dp else if (expanded) 10.dp else 5.dp,
            )
            .pointerInput(wallet.id, dragEnabled) {
                if (!dragEnabled) return@pointerInput
                try {
                    detectDragGestures(
                        onDragStart = { latestDragStart() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            latestDragDelta(dragAmount.y)
                        },
                        onDragEnd = { latestDragEnd() },
                        onDragCancel = { latestDragEnd() },
                    )
                } finally {
                    latestDragEnd()
                }
            }
    } else {
        modifier
            .fillMaxWidth()
            .matchAppRefreshRate()
            .semantics {
                contentDescription = "Wallet: ${wallet.name}"
            }
            .matteWalletCardSurface(
                style = style,
                elevation = if (expanded) 10.dp else 5.dp,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = style.ink.copy(alpha = 0.25f)),
                role = Role.Button,
                onClick = onClick,
            )
    }

    Box(modifier = cardModifier) {
        WalletCardFace(
            wallet = wallet,
            amount = amount,
            amountColor = walletBalanceColor(wallet.balance, style.ink, darkSurface = style.darkSurface),
            glyph = glyph,
            style = style,
            reordering = reordering,
            reorderProgress = reorderProgress,
            canMoveUp = canMoveUp,
            canMoveDown = canMoveDown,
            actionsEnabled = actionsEnabled,
            expanded = expanded,
            balanceProgressProvider = balanceProgressProvider,
            onEdit = onEdit,
            onDelete = onDelete,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown,
        )
    }
}

@Composable
private fun WalletCardFace(
    wallet: Wallet,
    amount: String,
    amountColor: Color,
    glyph: HomeGlyph,
    style: WalletCardStyle,
    reordering: Boolean,
    reorderProgress: Float,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    actionsEnabled: Boolean,
    expanded: Boolean,
    balanceProgressProvider: () -> Float,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val density = LocalDensity.current
    val baseFaceHeightPx = with(density) { (WalletCardBaseHeight - 28.dp).roundToPx() }
    val compactRowHeightPx = with(density) { 72.dp.roundToPx() }
    val balanceTopGapPx = with(density) { 14.dp.roundToPx() }
    val billingTopGapPx = with(density) { 14.dp.roundToPx() }

    val unfoldT = balanceProgressProvider().coerceIn(0f, 1f)
    val revealTarget = if (!reordering && (unfoldT >= 0.99f || expanded)) 1f else 0f
    val reducedMotion = rememberReducedMotion()
    val actionReveal = animateFloatAsState(
        targetValue = revealTarget,
        animationSpec = if (reducedMotion) snap() else tween(260, easing = FastOutSlowInEasing),
        label = "actionReveal",
    )

    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        content = {
            // 0: Header Top (Icon + Name)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(style.badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(glyph, style.ink, Modifier.size(18.dp))
                }
                Text(
                    text = wallet.name,
                    style = dashboardType(15, medium = true, color = style.ink),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // 1: Standalone Balance
            Text(
                text = amount,
                style = dashboardType(25, medium = true, color = amountColor),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            // 2: Actions (Edit/Delete)
            Row(verticalAlignment = Alignment.CenterVertically) {
                WalletCardIconAction(
                    glyph = HomeGlyph.Edit,
                    label = "Edit ${wallet.name}",
                    style = style,
                    enabled = actionsEnabled,
                    onClick = onEdit,
                )
                WalletCardIconAction(
                    glyph = HomeGlyph.Delete,
                    label = "Delete ${wallet.name}",
                    style = style,
                    enabled = actionsEnabled,
                    onClick = onDelete,
                )
            }
            // 3: Subtitle Row (Type + Fading Number Ending)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = wallet.type.name,
                    style = dashboardType(12, color = style.muted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (wallet.numberEnding != null) {
                    Text(
                        text = "· •••• ${wallet.numberEnding}",
                        style = dashboardType(12, color = style.muted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            alpha = (1f - (reorderProgress * 2f)).coerceIn(0f, 1f)
                        }
                    )
                }
            }
            // 4: Billing Schedule
            if (wallet.type == WalletType.Card) {
                CardBillingScheduleRow(
                    statementDay = wallet.statementDay,
                    paymentDueDay = wallet.paymentDueDay,
                    style = style,
                )
            }
            // 5: Reorder Controls (Up, Down, DragHandle)
            if (reordering) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WalletReorderStepButton(
                        glyph = HomeGlyph.ChevronUp,
                        label = "Move ${wallet.name} up",
                        tint = style.ink,
                        badgeBg = style.badgeBg,
                        enabled = canMoveUp,
                        onClick = onMoveUp,
                    )
                    WalletReorderStepButton(
                        glyph = HomeGlyph.ChevronDown,
                        label = "Move ${wallet.name} down",
                        tint = style.ink,
                        badgeBg = style.badgeBg,
                        enabled = canMoveDown,
                        onClick = onMoveDown,
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = "Drag to reorder ${wallet.name}" },
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.DragHandle, style.muted, Modifier.size(18.dp))
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val horizontalGapPx = with(density) { 12.dp.roundToPx() }
        val actionsPlaceable = measurables[2].measure(
            constraints.copy(
                minWidth = 0,
                maxWidth = constraints.maxWidth,
                minHeight = 0,
                maxHeight = Constraints.Infinity,
            ),
        )
        val subtitlePlaceable = measurables[3].measure(constraints)
        val balanceMaxWidth = (constraints.maxWidth - actionsPlaceable.width - horizontalGapPx).coerceAtLeast(0)
        val balancePlaceable = measurables[1].measure(
            constraints.copy(
                minWidth = 0,
                maxWidth = balanceMaxWidth,
                minHeight = 0,
                maxHeight = Constraints.Infinity,
            ),
        )
        val billingPlaceable = if (wallet.type == WalletType.Card) measurables.getOrNull(4)?.measure(constraints) else null
        val reorderControlsPlaceable = if (reordering) {
            val reorderIndex = if (wallet.type == WalletType.Card && billingPlaceable != null) 5 else 4
            measurables.getOrNull(reorderIndex)?.measure(
                Constraints(minWidth = 0, maxWidth = Constraints.Infinity, minHeight = 0, maxHeight = Constraints.Infinity)
            )
        } else {
            null
        }

        val innerWidth = constraints.maxWidth.toFloat()
        val actionsWidth = actionsPlaceable.width.toFloat()
        val actionsHeight = actionsPlaceable.height.toFloat()
        val balanceWidth = balancePlaceable.width.toFloat()
        val balanceHeight = balancePlaceable.height.toFloat()
        val subtitleWidth = subtitlePlaceable.width.toFloat()
        val subtitleHeight = subtitlePlaceable.height.toFloat()
        val reorderWidth = reorderControlsPlaceable?.width?.toFloat() ?: 0f
        val reorderHeight = reorderControlsPlaceable?.height?.toFloat() ?: 0f

        val compactBalanceWidth = (balanceWidth * WalletBalanceCompactScale).roundToInt()
        val rightReservedWidth = if (reordering) {
            reorderWidth.roundToInt() + horizontalGapPx
        } else {
            compactBalanceWidth
        }
        val headerMaxWidth = (constraints.maxWidth - rightReservedWidth - horizontalGapPx).coerceAtLeast(120)
        val headerPlaceable = measurables[0].measure(
            constraints.copy(
                minWidth = 0,
                maxWidth = headerMaxWidth,
                minHeight = 0,
                maxHeight = Constraints.Infinity,
            ),
        )
        val headerTopHeight = headerPlaceable.height.toFloat()
        val headerHeight = headerTopHeight + 2.dp.toPx() + subtitleHeight

        val rowHeight = maxOf(balanceHeight, actionsHeight)
        val stackedY = (headerHeight * 0.5f) - (balanceHeight * 0.5f)
        val isCard = wallet.type == WalletType.Card
        val unfoldedBalanceY: Float
        val actionsY: Float
        val billingY: Int
        val normalFaceHeightPx: Int
        if (isCard && billingPlaceable != null) {
            val rowTop = headerHeight + balanceTopGapPx
            unfoldedBalanceY = rowTop + (rowHeight - balanceHeight) * 0.5f
            actionsY = rowTop + (rowHeight - actionsHeight) * 0.5f
            billingY = (rowTop + rowHeight + billingTopGapPx).roundToInt()
            normalFaceHeightPx = maxOf(baseFaceHeightPx, billingY + billingPlaceable.height)
        } else {
            normalFaceHeightPx = maxOf(baseFaceHeightPx, (headerHeight + balanceTopGapPx + rowHeight).roundToInt())
            val innerHeight = normalFaceHeightPx.toFloat()
            unfoldedBalanceY = (innerHeight - balanceHeight).coerceAtLeast(stackedY)
            actionsY = (innerHeight - (balanceHeight * 0.5f) - (actionsHeight * 0.5f)).coerceAtLeast(0f)
            billingY = normalFaceHeightPx
        }
        val effectiveProgress = if (reorderProgress < 0.005f) 0f else reorderProgress
        val faceHeightPx = lerp(normalFaceHeightPx.toFloat(), compactRowHeightPx.toFloat(), effectiveProgress).roundToInt()
        val isRtl = layoutDirection == LayoutDirection.Rtl

        layout(constraints.maxWidth, faceHeightPx) {
            val iconWidth = 36.dp.toPx()
            val subtitleX = iconWidth + 12.dp.toPx()
            val subtitleY = headerTopHeight + 2.dp.toPx()
            subtitlePlaceable.placeRelative(subtitleX.roundToInt(), subtitleY.roundToInt())
            headerPlaceable.placeRelative(0, 0)

            // Fade out billing schedule when reordering
            billingPlaceable?.placeRelativeWithLayer(0, billingY) {
                alpha = (1f - (reorderProgress * 2f)).coerceIn(0f, 1f)
            }

            // Balance smoothly animates to reorder position with 100% opacity
            balancePlaceable.placeRelativeWithLayer(0, 0) {
                val t = balanceProgressProvider().coerceIn(0f, 1f)
                val normalScale = lerp(WalletBalanceCompactScale, 1f, t)
                val reorderScale = 0.52f
                val scale = lerp(normalScale, reorderScale, reorderProgress)

                val stackedX = (innerWidth - balanceWidth * WalletBalanceCompactScale).coerceAtLeast(0f)
                val normalX = lerp(stackedX, 0f, t)
                val normalY = lerp(stackedY, unfoldedBalanceY, t)

                val reorderX = subtitleX + subtitleWidth + 6.dp.toPx()
                val reorderY = subtitleY + (subtitleHeight * 0.5f) - (balanceHeight * reorderScale * 0.5f)

                val targetX = lerp(normalX, reorderX, reorderProgress)
                val targetY = lerp(normalY, reorderY, reorderProgress)

                transformOrigin = TransformOrigin(if (isRtl) 1f else 0f, 0.5f)
                scaleX = scale
                scaleY = scale
                translationX = if (isRtl) -targetX else targetX
                translationY = targetY
                alpha = 1f
            }

            // Actions fade in only when fully unfolded (t >= 0.99f) and not reordering
            val actionsX = (innerWidth - actionsWidth).coerceAtLeast(0f).roundToInt()
            actionsPlaceable.placeRelativeWithLayer(actionsX, actionsY.roundToInt()) {
                alpha = actionReveal.value
            }

            // Reorder controls fade and slide in on the right (280–480ms)
            if (reordering) {
                reorderControlsPlaceable?.placeRelativeWithLayer(0, 0) {
                    val controlProgress = ((reorderProgress - 0.54f) / 0.38f).coerceIn(0f, 1f)
                    val reorderX = (innerWidth - reorderWidth).coerceAtLeast(0f)
                    val slideOffset = lerp(12.dp.toPx(), 0f, controlProgress)
                    val centerY = (headerHeight * 0.5f) - (reorderHeight * 0.5f)

                    transformOrigin = TransformOrigin(1f, 0.5f)
                    alpha = controlProgress
                    scaleX = lerp(0.9f, 1f, controlProgress)
                    scaleY = lerp(0.9f, 1f, controlProgress)
                    translationX = if (isRtl) -reorderX - slideOffset else reorderX + slideOffset
                    translationY = centerY
                }
            }
        }
    }
}

@Composable
private fun WalletCardIconAction(
    glyph: HomeGlyph,
    label: String,
    style: WalletCardStyle,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(style.actionGrayBg, CircleShape)
                .border(1.dp, style.actionGrayBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            HomeIcon(glyph, style.actionGrayInk, Modifier.size(15.dp))
        }
    }
}

@Composable
private fun CardBillingScheduleRow(
    statementDay: Int?,
    paymentDueDay: Int?,
    style: WalletCardStyle,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardBillingDateItem(
            label = "Bill date",
            day = statementDay,
            style = style,
            modifier = Modifier.weight(1f).padding(end = 10.dp),
        )
        Box(
            Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(style.rim),
        )
        CardBillingDateItem(
            label = "Due date",
            day = paymentDueDay,
            style = style,
            modifier = Modifier.weight(1f).padding(start = 10.dp),
        )
    }
}

@Composable
private fun CardBillingDateItem(
    label: String,
    day: Int?,
    style: WalletCardStyle,
    modifier: Modifier = Modifier,
) {
    val valueText = if (day != null) "Every ${ordinalDay(day)}" else "Not set"
    val valueColor = if (day != null) style.ink else style.muted
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = dashboardType(11, color = style.muted),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = valueText,
            style = dashboardType(if (day == null) 11 else 13, medium = day != null, color = valueColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(name = "Compact wallets light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun WalletsPreview() {
    val wallets = listOf(
        Wallet(1, "Main Bank", WalletType.Bank, 1_260_000, numberEnding = "4821"),
        Wallet(2, "Everyday Card", WalletType.Card, -37_700, numberEnding = "9014"),
        Wallet(3, "UPI Wallet", WalletType.Digital, 52_850),
        Wallet(4, "Cash", WalletType.Cash, 13_700),
    )
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(
            containerColor = DashboardCanvas,
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                WalletsScreen(
                    Ledger("EUR", wallets, emptyList()),
                    onAddWallet = {},
                    onEditWallet = {},
                    onDeleteWallet = {},
                )
                FloatingNavOverlay(
                    visible = true,
                    active = HomeDestination.Wallets,
                    destinations = listOf(
                        HomeDestination.Home,
                        HomeDestination.History,
                        HomeDestination.Wallets,
                    ),
                    backdropLayer = null,
                    onSelect = {},
                    modifier = Modifier.align(Alignment.BottomCenter),
                    trailingButton = { AddTransactionButton(enabled = true, onClick = {}) },
                )
            }
        }
    }
}

@Preview(name = "Compact wallets dark", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun WalletsPreviewDark() {
    val wallets = listOf(
        Wallet(1, "Main Bank", WalletType.Bank, 1_260_000, numberEnding = "4821"),
        Wallet(2, "Everyday Card", WalletType.Card, -37_700, numberEnding = "9014"),
        Wallet(3, "UPI Wallet", WalletType.Digital, 52_850),
        Wallet(4, "Cash", WalletType.Cash, 13_700),
    )
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(
                containerColor = DashboardCanvas,
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    WalletsScreen(
                        Ledger("EUR", wallets, emptyList()),
                        onAddWallet = {},
                        onEditWallet = {},
                        onDeleteWallet = {},
                    )
                }
            }
        }
    }
}

@Preview(name = "Expanded wallet actions", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun ExpandedWalletCardPreview() {
    val wallet = Wallet(
        id = 1,
        name = "Everyday Card",
        type = WalletType.Card,
        openingBalance = -37_700,
        numberEnding = "9014",
        statementDay = 12,
        paymentDueDay = 28,
    )
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
            WalletCard(
                wallet = wallet,
                amount = "-€377.00",
                expanded = true,
                reordering = false,
                reorderProgress = 0f,
                isDragging = false,
                dragTranslationY = 0f,
                canMoveUp = false,
                canMoveDown = false,
                actionsEnabled = true,
                balanceProgressProvider = { 1f },
                onClick = {},
                onEdit = {},
                onDelete = {},
                onMoveUp = {},
                onMoveDown = {},
                onDragStart = {},
                onDragDelta = {},
                onDragEnd = {},
            )
        }
    }
}

@Preview(name = "Wallet reorder mode", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun WalletReorderPreview() {
    val wallets = listOf(
        Wallet(1, "Main Bank", WalletType.Bank, 1_260_000, numberEnding = "4821"),
        Wallet(2, "Everyday Card", WalletType.Card, -37_700, numberEnding = "9014"),
        Wallet(3, "UPI Wallet", WalletType.Digital, 52_850),
        Wallet(4, "Cash", WalletType.Cash, 13_700),
    )
    val ledger = Ledger("EUR", wallets, emptyList())
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WalletReorderModeBar(
                saving = false,
                onCancel = {},
                onSave = {},
            )
            wallets.forEachIndexed { index, wallet ->
                WalletCard(
                    wallet = wallet,
                    amount = ledger.formatAmount(wallet.openingBalance),
                    expanded = false,
                    reordering = true,
                    reorderProgress = 1f,
                    isDragging = false,
                    dragTranslationY = 0f,
                    canMoveUp = index > 0,
                    canMoveDown = index < wallets.lastIndex,
                    actionsEnabled = false,
                    balanceProgressProvider = { 1f },
                    onClick = {},
                    onEdit = {},
                    onDelete = {},
                    onMoveUp = {},
                    onMoveDown = {},
                    onDragStart = {},
                    onDragDelta = {},
                    onDragEnd = {},
                )
            }
        }
    }
}
