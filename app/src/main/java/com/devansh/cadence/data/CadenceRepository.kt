package com.devansh.cadence.data

import androidx.compose.runtime.Immutable
import androidx.room.withTransaction
import com.devansh.cadence.domain.DefaultSeed
import com.devansh.cadence.domain.DefaultSplits
import com.devansh.cadence.domain.MacroContribution
import com.devansh.cadence.domain.MacroCalculator
import com.devansh.cadence.domain.Macros
import com.devansh.cadence.domain.MuscleGroup
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@Immutable
data class DayRecord(
    val date: String,
    val meals: List<MealWithItems>,
    val supplementsTaken: List<String>,
    val session: WorkoutSession?,
    val exercises: List<ExerciseWithSets>,
    val expenses: List<ExpenseEntry>,
) {
    val macros: Macros
        get() = meals.fold(Macros()) { acc, meal -> acc + meal.items.toMacros() }

    val muscleGroups: Set<MuscleGroup>
        get() = exercises
            .filter { it.sets.isNotEmpty() }
            .flatMap { MuscleGroup.decode(it.exercise.muscleGroups) }
            .toSet()

    val totalSpent: Double get() = expenses.sumOf { it.amount }
}

fun List<MealLogItem>.toMacros(): Macros = MacroCalculator.total(
    map { MacroContribution(it.quantity, it.kcalPerUnit, it.proteinPerUnit, it.carbsPerUnit, it.fatPerUnit) },
)

/** Everything the home dashboard renders, assembled in one pass. */
@Immutable
data class HomeData(
    val eaten: Macros = Macros(),
    val target: Macros = Macros(),
    val mealsLogged: Int = 0,
    val mealsPlanned: Int = 0,
    val supplements: List<Supplement> = emptyList(),
    val supplementsTaken: Set<Long> = emptySet(),
    val todaySession: WorkoutSession? = null,
    val todaySetCount: Int = 0,
    val isDraft: Boolean = false,
    val muscleIntensity: Map<MuscleGroup, Float> = emptyMap(),
    val weeklySessions: List<Pair<String, Int>> = emptyList(),
    val spentToday: Double = 0.0,
    val spentThisMonth: Double = 0.0,
    val streakDays: Int = 0,
)

private fun last7Days(today: String): List<String> = runCatching {
    val end = java.time.LocalDate.parse(today)
    (6 downTo 0).map { end.minusDays(it.toLong()).toString() }
}.getOrDefault(emptyList())

/** Consecutive days ending today with any logged activity. */
private fun computeStreak(today: String, activeDates: Set<String>): Int = runCatching {
    var day = java.time.LocalDate.parse(today)
    // Today not being logged yet shouldn't zero an otherwise live streak.
    if (day.toString() !in activeDates) day = day.minusDays(1)
    var count = 0
    while (day.toString() in activeDates) {
        count++
        day = day.minusDays(1)
    }
    count
}.getOrDefault(0)

