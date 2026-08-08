package com.devansh.cadence.data

import androidx.compose.runtime.Immutable
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Immutable
data class MealWithItems(val log: MealLog, val items: List<MealLogItem>)

@Immutable
data class TemplateWithItems(
    val template: MealTemplate,
    val items: List<MealTemplateItem>,
    val foods: List<FoodItem>,
)

@Immutable
data class ExerciseWithSets(val exercise: ExerciseLog, val sets: List<SetLog>)

@Immutable
data class WorkoutSessionUi(val session: WorkoutSession, val exercises: List<ExerciseWithSets>)

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profiles WHERE ownerId = :ownerId")
    fun profile(ownerId: String): Flow<UserProfile?>

    @Query("SELECT * FROM user_profiles WHERE ownerId = :ownerId")
    suspend fun profileOnce(ownerId: String): UserProfile?

    @Upsert
    suspend fun upsert(profile: UserProfile)

    @Query("SELECT * FROM user_profiles")
    suspend fun allOnce(): List<UserProfile>
}

@Dao
interface FoodDao {
    @Query("SELECT * FROM food_items WHERE ownerId = :ownerId ORDER BY name ASC")
    fun forOwner(ownerId: String): Flow<List<FoodItem>>

    @Query("SELECT * FROM food_items WHERE ownerId = :ownerId")
    suspend fun forOwnerOnce(ownerId: String): List<FoodItem>

    @Upsert
    suspend fun upsert(food: FoodItem): Long

    @Delete
    suspend fun delete(food: FoodItem)

    @Query("SELECT COUNT(*) FROM food_items WHERE ownerId = :ownerId")
    suspend fun count(ownerId: String): Int
}

@Dao
interface MealDao {
    @Query("SELECT * FROM meal_templates WHERE ownerId = :ownerId ORDER BY orderIndex ASC")
    fun templates(ownerId: String): Flow<List<MealTemplate>>

    @Query("SELECT * FROM meal_templates WHERE ownerId = :ownerId ORDER BY orderIndex ASC")
    suspend fun templatesOnce(ownerId: String): List<MealTemplate>

    @Query("SELECT * FROM meal_template_items")
    fun allTemplateItems(): Flow<List<MealTemplateItem>>

    @Query("SELECT * FROM meal_template_items WHERE templateId = :templateId")
    suspend fun templateItemsOnce(templateId: Long): List<MealTemplateItem>

    @Upsert
    suspend fun upsertTemplate(template: MealTemplate): Long

    @Delete
    suspend fun deleteTemplate(template: MealTemplate)

    @Upsert
    suspend fun upsertTemplateItem(item: MealTemplateItem): Long

    @Delete
    suspend fun deleteTemplateItem(item: MealTemplateItem)

    @Query("DELETE FROM meal_template_items WHERE templateId = :templateId")
    suspend fun clearTemplateItems(templateId: Long)

    // ---- logs ----

    @Query("SELECT * FROM meal_logs WHERE ownerId = :ownerId AND date = :date ORDER BY orderIndex ASC")
    fun logsForDate(ownerId: String, date: String): Flow<List<MealLog>>

    @Query("SELECT * FROM meal_logs WHERE ownerId = :ownerId")
    fun allLogs(ownerId: String): Flow<List<MealLog>>

    /** Distinct dates only — all the streak calculation actually needs. */
    @Query("SELECT DISTINCT date FROM meal_logs WHERE ownerId = :ownerId")
    fun mealDatesFor(ownerId: String): Flow<List<String>>

    @Query("SELECT * FROM meal_logs WHERE ownerId = :ownerId")
    suspend fun allLogsOnce(ownerId: String): List<MealLog>

    @Query("SELECT * FROM meal_log_items")
    fun allLogItems(): Flow<List<MealLogItem>>

    /**
     * Date-scoped variant. The dashboard only ever needs today's rows, and
     * streaming every item in the table re-emits the whole list on any write.
     */
    @Query(
        "SELECT * FROM meal_log_items WHERE mealLogId IN " +
            "(SELECT id FROM meal_logs WHERE ownerId = :ownerId AND date = :date)",
    )
    fun logItemsForDate(ownerId: String, date: String): Flow<List<MealLogItem>>

    @Query("SELECT * FROM meal_log_items")
    suspend fun allLogItemsOnce(): List<MealLogItem>

