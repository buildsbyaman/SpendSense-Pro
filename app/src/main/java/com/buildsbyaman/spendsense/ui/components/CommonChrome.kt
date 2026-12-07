package com.buildsbyaman.spendsense.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardOnAccent
import com.buildsbyaman.spendsense.ui.theme.DashboardOrange
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val EditorSidePadding = 24.dp
private val HeaderTouchSize = 56.dp
private val HeaderCircleSize = 44.dp

@Composable
internal fun LedgerEditorHeader(
    title: String,
    onBack: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TransactionIconButton(HomeGlyph.Back, "Back", onBack, enabled = enabled)
        Text(title, Modifier.weight(1f).semantics { heading() }, style = dashboardType(24, medium = true))
        trailing()
    }
}

@Composable
internal fun TransactionIconButton(
    glyph: HomeGlyph,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    containerColor: Color = DashboardInk.copy(alpha = 0.05f),
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(HeaderTouchSize).semantics { contentDescription = label },
    ) {
        Box(
            Modifier.size(HeaderCircleSize).background(containerColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            HomeIcon(
                glyph,
                if (containerColor == DashboardOrange) DashboardOnAccent else if (enabled) DashboardInk else DashboardMuted,
                Modifier.size(22.dp),
            )
        }
    }
}

@Composable
internal fun LedgerEditorSaveButton(
    label: String,
    enabled: Boolean,
    saving: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !saving,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = EditorSidePadding)
            .padding(top = 6.dp, bottom = 10.dp)
            .heightIn(min = 52.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = DashboardInk,
            contentColor = DashboardCanvas,
            disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
            disabledContentColor = DashboardMuted,
        ),
    ) {
        Text(
            if (saving) "Saving…" else label,
            style = dashboardType(15, medium = true, color = Color.Unspecified),
        )
    }
}

@Composable
internal fun FilterHeaderButton(
    activeCount: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val active = activeCount > 0
    val description = if (active) "Filters, $activeCount active" else "Filters"
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp).semantics { contentDescription = description },
    ) {
        Box(Modifier.size(44.dp)) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        if (active) DashboardInk.copy(alpha = 0.12f) else DashboardInk.copy(alpha = 0.055f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                HomeIcon(
                    glyph = HomeGlyph.Filter,
                    color = DashboardInk,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (active) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(11.dp)
                        .background(DashboardOrange, CircleShape)
                        .border(1.5.dp, DashboardCanvas, CircleShape),
                )
            }
        }
    }
}

@Composable
internal fun InlineFilterPill(
    activeCount: Int,
    enabled: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val active = activeCount > 0
    Row(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(CircleShape)
            .background(
                if (active) DashboardInk.copy(alpha = 0.12f) else DashboardInk.copy(alpha = 0.055f),
            )
            .border(
                1.dp,
                if (active) DashboardInk.copy(alpha = 0.4f) else DashboardBorder,
                CircleShape,
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 11.dp, vertical = 6.dp)
            .semantics {
                contentDescription = if (active) "Filters, $activeCount active" else "Filters"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        HomeIcon(
            glyph = HomeGlyph.Filter,
            color = DashboardInk,
            modifier = Modifier.size(13.dp),
        )
        Text(
            if (active) "Filter ($activeCount)" else "Filter",
            style = dashboardType(12, medium = true),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
internal fun InlineAddPill(
    contentDescription: String,
    enabled: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    label: String = "Add",
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(CircleShape)
            .background(DashboardSurface)
            .border(1.dp, DashboardBorder, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 11.dp, vertical = 6.dp)
            .semantics { this.contentDescription = contentDescription },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        HomeIcon(HomeGlyph.Add, DashboardInk, Modifier.size(13.dp))
        Text(label, style = dashboardType(12, medium = true))
    }
}

@Composable
internal fun MonthHeadingRow(
    selectedMonth: YearMonth,
    monthTitleFormat: DateTimeFormatter,
    animationLabel: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedContent(
            targetState = selectedMonth,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    val forward = targetState >= initialState
                    val slideSpec = spring<IntOffset>(
                        dampingRatio = 0.92f,
                        stiffness = 460f,
                    )
                    (slideInVertically(slideSpec) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(180)))
                        .togetherWith(
                            slideOutVertically(slideSpec) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(140)),
                        )
                }
            },
            label = animationLabel,
        ) { month ->
            Text(
                month.format(monthTitleFormat),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .semantics { heading() },
                style = dashboardType(18, medium = true),
            )
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(DashboardInk.copy(alpha = 0.055f))
                .clickable(role = Role.Button, onClick = onPrevious)
                .semantics { contentDescription = "Previous month" },
            contentAlignment = Alignment.Center,
        ) {
            HomeIcon(HomeGlyph.ChevronLeft, DashboardInk, Modifier.size(15.dp))
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(DashboardInk.copy(alpha = 0.055f))
                .clickable(role = Role.Button, onClick = onNext)
                .semantics { contentDescription = "Next month" },
            contentAlignment = Alignment.Center,
        ) {
            HomeIcon(HomeGlyph.Chevron, DashboardInk, Modifier.size(15.dp))
        }
    }
}

@Composable
internal fun DismissibleFilterChip(label: String, onClear: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .background(DashboardInk.copy(alpha = 0.08f))
            .border(1.dp, DashboardBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClear)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            label,
            style = dashboardType(12, medium = true),
            maxLines = 1,
        )
        Text("×", style = dashboardType(13, medium = true, color = DashboardMuted))
    }
}

