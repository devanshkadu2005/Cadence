package com.devansh.cadence.data

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Every user-owned row carries an [ownerId]. For a signed-out user this is
 * [LOCAL_OWNER_ID]; after Google sign-in it becomes the account's stable id, so
 * multiple people can use the same install and each sees only their own data.
 */
const val LOCAL_OWNER_ID = "local"

@Immutable
@Serializable
@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val ownerId: String,
    val displayName: String,
    val email: String? = null,
    val photoPath: String? = null,
    val lastSyncedAt: Long? = null,
)

// ---------------------------------------------------------------------------
// Food & meals — fully user-defined, no hardcoded presets in the schema.
// ---------------------------------------------------------------------------

/** A reusable ingredient with per-unit nutrition, e.g. "Oats", unit "g". */
@Immutable
@Serializable
@Entity(tableName = "food_items", indices = [Index("ownerId")])
data class FoodItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    val name: String,
    val unitLabel: String, // "g", "ml", "tbsp", "unit"
    val kcalPerUnit: Double,
    val proteinPerUnit: Double,
    val carbsPerUnit: Double,
    val fatPerUnit: Double,
)

/** A named meal the user can log, e.g. "Protein Oats Bowl". */
@Immutable
@Serializable
@Entity(tableName = "meal_templates", indices = [Index("ownerId")])
data class MealTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    val name: String,
    val orderIndex: Int,
)

@Immutable
@Serializable
@Entity(
    tableName = "meal_template_items",
    foreignKeys = [
        ForeignKey(MealTemplate::class, ["id"], ["templateId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(FoodItem::class, ["id"], ["foodItemId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("templateId"), Index("foodItemId")],
)
data class MealTemplateItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    val foodItemId: Long,
    val quantity: Double,
)

/** An actually-eaten meal on a given date. */
@Immutable
@Serializable
@Entity(
    tableName = "meal_logs",
    indices = [Index(value = ["ownerId", "date", "templateId"], unique = true)],
)
data class MealLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    val date: String, // yyyy-MM-dd
    val templateId: Long?,
    val name: String,
    val orderIndex: Int,
)

/**
 * Per-unit nutrition is snapshotted onto the logged item, so editing a food
 * definition later never silently rewrites past history.
 */
@Immutable
@Serializable
@Entity(
    tableName = "meal_log_items",
    foreignKeys = [ForeignKey(MealLog::class, ["id"], ["mealLogId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("mealLogId")],
)
data class MealLogItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mealLogId: Long,
    val foodName: String,
    val unitLabel: String,
    val quantity: Double,
    val kcalPerUnit: Double,
    val proteinPerUnit: Double,
    val carbsPerUnit: Double,
    val fatPerUnit: Double,
)

// ---------------------------------------------------------------------------
// Supplements — arbitrary list per user, not three fixed booleans.
// ---------------------------------------------------------------------------

@Immutable
@Serializable
@Entity(tableName = "supplements", indices = [Index("ownerId")])
data class Supplement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    val name: String,
    val dose: String,
    val orderIndex: Int,
    val isActive: Boolean = true,
)

@Immutable
@Serializable
@Entity(
    tableName = "supplement_intakes",
    foreignKeys = [ForeignKey(Supplement::class, ["id"], ["supplementId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["ownerId", "date", "supplementId"], unique = true), Index("supplementId")],
)
data class SupplementIntake(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    val date: String,
    val supplementId: Long,
    val taken: Boolean,
)

// ---------------------------------------------------------------------------
// Workouts
// ---------------------------------------------------------------------------

/** A user-defined split, e.g. "Pull". */
@Immutable
@Serializable
@Entity(tableName = "workout_templates", indices = [Index("ownerId")])
data class WorkoutTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    val name: String,
    val orderIndex: Int,
)

@Immutable
@Serializable
@Entity(
    tableName = "workout_template_exercises",
    foreignKeys = [ForeignKey(WorkoutTemplate::class, ["id"], ["templateId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("templateId")],
)
data class WorkoutTemplateExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    val exerciseName: String,
    val defaultSets: Int,
    val orderIndex: Int,
    /** Comma-separated [com.devansh.cadence.domain.MuscleGroup] names. */
    val muscleGroups: String,
)

const val SESSION_DRAFT = "DRAFT"
const val SESSION_SAVED = "SAVED"

/**
 * A session starts as [SESSION_DRAFT] and only becomes [SESSION_SAVED] when the
 * user explicitly saves it. History shows saved sessions only, so an accidental
 * start can be discarded without polluting the record.
 */
@Immutable
@Serializable
@Entity(tableName = "workout_sessions", indices = [Index(value = ["ownerId", "date"])])
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    val date: String,
    val templateId: Long?,
    val name: String,
    val status: String = SESSION_DRAFT,
)

@Immutable
@Serializable
@Entity(
    tableName = "exercise_logs",
    foreignKeys = [ForeignKey(WorkoutSession::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId")],
)
data class ExerciseLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseName: String,
    val orderIndex: Int,
    val defaultSets: Int,
    val muscleGroups: String,
)

@Immutable
@Serializable
@Entity(
    tableName = "set_logs",
    foreignKeys = [ForeignKey(ExerciseLog::class, ["id"], ["exerciseLogId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("exerciseLogId")],
)
data class SetLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseLogId: Long,
    val setNumber: Int,
    val reps: Int,
    val weightKg: Double,
)

// ---------------------------------------------------------------------------
// Budget
// ---------------------------------------------------------------------------

@Immutable
@Serializable
@Entity(tableName = "expense_entries", indices = [Index(value = ["ownerId", "date"])])
data class ExpenseEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    val date: String,
    val description: String,
    val amount: Double,
)

// ---------------------------------------------------------------------------
// Home dashboard layout
// ---------------------------------------------------------------------------

/**
 * One card on the customisable home screen. Order, visibility and width are all
 * user-controlled, so the layout is data rather than hardcoded composition.
 */
@Immutable
@Serializable
@Entity(
    tableName = "home_widgets",
    indices = [Index(value = ["ownerId", "widgetType"], unique = true)],
)
data class HomeWidgetConfig(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    /** Name of a [com.devansh.cadence.domain.HomeWidgetType]. */
    val widgetType: String,
    val orderIndex: Int,
    val isVisible: Boolean = true,
    val spanFull: Boolean = true,
)