@OptIn(ExperimentalCoroutinesApi::class)
class CadenceRepository(
    private val db: AppDatabase,
    private val session: SessionManager,
) {
    private val profileDao = db.profileDao()
    private val foodDao = db.foodDao()
    private val mealDao = db.mealDao()
    private val supplementDao = db.supplementDao()
    private val workoutDao = db.workoutDao()
    private val expenseDao = db.expenseDao()
    private val homeWidgetDao = db.homeWidgetDao()

    private val ownerId get() = session.ownerId.value

    private fun <T> scoped(block: (String) -> Flow<T>): Flow<T> =
        session.ownerId.flatMapLatest { block(it) }

    // -----------------------------------------------------------------------
    // Seeding
    // -----------------------------------------------------------------------

    /**
     * Writes the starter routine as ordinary editable rows the first time an
     * owner is seen. Never overwrites anything the user has already changed.
     */
    suspend fun seedIfNeeded(owner: String = ownerId) {
        if (profileDao.profileOnce(owner) == null) {
            profileDao.upsert(UserProfile(ownerId = owner, displayName = "You"))
        }

        if (foodDao.count(owner) == 0) {
            val foodIds = DefaultSeed.foods.map { seed ->
                seed to foodDao.upsert(
                    FoodItem(
                        ownerId = owner,
                        name = seed.name,
                        unitLabel = seed.unitLabel,
                        kcalPerUnit = seed.kcalPerUnit,
                        proteinPerUnit = seed.proteinPerUnit,
                        carbsPerUnit = seed.carbsPerUnit,
                        fatPerUnit = seed.fatPerUnit,
                    ),
                )
            }
            DefaultSeed.mealNames.forEachIndexed { index, mealName ->
                val templateId = mealDao.upsertTemplate(
                    MealTemplate(ownerId = owner, name = mealName, orderIndex = index),
                )
                foodIds.forEach { (seed, foodId) ->
                    mealDao.upsertTemplateItem(
                        MealTemplateItem(
                            templateId = templateId,
                            foodItemId = foodId,
                            quantity = seed.defaultQuantity,
                        ),
                    )
                }
            }
        }

        if (supplementDao.count(owner) == 0) {
            DefaultSeed.supplements.forEachIndexed { index, seed ->
                supplementDao.upsert(
                    Supplement(ownerId = owner, name = seed.name, dose = seed.dose, orderIndex = index),
                )
            }
        }

        if (homeWidgetDao.count(owner) == 0) {
            homeWidgetDao.upsertAll(
                com.devansh.cadence.domain.HomeWidgetType.defaultLayout.mapIndexed { index, type ->
                    HomeWidgetConfig(
                        ownerId = owner,
                        widgetType = type.name,
                        orderIndex = index,
                        isVisible = true,
                        spanFull = type.defaultFullSpan,
                    )
                },
            )
        }

        if (workoutDao.countTemplates(owner) == 0) {
            DefaultSplits.all.forEachIndexed { index, split ->
                val templateId = workoutDao.upsertTemplate(
                    WorkoutTemplate(ownerId = owner, name = split.name, orderIndex = index),
                )
                split.exercises.forEachIndexed { exIndex, exercise ->
                    workoutDao.upsertTemplateExercise(
                        WorkoutTemplateExercise(
                            templateId = templateId,
                            exerciseName = exercise.name,
                            defaultSets = exercise.defaultSets,
                            orderIndex = exIndex,
                            muscleGroups = MuscleGroup.encode(exercise.muscles),
                        ),
                    )
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // Profile
    // -----------------------------------------------------------------------

    val profile: Flow<UserProfile?> = scoped { profileDao.profile(it) }

    suspend fun updateProfile(displayName: String, photoPath: String?) {
        val existing = profileDao.profileOnce(ownerId)
        profileDao.upsert(
            (existing ?: UserProfile(ownerId = ownerId, displayName = displayName))
                .copy(displayName = displayName, photoPath = photoPath),
        )
    }

    suspend fun linkGoogleAccount(owner: String, displayName: String, email: String?, photoUrl: String?) {
        seedIfNeeded(owner)
        val existing = profileDao.profileOnce(owner)
        profileDao.upsert(
            (existing ?: UserProfile(ownerId = owner, displayName = displayName)).copy(
                displayName = displayName,
                email = email,
                photoPath = existing?.photoPath ?: photoUrl,
            ),
        )
    }

    suspend fun lastSyncedAt(): Long? = profileDao.profileOnce(ownerId)?.lastSyncedAt

    suspend fun markSynced(at: Long) {
        profileDao.profileOnce(ownerId)?.let { profileDao.upsert(it.copy(lastSyncedAt = at)) }
    }

    // -----------------------------------------------------------------------
    // Foods & meal templates
    // -----------------------------------------------------------------------

    val foods: Flow<List<FoodItem>> = scoped { foodDao.forOwner(it) }

    val mealTemplates: Flow<List<TemplateWithItems>> = scoped { owner ->
        combine(
            mealDao.templates(owner),
            mealDao.allTemplateItems(),
            foodDao.forOwner(owner),
        ) { templates, items, foods ->
            templates.map { template ->
                TemplateWithItems(
                    template = template,
                    items = items.filter { it.templateId == template.id },
                    foods = foods,
                )
            }
        }
    }

    suspend fun saveFood(food: FoodItem): Long =
        foodDao.upsert(if (food.ownerId.isBlank()) food.copy(ownerId = ownerId) else food)

    suspend fun deleteFood(food: FoodItem) = foodDao.delete(food)

    suspend fun saveMealTemplate(name: String, templateId: Long?, items: List<Pair<Long, Double>>) {
        val existing = if (templateId != null) {
            mealDao.templatesOnce(ownerId).firstOrNull { it.id == templateId }
        } else {
            null
        }
        val orderIndex = existing?.orderIndex ?: mealDao.templatesOnce(ownerId).size
        val id = mealDao.upsertTemplate(
            MealTemplate(
                id = templateId ?: 0,
                ownerId = ownerId,
                name = name,
                orderIndex = orderIndex,
            ),
        )
        val resolvedId = if (templateId != null && id == -1L) templateId else id
        mealDao.clearTemplateItems(resolvedId)
        items.forEach { (foodId, quantity) ->
            mealDao.upsertTemplateItem(
                MealTemplateItem(templateId = resolvedId, foodItemId = foodId, quantity = quantity),
            )
        }
    }

    suspend fun deleteMealTemplate(template: MealTemplate) = mealDao.deleteTemplate(template)

    // -----------------------------------------------------------------------
    // Meal logging
    // -----------------------------------------------------------------------

    fun mealsForDate(date: String): Flow<List<MealWithItems>> = scoped { owner ->
        combine(mealDao.logsForDate(owner, date), mealDao.allLogItems()) { logs, items ->
            logs.map { log -> MealWithItems(log, items.filter { it.mealLogId == log.id }) }
        }
    }

    /** Logs (or re-logs) a meal for a date with explicit per-food quantities. */
    suspend fun logMeal(
        date: String,
        templateId: Long?,
        name: String,
        orderIndex: Int,
        entries: List<Pair<FoodItem, Double>>,
    ) {
        val existing = mealDao.findLog(ownerId, date, templateId)
        val logId = if (existing != null) {
            mealDao.updateLog(existing.copy(name = name, orderIndex = orderIndex))
            mealDao.clearLogItems(existing.id)
            existing.id
        } else {
            mealDao.insertLog(
                MealLog(
                    ownerId = ownerId,
                    date = date,
                    templateId = templateId,
                    name = name,
                    orderIndex = orderIndex,
                ),
            )
        }
        entries.forEach { (food, quantity) ->
            mealDao.insertLogItem(
                MealLogItem(
                    mealLogId = logId,
                    foodName = food.name,
                    unitLabel = food.unitLabel,
                    quantity = quantity,
                    kcalPerUnit = food.kcalPerUnit,
                    proteinPerUnit = food.proteinPerUnit,
                    carbsPerUnit = food.carbsPerUnit,
                    fatPerUnit = food.fatPerUnit,
                ),
            )
        }
    }

    suspend fun deleteMealLog(log: MealLog) = mealDao.deleteLog(log)

    // -----------------------------------------------------------------------
    // Supplements
    // -----------------------------------------------------------------------

    val supplements: Flow<List<Supplement>> = scoped { supplementDao.active(it) }
    val allSupplements: Flow<List<Supplement>> = scoped { supplementDao.all(it) }

    fun intakesForDate(date: String): Flow<List<SupplementIntake>> =
        scoped { supplementDao.intakesForDate(it, date) }

    suspend fun setSupplementTaken(date: String, supplementId: Long, taken: Boolean) {
        val existing = supplementDao.findIntake(ownerId, date, supplementId)
        supplementDao.upsertIntake(
            existing?.copy(taken = taken) ?: SupplementIntake(
                ownerId = ownerId,
                date = date,
                supplementId = supplementId,
                taken = taken,
            ),
        )
    }

    suspend fun saveSupplement(supplement: Supplement): Long = supplementDao.upsert(
        if (supplement.ownerId.isBlank()) supplement.copy(ownerId = ownerId) else supplement,
    )

    suspend fun deleteSupplement(supplement: Supplement) = supplementDao.delete(supplement)

    suspend fun nextSupplementOrder(): Int = supplementDao.allOnce(ownerId).size

    // -----------------------------------------------------------------------
    // Workout templates
    // -----------------------------------------------------------------------

    val workoutTemplates: Flow<List<WorkoutTemplate>> = scoped { workoutDao.templates(it) }

    val workoutTemplateExercises: Flow<List<WorkoutTemplateExercise>> = workoutDao.allTemplateExercises()

    suspend fun saveWorkoutTemplate(template: WorkoutTemplate): Long = workoutDao.upsertTemplate(
        if (template.ownerId.isBlank()) template.copy(ownerId = ownerId) else template,
    )

    suspend fun deleteWorkoutTemplate(template: WorkoutTemplate) = workoutDao.deleteTemplate(template)

    suspend fun nextWorkoutTemplateOrder(): Int = workoutDao.templatesOnce(ownerId).size

    suspend fun saveTemplateExercise(exercise: WorkoutTemplateExercise): Long =
        workoutDao.upsertTemplateExercise(exercise)

    suspend fun deleteTemplateExercise(exercise: WorkoutTemplateExercise) =
        workoutDao.deleteTemplateExercise(exercise)

    suspend fun templateExercisesOnce(templateId: Long): List<WorkoutTemplateExercise> =
        workoutDao.templateExercisesOnce(templateId)

    // -----------------------------------------------------------------------
    // Workout sessions — draft / save / discard
    // -----------------------------------------------------------------------

    fun draftSession(date: String): Flow<WorkoutSessionUi?> = scoped { owner ->
        workoutDao.draftForDate(owner, date).flatMapLatest { session ->
            if (session == null) {
                kotlinx.coroutines.flow.flowOf(null)
            } else {
                combine(
                    workoutDao.exercisesForSession(session.id),
                    workoutDao.setsForSession(session.id),
                ) { exercises, sets ->
                    WorkoutSessionUi(
                        session = session,
                        exercises = exercises.map { exercise ->
                            ExerciseWithSets(exercise, sets.filter { it.exerciseLogId == exercise.id }
                                .sortedBy { it.setNumber })
                        },
                    )
                }
            }
        }
    }

    /** Starts a draft session from a template, replacing any existing draft that day. */
    suspend fun startSession(date: String, template: WorkoutTemplate) {
        val owner = ownerId
        workoutDao.allSessionsOnce(owner)
            .filter { it.date == date && it.status == SESSION_DRAFT }
            .forEach { workoutDao.deleteSession(it) }

        val sessionId = workoutDao.insertSession(
            WorkoutSession(
                ownerId = owner,
                date = date,
                templateId = template.id,
                name = template.name,
                status = SESSION_DRAFT,
            ),
        )
        workoutDao.templateExercisesOnce(template.id).forEach { exercise ->
            workoutDao.insertExercise(
                ExerciseLog(
                    sessionId = sessionId,
                    exerciseName = exercise.exerciseName,
                    orderIndex = exercise.orderIndex,
                    defaultSets = exercise.defaultSets,
                    muscleGroups = exercise.muscleGroups,
                ),
            )
        }
    }

    suspend fun saveSession(session: WorkoutSession) =
        workoutDao.updateSession(session.copy(status = SESSION_SAVED))

    suspend fun discardSession(session: WorkoutSession) = workoutDao.deleteSession(session)

    suspend fun addExerciseToSession(
        sessionId: Long,
        name: String,
        defaultSets: Int,
        muscles: Collection<MuscleGroup>,
        orderIndex: Int,
    ) = workoutDao.insertExercise(
        ExerciseLog(
            sessionId = sessionId,
            exerciseName = name,
            orderIndex = orderIndex,
            defaultSets = defaultSets,
            muscleGroups = MuscleGroup.encode(muscles),
        ),
    )

    suspend fun removeExerciseFromSession(exercise: ExerciseLog) = workoutDao.deleteExercise(exercise)

    suspend fun commitSet(exerciseLogId: Long, setNumber: Int, reps: Int, weightKg: Double) {
        val existing = workoutDao.findSet(exerciseLogId, setNumber)
        if (existing != null) {
            workoutDao.updateSet(existing.copy(reps = reps, weightKg = weightKg))
        } else {
            workoutDao.insertSet(
                SetLog(exerciseLogId = exerciseLogId, setNumber = setNumber, reps = reps, weightKg = weightKg),
            )
        }
    }

    /** Clears a logged set so it can be re-entered — the "untick" action. */
    suspend fun clearSet(set: SetLog) = workoutDao.deleteSet(set)

    // -----------------------------------------------------------------------
    // Budget
    // -----------------------------------------------------------------------

    fun expensesForDate(date: String): Flow<List<ExpenseEntry>> = scoped { expenseDao.forDate(it, date) }

    fun expensesForMonth(monthPrefix: String): Flow<List<ExpenseEntry>> =
        scoped { expenseDao.forMonth(it, monthPrefix) }

    suspend fun addExpense(date: String, description: String, amount: Double) =
        expenseDao.insert(ExpenseEntry(ownerId = ownerId, date = date, description = description, amount = amount))

    suspend fun deleteExpense(entry: ExpenseEntry) = expenseDao.delete(entry)

    // -----------------------------------------------------------------------
    // History
    // -----------------------------------------------------------------------

    fun history(): Flow<List<DayRecord>> = scoped { owner ->
        val nutrition = combine(
            mealDao.allLogs(owner),
            mealDao.allLogItems(),
            supplementDao.allIntakes(owner),
            supplementDao.all(owner),
        ) { logs, items, intakes, supplements -> NutritionSlice(logs, items, intakes, supplements) }

        val training = combine(
            workoutDao.savedSessions(owner),
            workoutDao.allExercises(),
            workoutDao.allSets(),
            expenseDao.all(owner),
        ) { sessions, exercises, sets, expenses -> TrainingSlice(sessions, exercises, sets, expenses) }

        combine(nutrition, training) { n, t ->
            val dates = buildSet {
                addAll(n.logs.map { it.date })
                addAll(n.intakes.filter { it.taken }.map { it.date })
                addAll(t.sessions.map { it.date })
                addAll(t.expenses.map { it.date })
            }
            val supplementNames = n.supplements.associate { it.id to it.name }

            dates.sortedDescending().map { date ->
                val session = t.sessions.firstOrNull { it.date == date }
                val sessionExercises = session?.let { s ->
                    t.exercises.filter { it.sessionId == s.id }
                        .sortedBy { it.orderIndex }
                        .map { exercise ->
                            ExerciseWithSets(
                                exercise,
                                t.sets.filter { it.exerciseLogId == exercise.id }.sortedBy { it.setNumber },
                            )
                        }
                }.orEmpty()

                DayRecord(
                    date = date,
                    meals = n.logs.filter { it.date == date }
                        .sortedBy { it.orderIndex }
                        .map { log -> MealWithItems(log, n.items.filter { it.mealLogId == log.id }) },
                    supplementsTaken = n.intakes
                        .filter { it.date == date && it.taken }
                        .mapNotNull { supplementNames[it.supplementId] },
                    session = session,
                    exercises = sessionExercises,
                    expenses = t.expenses.filter { it.date == date },
                )
            }
        }
    }

    private data class NutritionSlice(
        val logs: List<MealLog>,
        val items: List<MealLogItem>,
        val intakes: List<SupplementIntake>,
        val supplements: List<Supplement>,
    )

    private data class TrainingSlice(
        val sessions: List<WorkoutSession>,
        val exercises: List<ExerciseLog>,
        val sets: List<SetLog>,
        val expenses: List<ExpenseEntry>,
    )

    // -----------------------------------------------------------------------
    // Home dashboard
    // -----------------------------------------------------------------------

    val homeWidgets: Flow<List<HomeWidgetConfig>> = scoped { homeWidgetDao.forOwner(it) }

    suspend fun setWidgetVisible(config: HomeWidgetConfig, visible: Boolean) =
        homeWidgetDao.upsert(config.copy(isVisible = visible))

    suspend fun setWidgetSpan(config: HomeWidgetConfig, full: Boolean) =
        homeWidgetDao.upsert(config.copy(spanFull = full))

    /** Persists a whole reordered list in one write so the UI can't tear. */
    suspend fun reorderWidgets(ordered: List<HomeWidgetConfig>) =
        homeWidgetDao.upsertAll(ordered.mapIndexed { index, config -> config.copy(orderIndex = index) })

    suspend fun resetWidgetLayout() {
        val owner = ownerId
        homeWidgetDao.clear(owner)
        seedIfNeeded(owner)
    }

    /**
     * Everything the dashboard needs, in one flow. Assembled here rather than in
     * the ViewModel so the widgets stay dumb renderers.
     */
    fun homeData(today: String, monthPrefix: String): Flow<HomeData> = scoped { owner ->
        val nutrition = combine(
            mealDao.logsForDate(owner, today),
            mealDao.logItemsForDate(owner, today),
            mealDao.templates(owner),
            mealDao.allTemplateItems(),
            foodDao.forOwner(owner),
        ) { logs, items, templates, templateItems, foods ->
            val eaten = logs.flatMap { log -> items.filter { it.mealLogId == log.id } }.toMacros()
            val target = MacroCalculator.total(
                templates.flatMap { template ->
                    templateItems.filter { it.templateId == template.id }.mapNotNull { item ->
                        foods.firstOrNull { it.id == item.foodItemId }?.let { food ->
                            MacroContribution(
                                item.quantity,
                                food.kcalPerUnit,
                                food.proteinPerUnit,
                                food.carbsPerUnit,
                                food.fatPerUnit,
                            )
                        }
                    }
                },
            )
            Triple(eaten, target, logs.size to templates.size)
        }

        val supplementState = combine(
            supplementDao.active(owner),
            supplementDao.intakesForDate(owner, today),
        ) { supplements, intakes -> supplements to intakes }

        val training = combine(
            workoutDao.savedSessionDates(owner),
            workoutDao.draftForDate(owner, today),
            workoutDao.exercisesForOwnerDate(owner, today),
            workoutDao.setsForOwnerDate(owner, today),
            workoutDao.savedSessions(owner),
        ) { savedDates, draft, exercises, sets, saved ->
            TrainingState(savedDates, saved, draft, exercises, sets)
        }

        val money = combine(
            expenseDao.forDate(owner, today),
            expenseDao.forMonth(owner, monthPrefix),
        ) { todayList, monthList -> todayList.sumOf { it.amount } to monthList.sumOf { it.amount } }

        combine(nutrition, supplementState, training, money, mealDao.mealDatesFor(owner)) { n, s, t, m, mealDates ->
            val (eaten, target, counts) = n
            val (supplements, intakes) = s
            val (spentToday, spentMonth) = m

            val todaySession = t.draft ?: t.saved.firstOrNull { it.date == today }
            val sessionExercises = todaySession?.let { session ->
                t.exercises.filter { it.sessionId == session.id }
            }.orEmpty()
            val setsByExercise = t.sets.groupBy { it.exerciseLogId }
            val sessionSets = sessionExercises.flatMap { setsByExercise[it.id].orEmpty() }

            // Volume share per muscle, used for the intensity ramp on the map.
            val volumeByMuscle = mutableMapOf<MuscleGroup, Float>()
            sessionExercises.forEach { exercise ->
                val setCount = setsByExercise[exercise.id]?.size ?: 0
                if (setCount > 0) {
                    MuscleGroup.decode(exercise.muscleGroups).forEach { muscle ->
                        volumeByMuscle[muscle] = (volumeByMuscle[muscle] ?: 0f) + setCount
                    }
                }
            }
            val peak = volumeByMuscle.values.maxOrNull() ?: 1f
            val normalised = volumeByMuscle.mapValues { (_, v) -> v / peak }

            HomeData(
                eaten = eaten,
                target = target,
                mealsLogged = counts.first,
                mealsPlanned = counts.second,
                supplements = supplements,
                supplementsTaken = intakes.filter { it.taken }.map { it.supplementId }.toSet(),
                todaySession = todaySession,
                todaySetCount = sessionSets.size,
                isDraft = t.draft != null,
                muscleIntensity = normalised,
                weeklySessions = last7Days(today).map { date ->
                    date to t.savedDates.count { it == date }
                },
                spentToday = spentToday,
                spentThisMonth = spentMonth,
                streakDays = computeStreak(
                    today = today,
                    activeDates = buildSet {
                        addAll(mealDates)
                        addAll(t.savedDates)
                    },
                ),
            )
        }
    }

    private data class TrainingState(
        val savedDates: List<String>,
        val saved: List<WorkoutSession>,
        val draft: WorkoutSession?,
        val exercises: List<ExerciseLog>,
        val sets: List<SetLog>,
    )

    // -----------------------------------------------------------------------
    // Sync snapshots
    // -----------------------------------------------------------------------

    suspend fun exportSnapshot(): DataSnapshot {
        val owner = ownerId
        val templates = mealDao.templatesOnce(owner)
        val workoutTemplates = workoutDao.templatesOnce(owner)
        val workoutTemplateIds = workoutTemplates.map { it.id }.toSet()
        val mealLogs = mealDao.allLogsOnce(owner)
        val mealLogIds = mealLogs.map { it.id }.toSet()
        val sessions = workoutDao.allSessionsOnce(owner)
        val sessionIds = sessions.map { it.id }.toSet()
        val exercises = workoutDao.allExercisesOnce().filter { it.sessionId in sessionIds }
        val exerciseIds = exercises.map { it.id }.toSet()

        return DataSnapshot(
            profile = profileDao.profileOnce(owner),
            foods = foodDao.forOwnerOnce(owner),
            mealTemplates = templates,
            mealTemplateItems = templates.flatMap { mealDao.templateItemsOnce(it.id) },
            mealLogs = mealLogs,
            mealLogItems = mealDao.allLogItemsOnce().filter { it.mealLogId in mealLogIds },
            supplements = supplementDao.allOnce(owner),
            supplementIntakes = supplementDao.allIntakesOnce(owner),
            workoutTemplates = workoutTemplates,
            workoutTemplateExercises = workoutDao.allTemplateExercisesOnce()
                .filter { it.templateId in workoutTemplateIds },
            sessions = sessions,
            exerciseLogs = exercises,
            setLogs = workoutDao.allSetsOnce().filter { it.exerciseLogId in exerciseIds },
            expenses = expenseDao.allOnce(owner),
        )
    }

    /**
     * The first time an account is used on this phone, it starts with a copy of
     * what was entered while signed out. Call before switching to the account.
     */
    suspend fun adoptSignedOutData(owner: String) {
        if (!session.isSignedIn && profileDao.profileOnce(owner) == null) {
            importSnapshot(exportSnapshot(), owner)
        }
    }

    /** Replaces all local data for [owner] with a snapshot, such as a Drive backup. */
    suspend fun importSnapshot(snapshot: DataSnapshot, owner: String = ownerId) = db.withTransaction {
        db.clearOwnerData(owner)

        snapshot.profile?.let { profileDao.upsert(it.copy(ownerId = owner)) }

        val foodIdMap = mutableMapOf<Long, Long>()
        snapshot.foods.forEach { food ->
            foodIdMap[food.id] = foodDao.upsert(food.copy(id = 0, ownerId = owner))
        }

        val mealTemplateIdMap = mutableMapOf<Long, Long>()
        snapshot.mealTemplates.forEach { template ->
            mealTemplateIdMap[template.id] = mealDao.upsertTemplate(template.copy(id = 0, ownerId = owner))
        }
        snapshot.mealTemplateItems.forEach { item ->
            val templateId = mealTemplateIdMap[item.templateId] ?: return@forEach
            val foodId = foodIdMap[item.foodItemId] ?: return@forEach
            mealDao.upsertTemplateItem(item.copy(id = 0, templateId = templateId, foodItemId = foodId))
        }

        val mealLogIdMap = mutableMapOf<Long, Long>()
        snapshot.mealLogs.forEach { log ->
            mealLogIdMap[log.id] = mealDao.insertLog(
                log.copy(id = 0, ownerId = owner, templateId = log.templateId?.let { mealTemplateIdMap[it] }),
            )
        }
        snapshot.mealLogItems.forEach { item ->
            val logId = mealLogIdMap[item.mealLogId] ?: return@forEach
            mealDao.insertLogItem(item.copy(id = 0, mealLogId = logId))
        }

        val supplementIdMap = mutableMapOf<Long, Long>()
        snapshot.supplements.forEach { supplement ->
            supplementIdMap[supplement.id] = supplementDao.upsert(supplement.copy(id = 0, ownerId = owner))
        }
        snapshot.supplementIntakes.forEach { intake ->
            val supplementId = supplementIdMap[intake.supplementId] ?: return@forEach
            supplementDao.upsertIntake(intake.copy(id = 0, ownerId = owner, supplementId = supplementId))
        }

        val workoutTemplateIdMap = mutableMapOf<Long, Long>()
        snapshot.workoutTemplates.forEach { template ->
            workoutTemplateIdMap[template.id] = workoutDao.upsertTemplate(template.copy(id = 0, ownerId = owner))
        }
        snapshot.workoutTemplateExercises.forEach { exercise ->
            val templateId = workoutTemplateIdMap[exercise.templateId] ?: return@forEach
            workoutDao.upsertTemplateExercise(exercise.copy(id = 0, templateId = templateId))
        }

        val sessionIdMap = mutableMapOf<Long, Long>()
        snapshot.sessions.forEach { workoutSession ->
            sessionIdMap[workoutSession.id] = workoutDao.insertSession(
                workoutSession.copy(
                    id = 0,
                    ownerId = owner,
                    templateId = workoutSession.templateId?.let { workoutTemplateIdMap[it] },
                ),
            )
        }
        val exerciseIdMap = mutableMapOf<Long, Long>()
        snapshot.exerciseLogs.forEach { exercise ->
            val sessionId = sessionIdMap[exercise.sessionId] ?: return@forEach
            exerciseIdMap[exercise.id] = workoutDao.insertExercise(exercise.copy(id = 0, sessionId = sessionId))
        }
        snapshot.setLogs.forEach { set ->
            val exerciseId = exerciseIdMap[set.exerciseLogId] ?: return@forEach
            workoutDao.insertSet(set.copy(id = 0, exerciseLogId = exerciseId))
        }

        snapshot.expenses.forEach { expense ->
            expenseDao.insert(expense.copy(id = 0, ownerId = owner))
        }
    }
}
