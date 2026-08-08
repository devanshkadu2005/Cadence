package com.devansh.cadence.data

import androidx.room.Dao
import androidx.room.Query
import kotlinx.serialization.Serializable

/**
 * A complete, portable copy of one owner's data. This is what gets serialised to
 * JSON and stored in the user's Google Drive appDataFolder.
 */
@Serializable
data class DataSnapshot(
    val schemaVersion: Int = SCHEMA_VERSION,
    val profile: UserProfile? = null,
    val foods: List<FoodItem> = emptyList(),
    val mealTemplates: List<MealTemplate> = emptyList(),
    val mealTemplateItems: List<MealTemplateItem> = emptyList(),
    val mealLogs: List<MealLog> = emptyList(),
    val mealLogItems: List<MealLogItem> = emptyList(),
    val supplements: List<Supplement> = emptyList(),
    val supplementIntakes: List<SupplementIntake> = emptyList(),
    val workoutTemplates: List<WorkoutTemplate> = emptyList(),
    val workoutTemplateExercises: List<WorkoutTemplateExercise> = emptyList(),
    val sessions: List<WorkoutSession> = emptyList(),
    val exerciseLogs: List<ExerciseLog> = emptyList(),
    val setLogs: List<SetLog> = emptyList(),
    val expenses: List<ExpenseEntry> = emptyList(),
    val exportedAt: Long = 0L,
) {
    companion object {
        const val SCHEMA_VERSION = 2
    }
}

@Dao
interface MaintenanceDao {
    @Query("DELETE FROM meal_log_items WHERE mealLogId IN (SELECT id FROM meal_logs WHERE ownerId = :owner)")
    suspend fun clearMealLogItems(owner: String)

    @Query("DELETE FROM meal_logs WHERE ownerId = :owner")
    suspend fun clearMealLogs(owner: String)

    @Query("DELETE FROM meal_template_items WHERE templateId IN (SELECT id FROM meal_templates WHERE ownerId = :owner)")
    suspend fun clearMealTemplateItems(owner: String)

    @Query("DELETE FROM meal_templates WHERE ownerId = :owner")
    suspend fun clearMealTemplates(owner: String)

    @Query("DELETE FROM food_items WHERE ownerId = :owner")
    suspend fun clearFoods(owner: String)

    @Query("DELETE FROM supplement_intakes WHERE ownerId = :owner")
    suspend fun clearSupplementIntakes(owner: String)

    @Query("DELETE FROM supplements WHERE ownerId = :owner")
    suspend fun clearSupplements(owner: String)

    @Query("DELETE FROM set_logs WHERE exerciseLogId IN (SELECT id FROM exercise_logs WHERE sessionId IN (SELECT id FROM workout_sessions WHERE ownerId = :owner))")
    suspend fun clearSets(owner: String)

    @Query("DELETE FROM exercise_logs WHERE sessionId IN (SELECT id FROM workout_sessions WHERE ownerId = :owner)")
    suspend fun clearExerciseLogs(owner: String)

    @Query("DELETE FROM workout_sessions WHERE ownerId = :owner")
    suspend fun clearSessions(owner: String)

    @Query("DELETE FROM workout_template_exercises WHERE templateId IN (SELECT id FROM workout_templates WHERE ownerId = :owner)")
    suspend fun clearWorkoutTemplateExercises(owner: String)

    @Query("DELETE FROM workout_templates WHERE ownerId = :owner")
    suspend fun clearWorkoutTemplates(owner: String)

    @Query("DELETE FROM expense_entries WHERE ownerId = :owner")
    suspend fun clearExpenses(owner: String)
}

/** Wipes every row belonging to one owner, child tables first. */
suspend fun AppDatabase.clearOwnerData(owner: String) = with(maintenanceDao()) {
    clearMealLogItems(owner)
    clearMealLogs(owner)
    clearMealTemplateItems(owner)
    clearMealTemplates(owner)
    clearFoods(owner)
    clearSupplementIntakes(owner)
    clearSupplements(owner)
    clearSets(owner)
    clearExerciseLogs(owner)
    clearSessions(owner)
    clearWorkoutTemplateExercises(owner)
    clearWorkoutTemplates(owner)
    clearExpenses(owner)
}
