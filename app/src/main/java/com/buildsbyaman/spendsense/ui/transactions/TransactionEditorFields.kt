package com.buildsbyaman.spendsense.ui.transactions

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.finance.Transaction
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun TransactionDates(
    today: LocalDate,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit
) {
    val nearbyDates = remember(today) { (-14L..14L).map(today::plusDays) }
    val dates = remember(nearbyDates, selected) {
        if (selected in nearbyDates) nearbyDates else (nearbyDates + selected).sorted()
    }
    val selectedIndex = dates.indexOf(selected)
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val dayFormat = remember { DateTimeFormatter.ofPattern("d MMM") }
    val otherYearFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT) }
    val fullDateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }
    val yesterday = today.minusDays(1)
    val tomorrow = today.plusDays(1)
    val reverseLayout = LocalLayoutDirection.current == LayoutDirection.Rtl

    LaunchedEffect(selected, selectedIndex) {
        if (state.firstVisibleItemIndex != selectedIndex || state.firstVisibleItemScrollOffset != 0) {
            state.animateScrollToItem(selectedIndex)
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val chipWidth = (72.dp * fontScale).coerceAtMost(maxWidth)
        LazyRow(
            modifier = Modifier.fillMaxWidth().matchAppRefreshRate().selectableGroup()
                .semantics { contentDescription = "Transaction date" },
            state = state,
            contentPadding = PaddingValues(horizontal = (maxWidth - chipWidth) / 2),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            reverseLayout = reverseLayout
        ) {
            items(
                items = dates,
                key = { it.toEpochDay() },
                contentType = { "date-pill" },
            ) { date ->
                val relativeDay = when (date) {
                    yesterday -> "Yesterday"
                    today -> "Today"
                    tomorrow -> "Tomorrow"
                    else -> null
                }
                val fullDate = date.format(fullDateFormat)
                TransactionPill(
                    label = relativeDay ?: date.format(if (date.year == today.year) dayFormat else otherYearFormat),
                    selected = date == selected,
                    onClick = { onSelect(date) },
                    modifier = Modifier.width(chipWidth),
                    description = if (relativeDay == null) fullDate else "$relativeDay, $fullDate",
                    textSize = 11
                )
            }
        }
    }
}

@Composable
internal fun <T> TransactionChoices(
    label: String,
    options: List<T>,
    selected: T?,
    display: (T) -> String,
    glyph: (T) -> HomeGlyph? = { null },
    onSelect: (T) -> Unit
) {
    TransactionChoiceRow(
        label = label,
        options = options,
        selected = selected,
        display = display,
        glyph = glyph,
        onSelect = onSelect,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun <T> TransactionChoiceRow(
    label: String,
    options: List<T>,
    selected: T?,
    display: (T) -> String,
    modifier: Modifier = Modifier,
    glyph: (T) -> HomeGlyph? = { null },
    onSelect: (T) -> Unit,
) {
    val index = options.indexOf(selected)
    val state = rememberLazyListState(initialFirstVisibleItemIndex = index.coerceAtLeast(0))
    LaunchedEffect(selected, index) {
        if (index >= 0 && state.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            state.scrollToItem(index)
        }
    }

    LazyRow(
        modifier = modifier.fillMaxWidth().matchAppRefreshRate().selectableGroup().semantics { contentDescription = label },
        state = state,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(
            items = options,
            contentType = { "choice-pill" },
        ) { option ->
            TransactionPill(
                label = display(option),
                selected = option == selected,
                onClick = { onSelect(option) },
                modifier = Modifier.widthIn(min = 48.dp, max = 224.dp),
                glyph = glyph(option),
                horizontalPadding = 14.dp
            )
        }
    }
}

@Composable
internal fun TransactionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: HomeGlyph? = null,
    description: String? = null,
    textSize: Int = 12,
    horizontalPadding: Dp = 8.dp
) {
    val reducedMotion = rememberReducedMotion()
    val colorSpec = if (reducedMotion) snap<Color>() else spring(dampingRatio = 1f, stiffness = 500f)
    val ink by animateColorAsState(if (selected) DashboardCanvas else DashboardInk, colorSpec, label = "TxPillInk")
    val bg by animateColorAsState(if (selected) DashboardInk else DashboardCanvas, colorSpec, label = "TxPillBg")
    val border by animateColorAsState(if (selected) DashboardInk else DashboardBorder, colorSpec, label = "TxPillBorder")
    Row(
        modifier.heightIn(min = 48.dp).padding(vertical = 7.dp).clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .then(if (description == null) Modifier else Modifier.semantics { contentDescription = description })
            .padding(horizontal = horizontalPadding, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (glyph != null) HomeIcon(glyph, ink, Modifier.size(14.dp))
        Text(label, style = dashboardType(textSize, medium = selected, color = ink))
    }
}
