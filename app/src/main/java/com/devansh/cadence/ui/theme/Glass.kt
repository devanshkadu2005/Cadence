package com.devansh.cadence.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Provided at the root so any card, anywhere in the tree, can sample the
 * background without threading the state through every composable.
 */
val LocalHazeState = compositionLocalOf<HazeState?> { null }

/**
 * Ambient background.
 *
 * This exists to give the blur something to work with. Blurring a smooth
 * two-stop gradient produces… a smooth two-stop gradient — which is why flat
 * gradients never read as glass. Overlapping soft colour orbs create real
 * structure, so the blur has edges and colour transitions to smear, and cards
 * visibly pick up whatever they happen to be sitting over.
 *
 * Deliberately static: animating it would force the blur to recompute every
 * frame, which is exactly the cost we don't want.
 */
@Composable
fun AuroraBackground(dark: Boolean, modifier: Modifier = Modifier) {
    val base = Glass.base(dark)

    // Orbs: centre (fraction of w/h), radius (fraction of w), colour.
    val orbs = if (dark) {
        listOf(
            Triple(Offset(0.12f, 0.10f), 0.85f, Color(0xFF1C3B2A).copy(alpha = 0.90f)),
            Triple(Offset(0.92f, 0.22f), 0.75f, Color(0xFF2A2140).copy(alpha = 0.85f)),
            Triple(Offset(0.20f, 0.62f), 0.80f, Color(0xFF123033).copy(alpha = 0.80f)),
            Triple(Offset(0.85f, 0.88f), 0.90f, Color(0xFF3A2318).copy(alpha = 0.75f)),
        )
    } else {
        listOf(
            Triple(Offset(0.10f, 0.08f), 0.80f, Color(0xFFBFE8CC).copy(alpha = 0.95f)),
            Triple(Offset(0.95f, 0.18f), 0.70f, Color(0xFFFFD9C4).copy(alpha = 0.90f)),
            Triple(Offset(0.18f, 0.58f), 0.75f, Color(0xFFCFE6F7).copy(alpha = 0.75f)),
            Triple(Offset(0.90f, 0.82f), 0.85f, Color(0xFFE7DCFB).copy(alpha = 0.70f)),
            Triple(Offset(0.45f, 1.02f), 0.70f, Color(0xFFFFE8D6).copy(alpha = 0.85f)),
        )
    }

    Canvas(modifier.fillMaxSize()) {
        drawRect(base)
        // Brush.radialGradient throws if the radius isn't positive, which can
        // happen on a zero-size first measure pass.
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        orbs.forEach { (centre, radiusFraction, color) ->
            val radius = radiusFraction * size.width
            if (radius <= 0f) return@forEach
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(color, Color.Transparent),
                    center = Offset(centre.x * size.width, centre.y * size.height),
                    radius = radius,
                ),
            )
        }
    }
}

object Glass {
    val lightBorder = Color.White.copy(alpha = 0.55f)
    val darkBorder = Color.White.copy(alpha = 0.13f)
    val lightShadow = Color(0x141B3A2E)
    val darkShadow = Color(0x59000000)

    /** Kept light — the blur supplies the substance, tint only aids legibility. */
    val lightTint = Color.White.copy(alpha = 0.30f)
    val darkTint = Color.White.copy(alpha = 0.07f)

    /**
     * Base colour behind the aurora. Haze needs this: `backgroundColor` is a
     * required property on a haze effect — it composites tints against it, and
     * throws "backgroundColor not specified" at draw time if left unset.
     */
    fun base(dark: Boolean): Color = if (dark) Color(0xFF0B0F0D) else Color(0xFFF4F8F2)
}

/**
 * The app's standard surface: a genuine backdrop blur of whatever sits behind
 * it, plus a bright hairline edge and a soft shadow to lift it off the page.
 *
 * Falls back to a plain translucent fill when no [LocalHazeState] is present
 * (previews, tests) so nothing renders as a black box.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    dark: Boolean = false,
    shape: Shape = CardShape,
    strong: Boolean = false,
    blurRadius: Dp = 28.dp,
    contentPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val hazeState = LocalHazeState.current
    val border = if (dark) Glass.darkBorder else Glass.lightBorder
    val shadow = if (dark) Glass.darkShadow else Glass.lightShadow
    val tint = when {
        dark && strong -> Glass.darkTint.copy(alpha = 0.14f)
        dark -> Glass.darkTint
        strong -> Glass.lightTint.copy(alpha = 0.52f)
        else -> Glass.lightTint
    }

    val base = modifier
        .fillMaxWidth()
        .shadow(elevation = 16.dp, shape = shape, ambientColor = shadow, spotColor = shadow)
        .clip(shape)

    val glass = if (hazeState != null) {
        base.hazeEffect(state = hazeState) {
            // backgroundColor is mandatory — Haze throws without it.
            backgroundColor = Glass.base(dark)
            this.blurRadius = blurRadius
            noiseFactor = 0.04f
            tints = listOf(HazeTint(tint))
        }
    } else {
        val fallback = if (dark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.66f)
        base.drawBehind { drawRect(fallback) }
    }

    Box(glass.border(1.dp, border, shape)) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}
