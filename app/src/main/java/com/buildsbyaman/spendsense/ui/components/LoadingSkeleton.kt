package com.buildsbyaman.spendsense.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk

@Composable
internal fun LoadingSkeleton(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = if (rememberReducedMotion()) {
        Modifier
    } else {
        val transition = rememberInfiniteTransition(label = "Loading skeleton")
        val opacity = transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.6f,
            animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
            label = "Skeleton opacity",
        )
        Modifier.graphicsLayer { alpha = opacity.value }
    }
    Column(
        modifier = modifier.then(motion).clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
internal fun SkeletonBlock(modifier: Modifier, shape: Shape = CircleShape) {
    Box(modifier.background(DashboardInk.copy(alpha = 0.12f), shape))
}

@Composable
internal fun LoadingLine(label: String, modifier: Modifier = Modifier) {
    LoadingSkeleton(label, modifier) {
        SkeletonBlock(Modifier.fillMaxWidth(0.62f).height(12.dp))
    }
}

@Composable
internal fun LoadingSummarySkeleton(label: String, modifier: Modifier = Modifier) {
    LoadingSkeleton(label, modifier.fillMaxWidth()) {
        SkeletonBlock(Modifier.fillMaxWidth(0.38f).height(14.dp))
        SkeletonBlock(Modifier.fillMaxWidth(0.54f).height(34.dp))
        SkeletonBlock(Modifier.fillMaxWidth(0.7f).height(12.dp))
    }
}

@Composable
internal fun LoadingRowsSkeleton(
    label: String,
    modifier: Modifier = Modifier,
    rows: Int = 4,
) {
    LoadingSkeleton(label, modifier.fillMaxWidth()) {
        repeat(rows) { index ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SkeletonBlock(Modifier.size(38.dp), DashboardCard)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(if (index % 2 == 0) 0.74f else 0.55f).height(14.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(0.42f).height(11.dp))
                }
                SkeletonBlock(Modifier.fillMaxWidth(0.2f).height(14.dp))
            }
        }
    }
}
