package com.buildsbyaman.spendsense.ui.categories

import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import com.buildsbyaman.spendsense.ui.components.rememberDraftDismiss
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.buildsbyaman.spendsense.finance.CustomCategory
import com.buildsbyaman.spendsense.finance.EntryGroup
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.PillSelector
import com.buildsbyaman.spendsense.ui.components.CategoryColorChoices
import com.buildsbyaman.spendsense.ui.components.CategoryIconChoices
import com.buildsbyaman.spendsense.ui.components.ExpandableActionPill
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.InlineAddPill
import com.buildsbyaman.spendsense.ui.components.LedgerEditorHeader
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.TransactionIconButton
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.components.resolveCategoryColorArgb
import com.buildsbyaman.spendsense.ui.components.transactionCategoryGlyph
import com.buildsbyaman.spendsense.ui.home.LocalFloatingNavClearance
import com.buildsbyaman.spendsense.ui.home.tabParallax
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardLavender
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.util.Locale


@Composable
internal fun CategoriesScreen(
    ledger: Ledger,
    saving: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSaveCategory: (existingName: String?, type: TransactionType, name: String, iconKey: String, colorArgb: Long?) -> Unit,
    onDeleteCategory: (type: TransactionType, name: String) -> Unit,
    onRestoreDefaults: (type: TransactionType) -> Unit,
    modifier: Modifier = Modifier,
    onSaveOrder: (type: TransactionType, orderedNames: List<String>) -> Unit = { _, _ -> },
    onClearOrder: (type: TransactionType) -> Unit = {},
) {
    val state = rememberCategoriesSectionState()
    val listState = rememberLazyListState()

    BackHandler(enabled = state.hasBackAction) {
        state.handleBack(saving)
    }

    Box(
        modifier = modifier.fillMaxSize().background(DashboardCanvas),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            LedgerEditorHeader(
                title = "Categories",
                onBack = {
                    if (state.reordering) {
                        state.cancelReorder()
                    } else {
                        onBack()
                    }
                },
                enabled = !saving,
                trailing = {
                    if (!state.reordering) {
                        TransactionIconButton(
                            glyph = HomeGlyph.Add,
                            label = "Add category",
                            onClick = state::openAddEditor,
                            enabled = !saving,
                        )
                    }
                },
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().matchAppRefreshRate(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 8.dp,
                    bottom = 24.dp + LocalFloatingNavClearance.current,
                ),
            ) {
                categoriesSectionItems(
                    state = state,
                    ledger = ledger,
                    listState = listState,
                    baseItemIndex = 0,
                    saving = saving,
                    error = error,
                    showInlineAdd = false,
                    onRestoreDefaults = onRestoreDefaults,
                    onSaveOrder = onSaveOrder,
                    onClearOrder = onClearOrder,
                )
            }
        }
    }

    CategoriesSectionOverlays(
        state = state,
        ledger = ledger,
        saving = saving,
        onSaveCategory = onSaveCategory,
        onDeleteCategory = onDeleteCategory,
    )
}