    @Query("SELECT * FROM meal_logs WHERE ownerId = :ownerId AND date = :date AND templateId = :templateId LIMIT 1")
    suspend fun findLog(ownerId: String, date: String, templateId: Long?): MealLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: MealLog): Long

    @Update
    suspend fun updateLog(log: MealLog)

    @Delete
    suspend fun deleteLog(log: MealLog)

    @Insert
    suspend fun insertLogItem(item: MealLogItem): Long

    @Query("DELETE FROM meal_log_items WHERE mealLogId = :mealLogId")
    suspend fun clearLogItems(mealLogId: Long)
}

@Dao
interface SupplementDao {
    @Query("SELECT * FROM supplements WHERE ownerId = :ownerId AND isActive = 1 ORDER BY orderIndex ASC")
    fun active(ownerId: String): Flow<List<Supplement>>

    @Query("SELECT * FROM supplements WHERE ownerId = :ownerId ORDER BY orderIndex ASC")
    fun all(ownerId: String): Flow<List<Supplement>>

    @Query("SELECT * FROM supplements WHERE ownerId = :ownerId")
    suspend fun allOnce(ownerId: String): List<Supplement>

    @Upsert
    suspend fun upsert(supplement: Supplement): Long

    @Delete
    suspend fun delete(supplement: Supplement)

    @Query("SELECT COUNT(*) FROM supplements WHERE ownerId = :ownerId")
    suspend fun count(ownerId: String): Int

    @Query("SELECT * FROM supplement_intakes WHERE ownerId = :ownerId AND date = :date")
    fun intakesForDate(ownerId: String, date: String): Flow<List<SupplementIntake>>

    @Query("SELECT * FROM supplement_intakes WHERE ownerId = :ownerId")
    fun allIntakes(ownerId: String): Flow<List<SupplementIntake>>

    @Query("SELECT * FROM supplement_intakes WHERE ownerId = :ownerId")
    suspend fun allIntakesOnce(ownerId: String): List<SupplementIntake>

    @Query("SELECT * FROM supplement_intakes WHERE ownerId = :ownerId AND date = :date AND supplementId = :supplementId LIMIT 1")
    suspend fun findIntake(ownerId: String, date: String, supplementId: Long): SupplementIntake?

    @Upsert
    suspend fun upsertIntake(intake: SupplementIntake)
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_templates WHERE ownerId = :ownerId ORDER BY orderIndex ASC")
    fun templates(ownerId: String): Flow<List<WorkoutTemplate>>

    @Query("SELECT * FROM workout_templates WHERE ownerId = :ownerId")
    suspend fun templatesOnce(ownerId: String): List<WorkoutTemplate>

    @Upsert
    suspend fun upsertTemplate(template: WorkoutTemplate): Long

    @Delete
    suspend fun deleteTemplate(template: WorkoutTemplate)

    @Query("SELECT COUNT(*) FROM workout_templates WHERE ownerId = :ownerId")
    suspend fun countTemplates(ownerId: String): Int

    @Query("SELECT * FROM workout_template_exercises WHERE templateId = :templateId ORDER BY orderIndex ASC")
    fun templateExercises(templateId: Long): Flow<List<WorkoutTemplateExercise>>

    @Query("SELECT * FROM workout_template_exercises WHERE templateId = :templateId ORDER BY orderIndex ASC")
    suspend fun templateExercisesOnce(templateId: Long): List<WorkoutTemplateExercise>

    @Query("SELECT * FROM workout_template_exercises")
    fun allTemplateExercises(): Flow<List<WorkoutTemplateExercise>>

    @Query("SELECT * FROM workout_template_exercises")
    suspend fun allTemplateExercisesOnce(): List<WorkoutTemplateExercise>

    @Upsert
    suspend fun upsertTemplateExercise(exercise: WorkoutTemplateExercise): Long

    @Delete
    suspend fun deleteTemplateExercise(exercise: WorkoutTemplateExercise)

    // ---- sessions ----

    @Query("SELECT * FROM workout_sessions WHERE ownerId = :ownerId AND date = :date AND status = 'DRAFT' LIMIT 1")
    fun draftForDate(ownerId: String, date: String): Flow<WorkoutSession?>

    @Query("SELECT * FROM workout_sessions WHERE ownerId = :ownerId AND status = 'SAVED'")
    fun savedSessions(ownerId: String): Flow<List<WorkoutSession>>

    @Query("SELECT * FROM workout_sessions WHERE ownerId = :ownerId")
    suspend fun allSessionsOnce(ownerId: String): List<WorkoutSession>

