package com.devansh.cadence.domain

/**
 * The catalogue of cards available on the home dashboard. Adding a widget means
 * adding a case here plus a branch in the home screen's renderer — the stored
 * layout references these by name.
 */
enum class HomeWidgetType(
    val label: String,
    val description: String,
    val defaultFullSpan: Boolean,
    val canBeHalf: Boolean,
) {
    CALORIE_RING("Calories", "Ring showing intake against your target", true, false),
    MACRO_BARS("Macros", "Protein, carbs and fat against target", true, false),
    TODAY_WORKOUT("Today's workout", "Current split and sets logged", true, false),
    MUSCLE_RECOVERY("Muscle map", "What you've trained recently", true, false),
    WEEKLY_ACTIVITY("Weekly activity", "Sessions across the last 7 days", true, false),
    SUPPLEMENTS("Supplements", "Tick off today's supplements", false, true),
    BUDGET_TODAY("Spending", "Today and this month", false, true),
    STREAK("Streak", "Consecutive days logged", false, true),
    QUICK_ACTIONS("Quick actions", "Shortcuts to log things fast", true, false),
    ;

    companion object {
        fun fromName(name: String): HomeWidgetType? = entries.firstOrNull { it.name == name }

        /** Layout a new user starts with, in order. */
        val defaultLayout = listOf(
            CALORIE_RING,
            TODAY_WORKOUT,
            QUICK_ACTIONS,
            MACRO_BARS,
            SUPPLEMENTS,
            BUDGET_TODAY,
            MUSCLE_RECOVERY,
            WEEKLY_ACTIVITY,
            STREAK,
        )
    }
}