internal fun LazyListScope.categoriesSectionItems(
    state: CategoriesSectionState,
    ledger: Ledger,
    listState: LazyListState,
    baseItemIndex: Int,
    saving: Boolean,
    error: String?,
    showInlineAdd: Boolean,
    onRestoreDefaults: (type: TransactionType) -> Unit,
    onSaveOrder: (type: TransactionType, orderedNames: List<String>) -> Unit,
    onClearOrder: (type: TransactionType) -> Unit,
    groups: List<EntryGroup>? = null,
) {
    val selectedType = state.selectedType
    val categoryItems = buildCategoryItems(ledger = ledger, type = selectedType, groups = groups)
    val itemsByName = categoryItems.associateBy { it.name }
    val hasCustomOrder = ledger.categoryOrders[selectedType].orEmpty().isNotEmpty()
    val hiddenBuiltIns = ledger.hiddenBuiltInCategories(selectedType).filterNot { hiddenName ->
        ledger.customCategories.any {
            it.type == selectedType && it.name.equals(hiddenName, ignoreCase = true)
        }
    }

    if (error != null) {
        item(key = "categories-error-banner", contentType = "error") {
            Text(
                error,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                style = dashboardType(13, medium = true, color = DashboardDanger),
            )
        }
    }

    item(key = "categories-period-summary", contentType = "period-summary") {
        if (state.reordering) {
            ReorderModeBar(
                hasSavedOrder = hasCustomOrder,
                saving = saving,
                onCancel = state::cancelReorder,
                onReset = {
                    state.cancelReorder()
                    onClearOrder(selectedType)
                },
                onSave = {
                    val ordered = state.draftOrder
                    state.cancelReorder()
                    onSaveOrder(selectedType, ordered)
                },
                modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 14.dp),
            )
        } else {
            val typeOptions = listOf(TransactionType.Expense, TransactionType.Income)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 34.dp)
                        .tabParallax(order = 0, distance = 24.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        if (selectedType == TransactionType.Expense) "Expense categories" else "Income categories",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(18, medium = true),
                    )
                }

                BoxWithConstraints(Modifier.fillMaxWidth().tabParallax(order = 1, distance = 16.dp)) {
                    val compact = maxWidth < 344.dp
                    val gap = if (compact) 5.dp else 8.dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PillSelector(
                                label = if (selectedType == TransactionType.Expense) "Expenses" else "Income",
                                glyph = if (selectedType == TransactionType.Expense) HomeGlyph.Expense else HomeGlyph.Income,
                                options = typeOptions,
                                selected = selectedType,
                                optionLabel = { if (it == TransactionType.Expense) "Expenses" else "Income" },
                                optionGlyph = { if (it == TransactionType.Expense) HomeGlyph.Expense else HomeGlyph.Income },
                                onSelect = { next ->
                                    if (state.selectedType != next) {
                                        state.selectedType = next
                                        state.expandedCategory = null
                                    }
                                },
                                modifier = Modifier.weight(1f, fill = false),
                                compact = compact,
                                enabled = !saving,
                            )
                        }
                        if (categoryItems.size > 1) {
                            ReorderTriggerPill(
                                compact = compact,
                                onClick = { state.enterReorderMode(categoryItems) },
                            )
                        }
                        if (showInlineAdd) {
                            InlineAddPill(
                                contentDescription = "Add category",
                                enabled = !saving,
                                compact = compact,
                                onClick = state::openAddEditor,
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 10.dp),
            color = DashboardBorder,
        )
    }

    if (state.reordering) {
        val headerOffset = baseItemIndex + if (error != null) 2 else 1
        itemsIndexed(
            items = state.draftOrder,
            key = { _, name -> "reorder-${selectedType.name}-$name" },
            contentType = { _, _ -> "reorder-row" },
        ) { index, name ->
            val item = itemsByName[name]
            val colorArgb = item?.colorArgb ?: resolveCategoryColorArgb(
                name = name,
                customColorArgb = ledger.categoryColorArgb(name, selectedType),
            )
            val glyph = transactionCategoryGlyph(name, item?.iconKey ?: ledger.categoryIconKey(name, selectedType))
            val isDragging = state.draggingName == name
            ReorderCategoryRow(
                name = name,
                glyph = glyph,
                iconColor = Color(colorArgb),
                isCustom = item?.isCustom == true && !item.isBuiltIn,
                canMoveUp = index > 0,
                canMoveDown = index < state.draftOrder.lastIndex,
                isDragging = isDragging,
                dragTranslationYProvider = { if (isDragging) state.draggingOffsetY else 0f },
                showDivider = index < state.draftOrder.lastIndex,
                onMoveUp = { state.moveDraftItem(index, index - 1) },
                onMoveDown = { state.moveDraftItem(index, index + 1) },
                onDragStart = {
                    state.draggingName = name
                    state.draggingOffsetY = 0f
                },
                onDragDelta = { deltaY ->
                    val currentIndex = state.draftOrder.indexOf(name)
                    if (currentIndex == -1) return@ReorderCategoryRow
                    state.draggingOffsetY += deltaY
                    val visibleItems = listState.layoutInfo.visibleItemsInfo
                    val currentInfo = visibleItems.firstOrNull { it.index == currentIndex + headerOffset }
                    if (currentInfo != null) {
                        val nextInfo = visibleItems.firstOrNull { it.index == currentIndex + headerOffset + 1 }
                        val prevInfo = visibleItems.firstOrNull { it.index == currentIndex + headerOffset - 1 }
                        if (state.draggingOffsetY > 0f && nextInfo != null && state.draggingOffsetY > nextInfo.size * 0.55f) {
                            state.moveDraftItem(currentIndex, currentIndex + 1)
                            state.draggingOffsetY -= nextInfo.size
                        } else if (state.draggingOffsetY < 0f && prevInfo != null && -state.draggingOffsetY > prevInfo.size * 0.55f) {
                            state.moveDraftItem(currentIndex, currentIndex - 1)
                            state.draggingOffsetY += prevInfo.size
                        }
                    }
                },
                onDragEnd = {
                    state.draggingName = null
                    state.draggingOffsetY = 0f
                },
                modifier = if (isDragging) Modifier.zIndex(1f) else Modifier.animateItem(),
            )
        }
    } else {
        itemsIndexed(
            items = categoryItems,
            key = { _, item -> "cat-${item.type.name}-${item.name}" },
            contentType = { _, _ -> "category-row" },
        ) { index, item ->
            val expanded = state.expandedCategory == item.name
            CategoryItemRow(
                item = item,
                expanded = expanded,
                showDivider = index < categoryItems.lastIndex,
                modifier = Modifier.animateItem(placementSpec = null)
                    .tabParallax(order = 2 + index.coerceAtMost(2), distance = 16.dp),
                onClick = {
                    state.expandedCategory = if (expanded) null else item.name
                },
                onEdit = {
                    state.expandedCategory = null
                    state.editorTarget = CategoryEditorTarget(
                        existingName = item.name,
                        initialType = item.type,
                        initialIconKey = transactionCategoryGlyph(item.name, item.iconKey).name,
                        initialColorArgb = item.colorArgb,
                    )
                },
                onDelete = {
                    state.expandedCategory = null
                    state.pendingDelete = item
                },
            )
        }

        item(key = "categories-footer-actions", contentType = "footer") {
            Column(
                Modifier
                    .fillMaxWidth()
                    .tabParallax(order = 4, distance = 12.dp)
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(
                    enabled = !saving,
                    onClick = state::openAddEditor,
                ) {
                    Box(
                        Modifier.size(22.dp).background(DashboardSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Add, DashboardInk, Modifier.size(13.dp))
                    }
                    Text(
                        "Add custom category",
                        modifier = Modifier.padding(start = 8.dp),
                        style = dashboardType(13, medium = true),
                    )
                }
                if (hiddenBuiltIns.isNotEmpty()) {
                    TextButton(
                        enabled = !saving,
                        onClick = {
                            state.expandedCategory = null
                            onRestoreDefaults(selectedType)
                        },
                    ) {
                        Text(
                            "Restore ${hiddenBuiltIns.size} hidden default ${if (hiddenBuiltIns.size == 1) "category" else "categories"}",
                            style = dashboardType(12, medium = true, color = DashboardMuted),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CategoriesSectionOverlays(
    state: CategoriesSectionState,
    ledger: Ledger,
    saving: Boolean,
    onSaveCategory: (existingName: String?, type: TransactionType, name: String, iconKey: String, colorArgb: Long?) -> Unit,
    onDeleteCategory: (type: TransactionType, name: String) -> Unit,
) {
    SpendSenseDialogHost(
        targetState = state.editorTarget,
        onDismissRequest = { if (!saving) state.editorTarget = null },
    ) { target ->
        CategoryEditorDialog(
            ledger = ledger,
            existingName = target.existingName,
            initialType = target.initialType,
            initialIconKey = target.initialIconKey,
            initialColorArgb = target.initialColorArgb,
            saving = saving,
            onDismiss = { if (!saving) state.editorTarget = null },
            onSave = { type, name, iconKey, colorArgb ->
                state.selectedType = type
                onSaveCategory(target.existingName, type, name, iconKey, colorArgb)
                state.editorTarget = null
            },
        )
    }

    SpendSenseDialogHost(
        targetState = state.pendingDelete,
        onDismissRequest = { if (!saving) state.pendingDelete = null },
    ) { target ->
        DeleteCategoryDialog(
            item = target,
            saving = saving,
            onDismiss = { if (!saving) state.pendingDelete = null },
            onConfirm = {
                state.pendingDelete = null
                onDeleteCategory(target.type, target.name)
            },
        )
    }
}

@Composable
private fun ReorderTriggerPill(
    compact: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(CircleShape)
            .background(DashboardInk.copy(alpha = 0.055f))
            .border(1.dp, DashboardBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        HomeIcon(HomeGlyph.Reorder, DashboardInk, Modifier.size(13.dp))
        Text("Reorder", style = dashboardType(12, medium = true), maxLines = 1, softWrap = false)
    }
}

@Composable
private fun ReorderModeBar(
    hasSavedOrder: Boolean,
    saving: Boolean,
    onCancel: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "Rearrange categories",
                modifier = Modifier.semantics { heading() },
                style = dashboardType(18, medium = true),
            )
            Text(
                "Drag handles or use arrows to set your order.",
                style = dashboardType(12, color = DashboardMuted),
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasSavedOrder) {
                TextButton(
                    onClick = onReset,
                    enabled = !saving,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("Reset", style = dashboardType(13, medium = true, color = DashboardMuted))
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(CircleShape)
                    .background(DashboardInk.copy(alpha = 0.06f))
                    .clickable(enabled = !saving, role = Role.Button, onClick = onCancel)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Cancel", style = dashboardType(13, medium = true))
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(CircleShape)
                    .background(DashboardInk)
                    .clickable(enabled = !saving, role = Role.Button, onClick = onSave)
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Save order", style = dashboardType(13, medium = true, color = DashboardCanvas))
            }
        }
    }
}

@Composable
private fun CategoryIconBadge(
    glyph: HomeGlyph,
    iconColor: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = DashboardInk.copy(alpha = 0.055f),
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .background(containerColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        HomeIcon(glyph, iconColor, Modifier.size(19.dp))
    }
}

@Composable
private fun CategoryItemRow(
    item: CategoryManagerItem,
    expanded: Boolean,
    showDivider: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val canModify = item.name != Ledger.FallbackCategory
    val glyph = transactionCategoryGlyph(item.name, item.iconKey)
    val iconColor = Color(item.colorArgb)
    val interactionSource = remember { MutableInteractionSource() }
    val fallbackLabel = if (item.name == Ledger.FallbackCategory) "Default fallback" else null

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 2.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DashboardCard)
                    .then(
                        if (canModify) {
                            Modifier.clickable(
                                interactionSource = interactionSource,
                                indication = ripple(color = DashboardInk.copy(alpha = 0.45f)),
                                role = Role.Button,
                                onClick = onClick,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 10.dp),
            ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 70.dp)
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CategoryIconBadge(
                    glyph = glyph,
                    iconColor = iconColor,
                )

                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            item.name,
                            modifier = Modifier.weight(1f, fill = false),
                            style = dashboardType(15, medium = true),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.isCustom && !item.isBuiltIn) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(DashboardInk.copy(alpha = 0.06f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    "Custom",
                                    style = dashboardType(10, medium = true, color = DashboardMuted),
                                )
                            }
                        }
                    }

                    if (fallbackLabel != null) {
                        Text(
                            fallbackLabel,
                            style = dashboardType(12, color = DashboardMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (canModify) {
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (expanded) 180f else 0f,
                        animationSpec = if (rememberReducedMotion()) {
                            snap()
                        } else {
                            spring(dampingRatio = 0.88f, stiffness = 440f)
                        },
                        label = "CategoryRowChevron",
                    )
                    HomeIcon(
                        glyph = HomeGlyph.ChevronDown,
                        color = DashboardMuted,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            }

            if (canModify) {
                CategoryInlineActions(
                    visible = expanded,
                    isCustomOnly = item.isCustom && !item.isBuiltIn,
                    onEdit = onEdit,
                    onDelete = onDelete,
                )
            }
          }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 10.dp),
                color = DashboardBorder,
            )
        }
    }
}