    @Insert
    suspend fun insertSession(session: WorkoutSession): Long

    @Update
    suspend fun updateSession(session: WorkoutSession)

    @Delete
    suspend fun deleteSession(session: WorkoutSession)

    @Insert
    suspend fun insertExercise(exercise: ExerciseLog): Long

    @Delete
    suspend fun deleteExercise(exercise: ExerciseLog)

    @Query("SELECT * FROM exercise_logs WHERE sessionId = :sessionId ORDER BY orderIndex ASC")
    fun exercisesForSession(sessionId: Long): Flow<List<ExerciseLog>>

    @Query("SELECT * FROM exercise_logs")
    fun allExercises(): Flow<List<ExerciseLog>>

    @Query("SELECT * FROM exercise_logs")
    suspend fun allExercisesOnce(): List<ExerciseLog>

    @Query("SELECT * FROM set_logs WHERE exerciseLogId IN (SELECT id FROM exercise_logs WHERE sessionId = :sessionId)")
    fun setsForSession(sessionId: Long): Flow<List<SetLog>>

    @Query("SELECT * FROM set_logs")
    fun allSets(): Flow<List<SetLog>>

    @Query(
        "SELECT * FROM exercise_logs WHERE sessionId IN " +
            "(SELECT id FROM workout_sessions WHERE ownerId = :ownerId AND date = :date)",
    )
    fun exercisesForOwnerDate(ownerId: String, date: String): Flow<List<ExerciseLog>>

    @Query(
        "SELECT * FROM set_logs WHERE exerciseLogId IN " +
            "(SELECT id FROM exercise_logs WHERE sessionId IN " +
            "(SELECT id FROM workout_sessions WHERE ownerId = :ownerId AND date = :date))",
    )
    fun setsForOwnerDate(ownerId: String, date: String): Flow<List<SetLog>>

    /** Just the dates that have a saved session — enough for streaks and the week chart. */
    @Query("SELECT date FROM workout_sessions WHERE ownerId = :ownerId AND status = 'SAVED'")
    fun savedSessionDates(ownerId: String): Flow<List<String>>

    @Query("SELECT * FROM set_logs")
    suspend fun allSetsOnce(): List<SetLog>

    @Insert
    suspend fun insertSet(set: SetLog): Long

    @Update
    suspend fun updateSet(set: SetLog)

    @Delete
    suspend fun deleteSet(set: SetLog)

    @Query("SELECT * FROM set_logs WHERE exerciseLogId = :exerciseLogId AND setNumber = :setNumber LIMIT 1")
    suspend fun findSet(exerciseLogId: Long, setNumber: Int): SetLog?
}

@Dao
interface HomeWidgetDao {
    @Query("SELECT * FROM home_widgets WHERE ownerId = :ownerId ORDER BY orderIndex ASC")
    fun forOwner(ownerId: String): Flow<List<HomeWidgetConfig>>

    @Query("SELECT * FROM home_widgets WHERE ownerId = :ownerId ORDER BY orderIndex ASC")
    suspend fun forOwnerOnce(ownerId: String): List<HomeWidgetConfig>

    @Query("SELECT COUNT(*) FROM home_widgets WHERE ownerId = :ownerId")
    suspend fun count(ownerId: String): Int

    @Upsert
    suspend fun upsert(config: HomeWidgetConfig)

    @Upsert
    suspend fun upsertAll(configs: List<HomeWidgetConfig>)

    @Query("DELETE FROM home_widgets WHERE ownerId = :ownerId")
    suspend fun clear(ownerId: String)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expense_entries WHERE ownerId = :ownerId AND date = :date ORDER BY id DESC")
    fun forDate(ownerId: String, date: String): Flow<List<ExpenseEntry>>

    @Query("SELECT * FROM expense_entries WHERE ownerId = :ownerId AND date LIKE :monthPrefix || '%'")
    fun forMonth(ownerId: String, monthPrefix: String): Flow<List<ExpenseEntry>>

    @Query("SELECT * FROM expense_entries WHERE ownerId = :ownerId ORDER BY date DESC, id DESC")
    fun all(ownerId: String): Flow<List<ExpenseEntry>>

    @Query("SELECT * FROM expense_entries WHERE ownerId = :ownerId")
    suspend fun allOnce(ownerId: String): List<ExpenseEntry>

    @Insert
    suspend fun insert(entry: ExpenseEntry): Long

    @Delete
    suspend fun delete(entry: ExpenseEntry)
}
