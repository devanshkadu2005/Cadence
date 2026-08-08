package com.devansh.cadence.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val CadenceShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

/** Card radius used across the app — large and soft. */
val CardShape = RoundedCornerShape(28.dp)
val InnerShape = RoundedCornerShape(18.dp)
val PillShape = RoundedCornerShape(999.dp)
