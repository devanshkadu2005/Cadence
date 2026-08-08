package com.devansh.cadence.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.devansh.cadence.domain.MuscleGroup

/**
 * Front/back body diagram shading the muscles trained.
 *
 * Muscles are drawn as tapered quadrilaterals and rotated ellipses rather than
 * axis-aligned rectangles — thighs narrow toward the knee, forearms taper to the
 * wrist, deltoids and glutes are rounded. All coordinates are normalised 0..1 so
 * the figure scales to any size.
 *
 * [intensity] maps a muscle to 0..1 (e.g. share of the session's set volume);
 * anything absent renders as inactive. Pass an empty map with [worked] to get
 * simple on/off shading.
 */
@Composable
fun MuscleMap(
    worked: Set<MuscleGroup>,
    modifier: Modifier = Modifier,
    intensity: Map<MuscleGroup, Float> = emptyMap(),
    animate: Boolean = true,
) {
    val accent = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f)
    val body = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.09f)

    var appeared by remember { mutableStateOf(!animate) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = LinearEasing),
        label = "muscle-fill",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        listOf("Front" to FRONT, "Back" to BACK).forEach { (label, regions) ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.44f),
                ) {
                    drawFigure(regions, worked, intensity, accent, idle, body, progress)
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Shape primitives
// ---------------------------------------------------------------------------

private sealed interface Shape {
    /** Quadrilateral with independent top/bottom widths — limbs that taper. */
    data class Taper(
        val topX: Float,
        val topY: Float,
        val topW: Float,
        val bottomX: Float,
        val bottomY: Float,
        val bottomW: Float,
    ) : Shape

    /** Rotated ellipse — deltoids, pecs, glutes, calves. */
    data class Blob(
        val cx: Float,
        val cy: Float,
        val rx: Float,
        val ry: Float,
        val rotationDeg: Float = 0f,
    ) : Shape

    /** Free polygon for irregular groups like lats and traps. */
    data class Poly(val points: List<Pair<Float, Float>>) : Shape
}

private data class Region(
    val group: MuscleGroup?,
    val shape: Shape,
    /** Mirror across the vertical centre line — paired muscles. */
    val mirrored: Boolean = false,
)

private fun DrawScope.drawFigure(
    regions: List<Region>,
    worked: Set<MuscleGroup>,
    intensity: Map<MuscleGroup, Float>,
    accent: Color,
    idle: Color,
    bodyColor: Color,
    progress: Float,
) {
    regions.forEach { region ->
        val group = region.group
        val color = when {
            group == null -> bodyColor
            group in worked -> {
                val strength = intensity[group]?.coerceIn(0f, 1f) ?: 1f
                // Ramp from a light tint to full accent so heavy volume reads darker.
                lerp(accent.copy(alpha = 0.35f), accent, strength)
                    .copy(alpha = (0.35f + 0.6f * strength) * progress)
            }
            else -> idle
        }
        drawShape(region.shape, color)
        if (region.mirrored) drawShape(region.shape.mirror(), color)
    }
}

private fun Shape.mirror(): Shape = when (this) {
    is Shape.Taper -> copy(topX = 1f - topX, bottomX = 1f - bottomX)
    is Shape.Blob -> copy(cx = 1f - cx, rotationDeg = -rotationDeg)
    is Shape.Poly -> Shape.Poly(points.map { (1f - it.first) to it.second })
}

private fun DrawScope.drawShape(shape: Shape, color: Color) {
    when (shape) {
        is Shape.Taper -> {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo((shape.topX - shape.topW / 2) * w, shape.topY * h)
                lineTo((shape.topX + shape.topW / 2) * w, shape.topY * h)
                lineTo((shape.bottomX + shape.bottomW / 2) * w, shape.bottomY * h)
                lineTo((shape.bottomX - shape.bottomW / 2) * w, shape.bottomY * h)
                close()
            }
            drawPath(path, color)
        }

        is Shape.Blob -> {
            val w = size.width
            val h = size.height
            rotate(shape.rotationDeg, Offset(shape.cx * w, shape.cy * h)) {
                drawOval(
                    color = color,
                    topLeft = Offset((shape.cx - shape.rx) * w, (shape.cy - shape.ry) * h),
                    size = Size(shape.rx * 2 * w, shape.ry * 2 * h),
                )
            }
        }

        is Shape.Poly -> {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                shape.points.forEachIndexed { index, (x, y) ->
                    if (index == 0) moveTo(x * w, y * h) else lineTo(x * w, y * h)
                }
                close()
            }
            drawPath(path, color)
        }
    }
}

// ---------------------------------------------------------------------------
// Front view. Structural parts (head, neck, hands, feet) carry a null group.
// ---------------------------------------------------------------------------

