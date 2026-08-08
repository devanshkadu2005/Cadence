package com.devansh.cadence.domain

import androidx.compose.runtime.Immutable

@Immutable
data class Macros(
    val calories: Int = 0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
) {
    operator fun plus(other: Macros) = Macros(
        calories + other.calories,
        proteinG + other.proteinG,
        carbsG + other.carbsG,
        fatG + other.fatG,
    )
}

/** A single quantity of a food, carrying its own per-unit nutrition. */
data class MacroContribution(
    val quantity: Double,
    val kcalPerUnit: Double,
    val proteinPerUnit: Double,
    val carbsPerUnit: Double,
    val fatPerUnit: Double,
)

object MacroCalculator {
    fun total(contributions: List<MacroContribution>): Macros {
        var kcal = 0.0
        var protein = 0.0
        var carbs = 0.0
        var fat = 0.0
        contributions.forEach {
            kcal += it.quantity * it.kcalPerUnit
            protein += it.quantity * it.proteinPerUnit
            carbs += it.quantity * it.carbsPerUnit
            fat += it.quantity * it.fatPerUnit
        }
        return Macros(kcal.toInt(), protein, carbs, fat)
    }
}
