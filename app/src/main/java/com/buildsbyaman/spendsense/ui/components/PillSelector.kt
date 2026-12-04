package com.buildsbyaman.spendsense.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.dashboardType

@Composable
internal fun <T> PillSelector(
    label: String,
    glyph: HomeGlyph,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    optionGlyph: (T) -> HomeGlyph,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (rememberReducedMotion()) {
            snap()
        } else {
            spring(dampingRatio = 0.88f, stiffness = 460f)
        },
        label = "PillSelectorChevron",
    )

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = 38.dp)
                .clip(CircleShape)
                .background(DashboardInk.copy(alpha = 0.055f))
                .border(1.dp, DashboardBorder, CircleShape)
                .clickable(enabled = enabled, role = Role.Button) { expanded = true }
                .padding(horizontal = if (compact) 6.dp else 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp),
        ) {
            HomeIcon(glyph, DashboardInk, Modifier.size(14.dp))
            Text(
                label,
                modifier = Modifier.weight(1f, fill = false),
                style = dashboardType(13, medium = true),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            HomeIcon(
                HomeGlyph.ChevronDown,
                DashboardMuted,
                Modifier
                    .size(13.dp)
                    .graphicsLayer { rotationZ = chevronRotation },
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = DashboardCanvas,
            shape = DashboardCard,
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HomeIcon(
                                optionGlyph(option),
                                if (isSelected) DashboardInk else DashboardMuted,
                                Modifier.size(15.dp),
                            )
                            Text(
                                optionLabel(option),
                                modifier = Modifier.weight(1f),
                                style = dashboardType(14, medium = isSelected),
                            )
                            if (isSelected) {
                                HomeIcon(HomeGlyph.Check, DashboardInk, Modifier.size(16.dp))
                            }
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}
