package com.devansh.cadence.domain

/** Seed food definition: per-unit macros so any quantity scales correctly. */
data class SeedFood(
    val name: String,
    val unitLabel: String,
    val kcalPerUnit: Double,
    val proteinPerUnit: Double,
    val carbsPerUnit: Double,
    val fatPerUnit: Double,
    val defaultQuantity: Double,
)

data class SeedSupplement(val name: String, val dose: String)

/**
 * First-run starter content. Written to the database as normal editable rows —
 * users can change every value, and new users can delete all of it.
 */
object DefaultSeed {

    /**
     * Per-unit values chosen so the default bowl lands on the owner's known
     * baseline: ~755 kcal, ~37.4 g protein, ~123 g carbs, ~19.1 g fat.
     */
    val foods = listOf(
        SeedFood("Yoga Bar Protein Oats", "g", 3.88, 0.271, 0.576, 0.087, defaultQuantity = 100.0),
        SeedFood("Amul Taaza Milk", "ml", 0.60, 0.032, 0.047, 0.033, defaultQuantity = 200.0),
        SeedFood("Banana", "unit", 105.0, 1.3, 27.0, 0.4, defaultQuantity = 2.0),
        SeedFood("Flaxseed Powder", "tbsp", 37.0, 1.3, 2.0, 3.0, defaultQuantity = 1.0),
    )

    /** Three identical meals a day, matching the original routine. */
    val mealNames = listOf("Meal 1", "Meal 2", "Meal 3")

    val supplements = listOf(
        SeedSupplement("MB-Vite", "1 tablet"),
        SeedSupplement("Creatine Monohydrate", "3 g"),
        SeedSupplement("Pre-workout", "1 scoop"),
    )
}