@Composable
private fun ReorderCategoryRow(
    name: String,
    glyph: HomeGlyph,
    iconColor: Color,
    isCustom: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isDragging: Boolean,
    dragTranslationYProvider: () -> Float,
    showDivider: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val dragScaleState = animateFloatAsState(
        targetValue = if (isDragging) 1.018f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.88f, stiffness = 460f),
        label = "ReorderCategoryScale",
    )
    val dragElevation by animateDpAsState(
        targetValue = if (isDragging) 10.dp else 0.dp,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.92f, stiffness = 460f),
        label = "ReorderCategoryElevation",
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = dragTranslationYProvider()
                val dragScale = dragScaleState.value
                scaleX = dragScale
                scaleY = dragScale
            }
            .shadow(
                elevation = dragElevation,
                shape = DashboardCard,
                ambientColor = DashboardInk.copy(alpha = 0.14f),
                spotColor = DashboardInk.copy(alpha = 0.16f),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(DashboardCard)
                .then(
                    if (isDragging) {
                        Modifier
                            .background(DashboardCanvas)
                            .border(1.dp, DashboardInk.copy(alpha = 0.25f), DashboardCard)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CategoryIconBadge(
                glyph = glyph,
                iconColor = iconColor,
            )

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    name,
                    modifier = Modifier.weight(1f, fill = false),
                    style = dashboardType(14, medium = true),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isCustom) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(DashboardInk.copy(alpha = 0.06f))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    ) {
                        Text(
                            "Custom",
                            style = dashboardType(10, medium = true, color = DashboardMuted),
                        )
                    }
                }
            }

            ReorderStepButton(
                glyph = HomeGlyph.ChevronUp,
                label = "Move $name up",
                enabled = canMoveUp,
                onClick = onMoveUp,
            )
            ReorderStepButton(
                glyph = HomeGlyph.ChevronDown,
                label = "Move $name down",
                enabled = canMoveDown,
                onClick = onMoveDown,
            )

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .pointerInput(name) {
                        detectDragGestures(
                            onDragStart = { onDragStart() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDragDelta(dragAmount.y)
                            },
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragEnd,
                        )
                    }
                    .semantics { contentDescription = "Drag to reorder $name" },
                contentAlignment = Alignment.Center,
            ) {
                HomeIcon(HomeGlyph.DragHandle, DashboardMuted, Modifier.size(18.dp))
            }
        }
        if (showDivider && !isDragging) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 10.dp),
                color = DashboardBorder,
            )
        }
    }
}

