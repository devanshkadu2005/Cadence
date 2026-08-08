package com.devansh.cadence.ui.gym

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devansh.cadence.data.CadenceRepository
import com.devansh.cadence.data.ExerciseLog
import com.devansh.cadence.data.SetLog
import com.devansh.cadence.data.WorkoutSessionUi
import com.devansh.cadence.data.WorkoutTemplate
import com.devansh.cadence.domain.DefaultSplits
import com.devansh.cadence.domain.MuscleGroup
import com.devansh.cadence.util.todayString
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GymViewModel(private val repository: CadenceRepository) : ViewModel() {

    private val date = todayString()

    val templates: StateFlow<List<WorkoutTemplate>> = repository.workoutTemplates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val draft: StateFlow<WorkoutSessionUi?> = repository.draftSession(date)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun startSession(template: WorkoutTemplate) {
        viewModelScope.launch { repository.startSession(date, template) }
    }

    fun saveSession() {
        val current = draft.value?.session ?: return
        viewModelScope.launch { repository.saveSession(current) }
    }

    fun discardSession() {
        val current = draft.value?.session ?: return
        viewModelScope.launch { repository.discardSession(current) }
    }

    fun addAbCrunches() {
        val current = draft.value ?: return
        viewModelScope.launch {
            repository.addExerciseToSession(
                sessionId = current.session.id,
                name = DefaultSplits.AB_CRUNCHES.name,
                defaultSets = DefaultSplits.AB_CRUNCHES.defaultSets,
                muscles = DefaultSplits.AB_CRUNCHES.muscles,
                orderIndex = current.exercises.size,
            )
        }
    }

    fun removeExercise(exercise: ExerciseLog) {
        viewModelScope.launch { repository.removeExerciseFromSession(exercise) }
    }

    fun commitSet(exerciseLogId: Long, setNumber: Int, reps: Int, weightKg: Double) {
        viewModelScope.launch { repository.commitSet(exerciseLogId, setNumber, reps, weightKg) }
    }

    /** Removes a logged set so the row goes back to editable. */
    fun clearSet(set: SetLog) {
        viewModelScope.launch { repository.clearSet(set) }
    }

    /** Muscle groups covered by sets actually logged so far. */
    fun workedMuscles(): Set<MuscleGroup> = draft.value?.exercises.orEmpty()
        .filter { it.sets.isNotEmpty() }
        .flatMap { MuscleGroup.decode(it.exercise.muscleGroups) }
        .toSet()
}
