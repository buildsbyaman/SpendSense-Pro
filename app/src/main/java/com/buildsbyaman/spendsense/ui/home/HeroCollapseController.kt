package com.buildsbyaman.spendsense.ui.home

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Stable
internal class HeroCollapseController(
    initialSavedFraction: Float = 0f,
) {
    var offsetPx by mutableFloatStateOf(0f)
    var maxCollapsePx by mutableFloatStateOf(1f)
    private var pendingRestoredFraction: Float? = initialSavedFraction.coerceIn(0f, 1f).takeIf { it > 0f }
    private var settleJob: Job? = null

    val fraction: Float
        get() = (offsetPx / maxCollapsePx.coerceAtLeast(1f)).coerceIn(0f, 1f)

    val isCollapsed: Boolean
        get() = offsetPx >= maxCollapsePx - 0.5f

    fun updateMaxCollapse(nextMax: Float) {
        val safeMax = nextMax.coerceAtLeast(1f)
        val restored = pendingRestoredFraction
        if (restored != null) {
            maxCollapsePx = safeMax
            offsetPx = (restored * safeMax).coerceIn(0f, safeMax)
            pendingRestoredFraction = null
        } else if (abs(safeMax - maxCollapsePx) > 0.5f) {
            val currentFrac = fraction
            maxCollapsePx = safeMax
            offsetPx = (currentFrac * safeMax).coerceIn(0f, safeMax)
        } else {
            maxCollapsePx = safeMax
            offsetPx = offsetPx.coerceIn(0f, safeMax)
        }
    }

    fun cancelAnimation() {
        settleJob?.cancel()
        settleJob = null
    }

    fun consumeCollapseDelta(deltaY: Float): Float {
        val max = maxCollapsePx.coerceAtLeast(1f)
        val previous = offsetPx.coerceIn(0f, max)
        val next = (previous - deltaY).coerceIn(0f, max)
        offsetPx = next
        return previous - next
    }

    suspend fun flingCollapse(
        availableVelocityY: Float,
        decaySpec: DecayAnimationSpec<Float>,
        reducedMotion: Boolean,
    ): Float {
        val max = maxCollapsePx.coerceAtLeast(1f)
        if (availableVelocityY >= 0f || offsetPx >= max) return 0f
        if (reducedMotion) {
            offsetPx = max
            return 0f
        }
        var consumedVelocityY = availableVelocityY
        try {
            AnimationState(
                initialValue = offsetPx.coerceIn(0f, max),
                initialVelocity = -availableVelocityY,
            ).animateDecay(decaySpec) {
                if (value >= max) {
                    offsetPx = max
                    val leftoverOffsetVel = velocity.coerceAtLeast(0f)
                    consumedVelocityY = availableVelocityY + leftoverOffsetVel
                    cancelAnimation()
                } else {
                    offsetPx = value.coerceIn(0f, max)
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        }
        return consumedVelocityY
    }

    suspend fun flingExpand(
        availableVelocityY: Float,
        decaySpec: DecayAnimationSpec<Float>,
        reducedMotion: Boolean,
    ): Float {
        val max = maxCollapsePx.coerceAtLeast(1f)
        if (availableVelocityY <= 0f || offsetPx <= 0f) return 0f
        if (reducedMotion) {
            offsetPx = 0f
            return 0f
        }
        var consumedVelocityY = availableVelocityY
        try {
            AnimationState(
                initialValue = offsetPx.coerceIn(0f, max),
                initialVelocity = -availableVelocityY,
            ).animateDecay(decaySpec) {
                if (value <= 0f) {
                    offsetPx = 0f
                    val leftoverOffsetVel = velocity.coerceAtMost(0f)
                    consumedVelocityY = availableVelocityY + leftoverOffsetVel
                    cancelAnimation()
                } else {
                    offsetPx = value.coerceIn(0f, max)
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        }
        return consumedVelocityY
    }

    fun launchSettle(
        scope: CoroutineScope,
        targetCollapsed: Boolean,
        reducedMotion: Boolean,
    ) {
        val max = maxCollapsePx.coerceAtLeast(1f)
        val target = if (targetCollapsed) max else 0f
        if (abs(offsetPx - target) <= 0.5f) {
            offsetPx = target
            return
        }
        cancelAnimation()
        if (reducedMotion) {
            offsetPx = target
            return
        }
        settleJob = scope.launch {
            AnimationState(initialValue = offsetPx.coerceIn(0f, max)).animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = 0.94f,
                    stiffness = 380f,
                ),
            ) {
                offsetPx = value.coerceIn(0f, max)
            }
        }
    }

    companion object {
        val Saver: Saver<HeroCollapseController, Float> = Saver(
            save = { it.fraction },
            restore = { HeroCollapseController(initialSavedFraction = it) },
        )
    }
}