private val FRONT = listOf(
    // Structure
    Region(null, Shape.Blob(0.50f, 0.055f, 0.085f, 0.048f)),                       // head
    Region(null, Shape.Taper(0.50f, 0.098f, 0.09f, 0.50f, 0.125f, 0.13f)),         // neck
    Region(null, Shape.Taper(0.50f, 0.365f, 0.28f, 0.50f, 0.455f, 0.30f)),         // pelvis
    Region(null, Shape.Blob(0.30f, 0.485f, 0.035f, 0.022f)),                       // hand
    Region(null, Shape.Blob(0.415f, 0.945f, 0.045f, 0.025f), mirrored = true),     // foot

    // Shoulders
    Region(MuscleGroup.TRAPS, Shape.Poly(
        listOf(0.44f to 0.115f, 0.56f to 0.115f, 0.68f to 0.165f, 0.32f to 0.165f),
    )),
    Region(MuscleGroup.SIDE_DELTS, Shape.Blob(0.285f, 0.175f, 0.062f, 0.045f, -18f), mirrored = true),
    Region(MuscleGroup.FRONT_DELTS, Shape.Blob(0.345f, 0.185f, 0.052f, 0.040f, -12f), mirrored = true),

    // Chest — angled inward toward the sternum
    Region(MuscleGroup.CHEST, Shape.Poly(
        listOf(0.385f to 0.175f, 0.492f to 0.195f, 0.492f to 0.265f, 0.375f to 0.245f),
    ), mirrored = true),

    // Arms
    Region(MuscleGroup.BICEPS, Shape.Blob(0.295f, 0.265f, 0.040f, 0.055f, -6f), mirrored = true),
    Region(MuscleGroup.FOREARMS, Shape.Taper(0.297f, 0.325f, 0.070f, 0.302f, 0.455f, 0.042f), mirrored = true),

    // Core
    Region(MuscleGroup.ABS, Shape.Taper(0.50f, 0.265f, 0.155f, 0.50f, 0.375f, 0.125f)),

    // Legs
    Region(MuscleGroup.QUADS, Shape.Taper(0.415f, 0.455f, 0.150f, 0.428f, 0.660f, 0.092f), mirrored = true),
    Region(MuscleGroup.CALVES, Shape.Blob(0.425f, 0.775f, 0.050f, 0.085f, 2f), mirrored = true),
)

// ---------------------------------------------------------------------------
// Back view
// ---------------------------------------------------------------------------

private val BACK = listOf(
    Region(null, Shape.Blob(0.50f, 0.055f, 0.085f, 0.048f)),
    Region(null, Shape.Taper(0.50f, 0.098f, 0.09f, 0.50f, 0.125f, 0.13f)),
    Region(null, Shape.Blob(0.30f, 0.485f, 0.035f, 0.022f)),
    Region(null, Shape.Blob(0.415f, 0.945f, 0.045f, 0.025f), mirrored = true),

    // Upper back — traps form the classic diamond
    Region(MuscleGroup.TRAPS, Shape.Poly(
        listOf(0.50f to 0.108f, 0.68f to 0.170f, 0.50f to 0.300f, 0.32f to 0.170f),
    )),
    Region(MuscleGroup.REAR_DELTS, Shape.Blob(0.295f, 0.180f, 0.060f, 0.044f, -16f), mirrored = true),

    // Lats — wide at the armpit, tapering into the waist
    Region(MuscleGroup.LATS, Shape.Poly(
        listOf(0.335f to 0.195f, 0.478f to 0.255f, 0.478f to 0.355f, 0.395f to 0.330f, 0.352f to 0.265f),
    ), mirrored = true),

    Region(MuscleGroup.TRICEPS, Shape.Blob(0.292f, 0.268f, 0.040f, 0.058f, -6f), mirrored = true),
    Region(MuscleGroup.FOREARMS, Shape.Taper(0.297f, 0.330f, 0.070f, 0.302f, 0.455f, 0.042f), mirrored = true),

    Region(MuscleGroup.LOWER_BACK, Shape.Taper(0.50f, 0.330f, 0.170f, 0.50f, 0.420f, 0.210f)),
    Region(MuscleGroup.GLUTES, Shape.Blob(0.428f, 0.470f, 0.078f, 0.052f, 6f), mirrored = true),
    Region(MuscleGroup.HAMSTRINGS, Shape.Taper(0.420f, 0.515f, 0.145f, 0.430f, 0.690f, 0.095f), mirrored = true),
    Region(MuscleGroup.CALVES, Shape.Blob(0.427f, 0.780f, 0.052f, 0.088f, 2f), mirrored = true),
)
