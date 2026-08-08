package com.devansh.cadence.ui.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Motion vocabulary. Premium reads as *responsive*, not slow — durations stay
 * short and nothing is linear.
 */
object Motion {

    /** Default for layout and card changes: settles quickly, barely overshoots. */
    fun <T> standard(): SpringSpec<T> = spring(
        dampingRatio = 0.75f,
        stiffness = Spring.StiffnessMediumLow,
    )

    /** Chips, toggles, tick confirmations — a bit of bounce. */
    fun <T> playful(): SpringSpec<T> = spring(
        dampingRatio = 0.55f,
        stiffness = Spring.StiffnessMedium,
    )

    /** Snappy, no overshoot — for things that shouldn't wobble. */
    fun <T> crisp(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    val sizeSpring: FiniteAnimationSpec<IntSize> = spring(
        dampingRatio = 0.75f,
        stiffness = Spring.StiffnessMediumLow,
    )

    val offsetSpring: FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = 0.75f,
        stiffness = Spring.StiffnessMediumLow,
    )

    /** Value read-outs count up rather than snapping. */
    fun <T> counter(): AnimationSpec<T> = tween(durationMillis = 650)

    /** Progress arcs sweep in on first appearance. */
    fun <T> sweep(): AnimationSpec<T> = tween(durationMillis = 900)

    const val FADE_IN = 220
    const val FADE_OUT = 150
    const val STAGGER_STEP = 40
}

typealias SpringSpec<T> = androidx.compose.animation.core.SpringSpec<T>