@Composable
private fun ReorderStepButton(
    glyph: HomeGlyph,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(DashboardInk.copy(alpha = if (enabled) 0.055f else 0.025f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        HomeIcon(
            glyph = glyph,
            color = if (enabled) DashboardInk else DashboardInk.copy(alpha = 0.25f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun CategoryInlineActions(
    visible: Boolean,
    isCustomOnly: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            expandFrom = Alignment.Top,
        ) + fadeIn(
            animationSpec = tween(durationMillis = 180, delayMillis = 30),
        ),
        exit = shrinkVertically(
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(
            animationSpec = tween(durationMillis = 120),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpandableActionPill(
                label = "Edit",
                glyph = HomeGlyph.Edit,
                containerColor = DashboardSurface,
                borderColor = DashboardBorder,
                contentColor = DashboardInk,
                onClick = onEdit,
                modifier = Modifier.weight(1f),
                horizontalPadding = 14.dp,
                overflow = TextOverflow.Ellipsis,
            )
            val actionAccent = if (isCustomOnly) DashboardDanger else DashboardOrange
            ExpandableActionPill(
                label = if (isCustomOnly) "Delete" else "Hide",
                glyph = if (isCustomOnly) HomeGlyph.Delete else HomeGlyph.EyeOff,
                containerColor = actionAccent.copy(alpha = 0.12f),
                borderColor = actionAccent.copy(alpha = 0.28f),
                contentColor = actionAccent,
                onClick = onDelete,
                modifier = Modifier.weight(1f),
                horizontalPadding = 14.dp,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CategoryEditorDialog(
    ledger: Ledger,
    existingName: String?,
    initialType: TransactionType,
    initialIconKey: String,
    initialColorArgb: Long,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (TransactionType, String, String, Long) -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        CategoryEditorDialogContent(
            ledger = ledger,
            existingName = existingName,
            initialType = initialType,
            initialIconKey = initialIconKey,
            initialColorArgb = initialColorArgb,
            saving = saving,
            onDismiss = onDismiss,
            onSave = onSave,
        )
    }
}

@Composable
private fun CategoryEditorDialogContent(
    ledger: Ledger,
    existingName: String?,
    initialType: TransactionType,
    initialIconKey: String,
    initialColorArgb: Long,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (TransactionType, String, String, Long) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val isEditing = existingName != null
    var type by rememberSaveable(existingName, initialType) { mutableStateOf(initialType) }
    var name by rememberSaveable(existingName) { mutableStateOf(existingName.orEmpty()) }
    var selectedIconKey by rememberSaveable(existingName, initialIconKey) { mutableStateOf(initialIconKey) }
    var selectedColorArgb by rememberSaveable(existingName, initialColorArgb) { mutableLongStateOf(initialColorArgb) }
    val requestDismiss = rememberDraftDismiss(
        dirty = name != existingName.orEmpty() || type != initialType ||
            selectedIconKey != initialIconKey || selectedColorArgb != initialColorArgb,
        enabled = !saving,
        onDismiss = onDismiss,
    )

    val trimmed = name.trim()
    val duplicate = remember(ledger, type, trimmed, existingName) {
        trimmed.isNotEmpty() && ledger.categoryOptions(type).any { active ->
            active.equals(trimmed, ignoreCase = true) &&
                (existingName == null || !active.equals(existingName, ignoreCase = true))
        }
    }
    val reservedFallback = trimmed.equals(Ledger.FallbackCategory, ignoreCase = true) &&
        (existingName == null || !existingName.equals(Ledger.FallbackCategory, ignoreCase = true))

    val validationMessage = when {
        duplicate -> "A ${type.name.lowercase()} category named “$trimmed” already exists."
        reservedFallback -> "“${Ledger.FallbackCategory}” is reserved for fallback transactions."
        else -> null
    }
    val canSave = trimmed.isNotEmpty() && validationMessage == null && !saving

    val selectedGlyph = remember(selectedIconKey, trimmed) {
        transactionCategoryGlyph(trimmed, selectedIconKey)
    }
    val selectedColor = Color(selectedColorArgb)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = 20.dp)
            .widthIn(max = 440.dp),
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .background(DashboardInk.copy(alpha = 0.055f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(selectedGlyph, selectedColor, Modifier.size(21.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (isEditing) "Edit category" else "New category",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                    )
                    Text(
                        trimmed.ifEmpty { "${type.name} category" },
                        style = dashboardType(13, color = DashboardMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!isEditing) {
                Row(
                    Modifier.fillMaxWidth().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(TransactionType.Expense, TransactionType.Income).forEach { option ->
                        val active = type == option
                        val ink = if (active) DashboardCanvas else DashboardInk
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(CircleShape)
                                .background(if (active) DashboardInk else DashboardCanvas)
                                .border(1.dp, if (active) DashboardInk else DashboardBorder, CircleShape)
                                .selectable(selected = active, role = Role.RadioButton) { type = option },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(option.name, style = dashboardType(13, medium = true, color = ink))
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    singleLine = true,
                    isError = validationMessage != null,
                    label = { Text("Category name", style = dashboardType(13)) },
                    textStyle = dashboardType(15),
                    shape = DashboardCard,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DashboardInk,
                        unfocusedBorderColor = DashboardBorder,
                        errorBorderColor = DashboardDanger,
                        cursorColor = DashboardInk,
                        focusedLabelColor = DashboardInk,
                        unfocusedLabelColor = DashboardMuted,
                        errorLabelColor = DashboardDanger,
                    ),
                )
                if (validationMessage != null) {
                    Text(validationMessage, style = dashboardType(12, color = DashboardDanger))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Icon color", style = dashboardType(13, medium = true))
                FlowRow(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CategoryColorChoices.forEach { (argb, label) ->
                        val active = selectedColorArgb == argb
                        val swatchColor = Color(argb)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .selectable(selected = active, role = Role.RadioButton) {
                                    selectedColorArgb = argb
                                }
                                .semantics { contentDescription = "$label icon color" },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) {
                                HomeIcon(HomeGlyph.Check, Color.White, Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose an icon", style = dashboardType(13, medium = true))
                FlowRow(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CategoryIconChoices.forEach { (glyph, label) ->
                        val active = selectedIconKey == glyph.name
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) DashboardInk.copy(alpha = 0.13f) else DashboardInk.copy(alpha = 0.05f),
                                )
                                .selectable(selected = active, role = Role.RadioButton) {
                                    selectedIconKey = glyph.name
                                }
                                .semantics { contentDescription = label },
                            contentAlignment = Alignment.Center,
                        ) {
                            HomeIcon(
                                glyph = glyph,
                                color = if (active) selectedColor else DashboardInk,
                                modifier = Modifier.size(19.dp),
                            )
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
                        .clickable(enabled = !saving, role = Role.Button, onClick = requestDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        onSave(type, trimmed, selectedIconKey, selectedColorArgb)
                    },
                    enabled = canSave,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                        disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                        disabledContentColor = DashboardMuted,
                    ),
                ) {
                    Text(
                        if (saving) "Saving…" else if (isEditing) "Save" else "Create",
                        style = dashboardType(14, medium = true, color = Color.Unspecified),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeleteCategoryDialog(
    item: CategoryManagerItem,
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        DeleteCategoryDialogContent(
            item = item,
            saving = saving,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
    }
}

@Composable
private fun DeleteCategoryDialogContent(
    item: CategoryManagerItem,
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val isCustomOnly = item.isCustom && !item.isBuiltIn
    val actionWord = if (isCustomOnly) "Delete" else "Hide"
    val headerGlyph = if (isCustomOnly) HomeGlyph.Delete else HomeGlyph.EyeOff
    val headerBadgeColor = if (isCustomOnly) {
        DashboardDanger.copy(alpha = 0.14f)
    } else {
        DashboardInk.copy(alpha = 0.08f)
    }
    val headerIconColor = if (isCustomOnly) DashboardDanger else DashboardInk
    val confirmContainerColor = if (isCustomOnly) DashboardDanger else DashboardInk
    val confirmContentColor = if (isCustomOnly) Color.White else DashboardCanvas
    val glyph = transactionCategoryGlyph(item.name, item.iconKey)
    val affectedText = when (item.totalTransactionCount) {
        0 -> "No existing transactions use this category."
        1 -> "1 existing transaction will move to ${Ledger.FallbackCategory}."
        else -> "${item.totalTransactionCount} existing transactions will move to ${Ledger.FallbackCategory}."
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
                        .background(headerBadgeColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(headerGlyph, headerIconColor, Modifier.size(20.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "$actionWord ${item.name}?",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(20, medium = true),
                    )
                    Text(
                        if (isCustomOnly) {
                            "Custom category will be removed."
                        } else {
                            "You can restore default categories anytime."
                        },
                        style = dashboardType(13, color = DashboardMuted),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .background(DashboardCanvas, CircleShape)
                        .border(1.dp, DashboardBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(glyph, Color(item.colorArgb), Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(item.name, style = dashboardType(15, medium = true))
                    Text(affectedText, style = dashboardType(12, color = DashboardMuted))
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
                        .clickable(enabled = !saving, role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = onConfirm,
                    enabled = !saving,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = confirmContainerColor,
                        contentColor = confirmContentColor,
                    ),
                ) {
                    Text(actionWord, style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }
}

@Preview(name = "Categories light", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun CategoriesPreviewLight() {
    val ledger = Ledger(
        currencyCode = "INR",
        wallets = emptyList(),
        transactions = emptyList(),
        currencySymbol = "₹",
        customCategories = listOf(
            CustomCategory(1, "Pets", TransactionType.Expense, HomeGlyph.Gift.name, 0xFFE65A8EL),
        ),
    )
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas) { padding ->
            CategoriesScreen(
                ledger = ledger,
                saving = false,
                error = null,
                onBack = {},
                onSaveCategory = { _, _, _, _, _ -> },
                onDeleteCategory = { _, _ -> },
                onRestoreDefaults = {},
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Preview(name = "Categories dark", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun CategoriesPreviewDark() {
    val ledger = Ledger(
        currencyCode = "USD",
        wallets = emptyList(),
        transactions = emptyList(),
        currencySymbol = "$",
        customCategories = listOf(
            CustomCategory(1, "Pets", TransactionType.Expense, HomeGlyph.Gift.name, 0xFFE65A8EL),
        ),
    )
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(containerColor = DashboardCanvas) { padding ->
                CategoriesScreen(
                    ledger = ledger,
                    saving = false,
                    error = null,
                    onBack = {},
                    onSaveCategory = { _, _, _, _, _ -> },
                    onDeleteCategory = { _, _ -> },
                    onRestoreDefaults = {},
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            }
        }
    }
}

@Preview(name = "Category editor modal", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun CategoryEditorDialogPreview() {
    val ledger = Ledger("INR", emptyList(), emptyList(), currencySymbol = "₹")
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        CategoryEditorDialogContent(
            ledger = ledger,
            existingName = null,
            initialType = TransactionType.Expense,
            initialIconKey = HomeGlyph.Appearance.name,
            initialColorArgb = CategoryColorChoices.first().first,
            saving = false,
            onDismiss = {},
            onSave = { _, _, _, _ -> },
        )
    }
}

@Preview(name = "Hide category modal dark", showBackground = true, backgroundColor = 0xFF1C1B1C)
@Composable
private fun HideCategoryDialogDarkPreview() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            DeleteCategoryDialogContent(
                item = CategoryManagerItem(
                    name = "Food & drink",
                    type = TransactionType.Expense,
                    iconKey = null,
                    colorArgb = resolveCategoryColorArgb("Food & drink"),
                    isCustom = false,
                    isBuiltIn = true,
                    totalTransactionCount = 1853,
                    totalAmount = 0L,
                ),
                saving = false,
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}

@Preview(name = "Category reorder mode", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun CategoryReorderPreview() {
    val names = listOf("Bills", "Food & drink", "Transport", "Pets")
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Column(Modifier.padding(14.dp)) {
            ReorderModeBar(
                hasSavedOrder = true,
                saving = false,
                onCancel = {},
                onReset = {},
                onSave = {},
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
            HorizontalDivider(Modifier.padding(horizontal = 10.dp), color = DashboardBorder)
            names.forEachIndexed { index, name ->
                ReorderCategoryRow(
                    name = name,
                    glyph = transactionCategoryGlyph(name),
                    iconColor = Color(resolveCategoryColorArgb(name)),
                    isCustom = name == "Pets",
                    canMoveUp = index > 0,
                    canMoveDown = index < names.lastIndex,
                    isDragging = false,
                    dragTranslationYProvider = { 0f },
                    showDivider = index < names.lastIndex,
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
