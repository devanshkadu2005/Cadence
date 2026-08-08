package com.devansh.cadence.domain

/**
 * Muscle groups used both for tagging exercises and for shading the body map
 * shown against each session in History.
 */
enum class MuscleGroup(val label: String) {
    CHEST("Chest"),
    FRONT_DELTS("Front delts"),
    SIDE_DELTS("Side delts"),
    REAR_DELTS("Rear delts"),
    TRAPS("Traps"),
    LATS("Lats"),
    LOWER_BACK("Lower back"),
    BICEPS("Biceps"),
    TRICEPS("Triceps"),
    FOREARMS("Forearms"),
    ABS("Abs"),
    GLUTES("Glutes"),
    QUADS("Quads"),
    HAMSTRINGS("Hamstrings"),
    CALVES("Calves"),
    ;

    companion object {
        fun decode(csv: String): Set<MuscleGroup> = csv.split(',')
            .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
            .toSet()

        fun encode(groups: Collection<MuscleGroup>): String = groups.joinToString(",") { it.name }
    }
}

/** A seed exercise definition used when creating the starter splits. */
data class SeedExercise(
    val name: String,
    val defaultSets: Int,
    val muscles: List<MuscleGroup>,
)

data class SeedSplit(
    val name: String,
    val exercises: List<SeedExercise>,
)

/**
 * The owner's original routine, seeded on first run as ordinary editable rows.
 * Nothing here is special-cased at runtime — users can rename, reorder, delete,
 * or replace any of it from Settings.
 */
object DefaultSplits {
    val PULL = SeedSplit(
        name = "Pull",
        exercises = listOf(
            SeedExercise("Barbell Bent Over Rows", 4, listOf(MuscleGroup.LATS, MuscleGroup.REAR_DELTS, MuscleGroup.BICEPS, MuscleGroup.LOWER_BACK)),
            SeedExercise("Seated Vertical Grip Rows", 3, listOf(MuscleGroup.LATS, MuscleGroup.REAR_DELTS, MuscleGroup.BICEPS)),
            SeedExercise("Seated Reverse Fly", 3, listOf(MuscleGroup.REAR_DELTS, MuscleGroup.TRAPS)),
            SeedExercise("Dumbell Shrugs", 3, listOf(MuscleGroup.TRAPS)),
            SeedExercise("Preacher Barbell Bicep Curls", 3, listOf(MuscleGroup.BICEPS)),
            SeedExercise("Standard Dumbell Hammer Curls", 3, listOf(MuscleGroup.BICEPS, MuscleGroup.FOREARMS)),
            SeedExercise("Seated Barbell Forearm Curls", 3, listOf(MuscleGroup.FOREARMS)),
            SeedExercise("Pull Ups", 2, listOf(MuscleGroup.LATS, MuscleGroup.BICEPS)),
        ),
    )

    val LEG = SeedSplit(
        name = "Leg",
        exercises = listOf(
            SeedExercise("Barbell Squats", 4, listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES, MuscleGroup.LOWER_BACK)),
            SeedExercise("Barbell RDLs", 3, listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.LOWER_BACK)),
            SeedExercise("Leg Press Machine", 3, listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES)),
            SeedExercise("Seated Leg Extension", 3, listOf(MuscleGroup.QUADS)),
            SeedExercise("Seated Hamstring Curls", 3, listOf(MuscleGroup.HAMSTRINGS)),
            SeedExercise("Seated Calf Raises", 3, listOf(MuscleGroup.CALVES)),
        ),
    )

    val PUSH = SeedSplit(
        name = "Push",
        exercises = listOf(
            SeedExercise("Incline Dumbell Chest Press", 3, listOf(MuscleGroup.CHEST, MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS)),
            SeedExercise("Seated Flat Chest Press Machine", 3, listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS)),
            SeedExercise("Seated Dumbell Shoulder Press", 3, listOf(MuscleGroup.FRONT_DELTS, MuscleGroup.SIDE_DELTS, MuscleGroup.TRICEPS)),
            SeedExercise("Dumbell Lateral Raises", 3, listOf(MuscleGroup.SIDE_DELTS)),
            SeedExercise("Single Hand Cable Push Down", 3, listOf(MuscleGroup.TRICEPS)),
            SeedExercise("Barbell Skull Crushers", 3, listOf(MuscleGroup.TRICEPS)),
            SeedExercise("Seated Chest Fly", 3, listOf(MuscleGroup.CHEST)),
            SeedExercise("Dips", 3, listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS)),
        ),
    )

    val AB_CRUNCHES = SeedExercise("Ab Crunches", 3, listOf(MuscleGroup.ABS))

    val all = listOf(PULL, LEG, PUSH)
}