@Composable
internal fun EmptyFilteredState(
    glyph: HomeGlyph,
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(46.dp)
                .background(DashboardInk.copy(alpha = 0.055f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            HomeIcon(glyph, DashboardInk, Modifier.size(20.dp))
        }
        Text(
            title,
            modifier = Modifier.padding(top = 2.dp).semantics { heading() },
            textAlign = TextAlign.Center,
            style = dashboardType(16, medium = true),
        )
        Text(
            message,
            modifier = Modifier.widthIn(max = 272.dp),
            textAlign = TextAlign.Center,
            style = dashboardType(13, color = DashboardMuted),
        )
        TextButton(
            onClick = onPrimary,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Text(primaryLabel, style = dashboardType(13, medium = true))
        }
    }
}

@Composable
internal fun ExpandableActionPill(
    label: String,
    glyph: HomeGlyph,
    containerColor: Color,
    borderColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    Row(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        HomeIcon(glyph, contentColor, Modifier.size(14.dp))
        Text(
            label,
            style = dashboardType(13, medium = true, color = contentColor),
            maxLines = 1,
            overflow = overflow,
        )
    }
}

@Composable
internal fun ExpandableInlineActions(
    visible: Boolean,
    startIndent: Dp,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    endIndent: Dp = 0.dp,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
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
                .padding(start = startIndent, end = endIndent, top = 0.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExpandableActionPill(
                label = "Edit",
                glyph = HomeGlyph.Edit,
                containerColor = DashboardSurface,
                borderColor = DashboardBorder,
                contentColor = DashboardInk,
                onClick = onEdit,
                modifier = Modifier.weight(1f),
            )
            ExpandableActionPill(
                label = "Delete",
                glyph = HomeGlyph.Delete,
                containerColor = DashboardDanger.copy(alpha = 0.12f),
                borderColor = DashboardDanger.copy(alpha = 0.28f),
                contentColor = DashboardDanger,
                onClick = onDelete,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun SpendSenseSwitch(
    checked: Boolean,
    labelPrefix: String = "Switch",
) {
    val reducedMotion = rememberReducedMotion()
    val colorSpec = if (reducedMotion) snap<Color>() else spring(dampingRatio = 1f, stiffness = 460f)
    val dpSpec = if (reducedMotion) snap<Dp>() else spring(dampingRatio = 0.85f, stiffness = 460f)
    val trackColor by animateColorAsState(
        targetValue = if (checked) DashboardInk else DashboardInk.copy(alpha = 0.16f),
        animationSpec = colorSpec,
        label = "${labelPrefix}Track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = dpSpec,
        label = "${labelPrefix}Thumb",
    )
    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(20.dp)
                .background(DashboardCanvas, CircleShape),
        )
    }
}

@Composable
internal fun SelectableOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    labelPrefix: String = "Option",
) {
    val reducedMotion = rememberReducedMotion()
    val colorSpec = if (reducedMotion) snap<Color>() else spring(dampingRatio = 1f, stiffness = 460f)
    val bg by animateColorAsState(if (selected) DashboardInk else DashboardCanvas, colorSpec, label = "${labelPrefix}Bg")
    val fg by animateColorAsState(if (selected) DashboardCanvas else DashboardInk, colorSpec, label = "${labelPrefix}Fg")
    val sub by animateColorAsState(
        if (selected) DashboardCanvas.copy(alpha = 0.72f) else DashboardMuted,
        colorSpec,
        label = "${labelPrefix}Sub",
    )
    val borderColor by animateColorAsState(
        if (selected) DashboardInk else DashboardBorder,
        colorSpec,
        label = "${labelPrefix}Border",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DashboardCard)
            .background(bg)
            .border(1.dp, borderColor, DashboardCard)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = dashboardType(14, medium = true, color = fg))
            Text(subtitle, style = dashboardType(12, color = sub))
        }
        if (selected) {
            Box(
                Modifier
                    .size(22.dp)
                    .background(DashboardCanvas.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                HomeIcon(HomeGlyph.Check, DashboardCanvas, Modifier.size(13.dp))
            }
        }
    }
}

@Composable
internal fun DialogActionRow(
    onCancel: () -> Unit,
    confirmLabel: String,
    confirmEnabled: Boolean = true,
    onConfirm: () -> Unit,
) {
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
                .clickable(role = Role.Button, onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Text("Cancel", style = dashboardType(14, medium = true))
        }
        Button(
            onClick = onConfirm,
            enabled = confirmEnabled,
            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = DashboardInk,
                contentColor = DashboardCanvas,
                disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                disabledContentColor = DashboardMuted,
            ),
        ) {
            Text(confirmLabel, style = dashboardType(14, medium = true, color = Color.Unspecified))
        }
    }
}

@Composable
internal fun StatusMessageDialog(
    message: String,
    onDismiss: () -> Unit,
    title: String? = null,
    glyph: HomeGlyph? = null,
    dismissLabel: String = if (title != null) "Close" else "OK",
    maxWidth: Dp = if (title != null) 400.dp else 380.dp,
) {
    SpendSenseDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = maxWidth),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                if (title != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (glyph != null) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .background(DashboardDanger.copy(alpha = 0.16f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                HomeIcon(glyph, DashboardDanger, Modifier.size(21.dp))
                            }
                        }
                        Text(
                            title,
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(20, medium = true),
                        )
                    }
                    Text(message, style = dashboardType(14, color = DashboardMuted))
                } else {
                    Text(message, style = dashboardType(15, medium = true))
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = if (title != null) 50.dp else 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                    ),
                ) {
                    Text(dismissLabel, style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }
}

internal fun ordinalDay(day: Int): String {
    val mod100 = day % 100
    val suffix = if (mod100 in 11..13) {
        "th"
    } else {
        when (day % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
    }
    return "$day$suffix"
}
