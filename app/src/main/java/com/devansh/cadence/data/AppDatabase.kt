package com.devansh.cadence.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfile::class,
        FoodItem::class,
        MealTemplate::class,
        MealTemplateItem::class,
        MealLog::class,
        MealLogItem::class,
        Supplement::class,
        SupplementIntake::class,
        WorkoutTemplate::class,
        WorkoutTemplateExercise::class,
        WorkoutSession::class,
        ExerciseLog::class,
        SetLog::class,
        ExpenseEntry::class,
        HomeWidgetConfig::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun foodDao(): FoodDao
    abstract fun mealDao(): MealDao
    abstract fun supplementDao(): SupplementDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun homeWidgetDao(): HomeWidgetDao
    abstract fun maintenanceDao(): MaintenanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "cadence.db",
            )
                // v1 was a single-user, fixed-preset schema that never shipped
                // beyond the owner's device; there is no data worth migrating.
                .fallbackToDestructiveMigration()
                .build()
                .also { INSTANCE = it }
        }
    }
}
