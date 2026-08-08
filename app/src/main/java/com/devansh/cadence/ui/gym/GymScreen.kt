package com.devansh.cadence.ui.gym

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devansh.cadence.CadenceApplication
import com.devansh.cadence.data.ExerciseWithSets
import com.devansh.cadence.ui.components.MuscleMap
import com.devansh.cadence.ui.components.SetRow
import com.devansh.cadence.ui.simpleViewModel

@Composable
fun GymScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as CadenceApplication
    val viewModel = simpleViewModel { GymViewModel(app.repository) }
    val haptics = LocalHapticFeedback.current

    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()

    var pendingDiscard by remember { mutableStateOf(false) }
    var pendingSwitchTo by remember { mutableStateOf<Long?>(null) }

    val hasLoggedWork = draft?.exercises.orEmpty().any { it.sets.isNotEmpty() }

    // Leaving mid-session shouldn't silently commit it — ask first.
    BackHandler(enabled = draft != null && hasLoggedWork) {
        pendingDiscard = true
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "picker") {
            SplitPicker(
                templates = templates,
                activeTemplateId = draft?.session?.templateId,
                onSelect = { template ->
                    if (draft != null && hasLoggedWork && draft?.session?.templateId != template.id) {
                        pendingSwitchTo = template.id
                    } else {
                        viewModel.startSession(template)
                    }
                },
            )
        }

        val current = draft
        if (current == null) {
            item(key = "empty") { EmptyGymState(templates.isEmpty()) }
        } else {
            item(key = "session-header") {
                DraftBanner(
                    name = current.session.name,
                    loggedSets = current.exercises.sumOf { it.sets.size },
                    onSave = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.saveSession()
                    },
                    onDiscard = { pendingDiscard = true },
                )
            }

            items(items = current.exercises, key = { it.exercise.id }) { exerciseUi ->
                ExerciseCard(
                    exerciseUi = exerciseUi,
                    onCommitSet = { setNumber, reps, weight ->
                        viewModel.commitSet(exerciseUi.exercise.id, setNumber, reps, weight)
                    },
                    onUntickSet = { setNumber ->
                        exerciseUi.sets.firstOrNull { it.setNumber == setNumber }?.let(viewModel::clearSet)
                    },
                    onRemoveExercise = { viewModel.removeExercise(exerciseUi.exercise) },
                )
            }

            item(key = "add-abs") {
                val alreadyAdded = current.exercises.any { it.exercise.exerciseName == "Ab Crunches" }
                if (!alreadyAdded) {
                    OutlinedButton(
                        onClick = { viewModel.addAbCrunches() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("+ Add Ab Crunches")
                    }
                }
            }

            item(key = "muscle-map") {
                val worked = viewModel.workedMuscles()
                if (worked.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Worked so far", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(12.dp))
                            MuscleMap(worked = worked)
                        }
                    }
                }
            }
        }
    }

    if (pendingDiscard) {
        AlertDialog(
            onDismissRequest = { pendingDiscard = false },
            title = { Text("Discard this session?") },
            text = { Text("Sets you've logged today will be deleted. This can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.discardSession()
                        pendingDiscard = false
                    },
                ) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDiscard = false }) { Text("Keep editing") }
            },
        )
    }

    pendingSwitchTo?.let { targetId ->
        AlertDialog(
            onDismissRequest = { pendingSwitchTo = null },
            title = { Text("Switch split?") },
            text = { Text("Starting a different split replaces today's unsaved session.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        templates.firstOrNull { it.id == targetId }?.let(viewModel::startSession)
                        pendingSwitchTo = null
                    },
                ) { Text("Switch") }
            },
            dismissButton = {
                TextButton(onClick = { pendingSwitchTo = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SplitPicker(
    templates: List<com.devansh.cadence.data.WorkoutTemplate>,
    activeTemplateId: Long?,
    onSelect: (com.devansh.cadence.data.WorkoutTemplate) -> Unit,
) {
    Column {
        Text("Today's split", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            templates.forEach { template ->
                FilterChip(
                    selected = activeTemplateId == template.id,
                    onClick = { onSelect(template) },
                    label = { Text(template.name) },
                )
            }
        }
    }
}

@Composable
private fun DraftBanner(
    name: String,
    loggedSets: Int,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                "$name — in progress",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (loggedSets == 0) {
                    "Nothing logged yet. Nothing is saved until you tap Save."
                } else {
                    "$loggedSets set${if (loggedSets == 1) "" else "s"} logged. Not saved yet."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, enabled = loggedSets > 0) { Text("Save session") }
                OutlinedButton(onClick = onDiscard) { Text("Discard") }
            }
        }
    }
}

@Composable
private fun EmptyGymState(noTemplates: Boolean) {
    Text(
        text = if (noTemplates) {
            "No splits yet. Create one in Settings to start training."
        } else {
            "Pick a split above to start today's session."
        },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 24.dp),
    )
}

@Composable
private fun ExerciseCard(
    exerciseUi: ExerciseWithSets,
    onCommitSet: (setNumber: Int, reps: Int, weightKg: Double) -> Unit,
    onUntickSet: (setNumber: Int) -> Unit,
    onRemoveExercise: () -> Unit,
) {
    var extraSets by remember(exerciseUi.exercise.id) { mutableIntStateOf(0) }

    val loggedMax = exerciseUi.sets.maxOfOrNull { it.setNumber } ?: 0
    val visibleCount = maxOf(exerciseUi.exercise.defaultSets, loggedMax) + extraSets

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    exerciseUi.exercise.exerciseName,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRemoveExercise) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove ${exerciseUi.exercise.exerciseName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            for (setNumber in 1..visibleCount) {
                val logged = exerciseUi.sets.firstOrNull { it.setNumber == setNumber }
                SetRow(
                    setNumber = setNumber,
                    loggedReps = logged?.reps,
                    loggedWeightKg = logged?.weightKg,
                    onCommit = { reps, weight -> onCommitSet(setNumber, reps, weight) },
                    onUntick = { onUntickSet(setNumber) },
                    onDelete = if (setNumber > exerciseUi.exercise.defaultSets) {
                        {
                            if (logged != null) onUntickSet(setNumber)
                            if (extraSets > 0) extraSets -= 1
                        }
                    } else if (logged != null) {
                        { onUntickSet(setNumber) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                )
            }

            Spacer(Modifier.height(8.dp))
            AssistChip(
                onClick = { extraSets += 1 },
                label = { Text("+ Add set") },
            )
        }
    }
}
