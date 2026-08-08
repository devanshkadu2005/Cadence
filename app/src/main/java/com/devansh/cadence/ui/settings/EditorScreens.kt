package com.devansh.cadence.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devansh.cadence.CadenceApplication
import com.devansh.cadence.data.FoodItem
import com.devansh.cadence.data.Supplement
import com.devansh.cadence.data.WorkoutTemplate
import com.devansh.cadence.data.WorkoutTemplateExercise
import com.devansh.cadence.domain.MuscleGroup
import com.devansh.cadence.ui.simpleViewModel

@Composable
private fun rememberSettingsViewModel(): SettingsViewModel {
    val app = LocalContext.current.applicationContext as CadenceApplication
    return simpleViewModel { SettingsViewModel(app.repository, app.syncManager, app.sessionManager) }
}

// ---------------------------------------------------------------------------
// Foods
// ---------------------------------------------------------------------------

@Composable
fun FoodsEditorScreen(modifier: Modifier = Modifier) {
    val viewModel = rememberSettingsViewModel()
    val foods by viewModel.foods.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<FoodItem?>(null) }
    var creating by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "add") {
            Button(onClick = { creating = true }, modifier = Modifier.fillMaxWidth()) {
                Text("+ Add food")
            }
        }
        if (foods.isEmpty()) {
            item(key = "empty") {
                Text("No foods yet.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        items(items = foods, key = { it.id }) { food ->
            SettingsCard(food.name) {
                Text(
                    "${fmt(food.kcalPerUnit)} kcal per ${food.unitLabel} · " +
                        "P ${fmt(food.proteinPerUnit)} · C ${fmt(food.carbsPerUnit)} · F ${fmt(food.fatPerUnit)}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { editing = food }) { Text("Edit") }
                    DeleteIconButton("Delete ${food.name}") { viewModel.deleteFood(food) }
                }
            }
        }
    }

    if (creating || editing != null) {
        FoodDialog(
            initial = editing,
            onDismiss = { creating = false; editing = null },
            onSave = { food ->
                viewModel.saveFood(food)
                creating = false
                editing = null
            },
        )
    }
}

@Composable
private fun FoodDialog(initial: FoodItem?, onDismiss: () -> Unit, onSave: (FoodItem) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var unit by remember { mutableStateOf(initial?.unitLabel ?: "g") }
    var kcal by remember { mutableStateOf(initial?.kcalPerUnit?.toString() ?: "") }
    var protein by remember { mutableStateOf(initial?.proteinPerUnit?.toString() ?: "") }
    var carbs by remember { mutableStateOf(initial?.carbsPerUnit?.toString() ?: "") }
    var fat by remember { mutableStateOf(initial?.fatPerUnit?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New food" else "Edit food") },
        text = {
            Column {
                Text(
                    "Enter nutrition per single unit (per 1 g, 1 ml, or 1 item).",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(unit, { unit = it }, label = { Text("Unit (g / ml / tbsp / unit)") }, singleLine = true)
                NumberField(kcal, { kcal = it }, "kcal per unit")
                NumberField(protein, { protein = it }, "Protein g per unit")
                NumberField(carbs, { carbs = it }, "Carbs g per unit")
                NumberField(fat, { fat = it }, "Fat g per unit")
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        FoodItem(
                            id = initial?.id ?: 0,
                            ownerId = initial?.ownerId ?: "",
                            name = name.trim(),
                            unitLabel = unit.trim().ifBlank { "unit" },
                            kcalPerUnit = kcal.toDoubleOrNull() ?: 0.0,
                            proteinPerUnit = protein.toDoubleOrNull() ?: 0.0,
                            carbsPerUnit = carbs.toDoubleOrNull() ?: 0.0,
                            fatPerUnit = fat.toDoubleOrNull() ?: 0.0,
                        ),
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ---------------------------------------------------------------------------
// Meals
// ---------------------------------------------------------------------------

@Composable
fun MealsEditorScreen(modifier: Modifier = Modifier) {
    val viewModel = rememberSettingsViewModel()
    val templates by viewModel.mealTemplates.collectAsStateWithLifecycle()
    val foods by viewModel.foods.collectAsStateWithLifecycle()

    var editingId by remember { mutableStateOf<Long?>(null) }
    var creating by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "add") {
            Button(
                onClick = { creating = true },
                enabled = foods.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("+ Add meal") }
        }
        if (foods.isEmpty()) {
            item(key = "no-foods") {
                Text("Add some foods first.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        items(items = templates, key = { it.template.id }) { template ->
            SettingsCard(template.template.name) {
                template.items.forEach { item ->
                    val food = template.foods.firstOrNull { it.id == item.foodItemId }
                    Text(
                        "${food?.name ?: "Unknown"} — ${fmt(item.quantity)} ${food?.unitLabel.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { editingId = template.template.id }) { Text("Edit") }
                    DeleteIconButton("Delete ${template.template.name}") {
                        viewModel.deleteMealTemplate(template.template)
                    }
                }
            }
        }
    }

    val editing = templates.firstOrNull { it.template.id == editingId }
    if (creating || editing != null) {
        MealTemplateDialog(
            initialName = editing?.template?.name ?: "",
            initialItems = editing?.items?.map { it.foodItemId to it.quantity } ?: emptyList(),
            foods = foods,
            onDismiss = { creating = false; editingId = null },
            onSave = { name, items ->
                viewModel.saveMealTemplate(name, editing?.template?.id, items)
                creating = false
                editingId = null
            },
        )
    }
}

@Composable
private fun MealTemplateDialog(
    initialName: String,
    initialItems: List<Pair<Long, Double>>,
    foods: List<FoodItem>,
    onDismiss: () -> Unit,
    onSave: (String, List<Pair<Long, Double>>) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    val quantities = remember {
        mutableStateListOf<Pair<Long, String>>().apply {
            addAll(initialItems.map { it.first to fmt(it.second) })
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialName.isBlank()) "New meal" else "Edit meal") },
        text = {
            LazyColumn {
                item {
                    OutlinedTextField(name, { name = it }, label = { Text("Meal name") }, singleLine = true)
                    Spacer(Modifier.height(12.dp))
                    Text("Ingredients", style = MaterialTheme.typography.titleSmall)
                }
                items(items = foods, key = { it.id }) { food ->
                    val index = quantities.indexOfFirst { it.first == food.id }
                    val value = if (index >= 0) quantities[index].second else ""
                    OutlinedTextField(
                        value = value,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            if (index >= 0) {
                                if (clean.isBlank()) quantities.removeAt(index)
                                else quantities[index] = food.id to clean
                            } else if (clean.isNotBlank()) {
                                quantities.add(food.id to clean)
                            }
                        },
                        label = { Text("${food.name} (${food.unitLabel})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        name.trim(),
                        quantities.mapNotNull { (id, raw) ->
                            raw.toDoubleOrNull()?.takeIf { it > 0 }?.let { id to it }
                        },
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ---------------------------------------------------------------------------
// Supplements
// ---------------------------------------------------------------------------

@Composable
fun SupplementsEditorScreen(modifier: Modifier = Modifier) {
    val viewModel = rememberSettingsViewModel()
    val supplements by viewModel.supplements.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Supplement?>(null) }
    var creating by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "add") {
            Button(onClick = { creating = true }, modifier = Modifier.fillMaxWidth()) {
                Text("+ Add supplement")
            }
        }
        items(items = supplements, key = { it.id }) { supplement ->
            SettingsCard(supplement.name) {
                Text(supplement.dose, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { editing = supplement }) { Text("Edit") }
                    DeleteIconButton("Delete ${supplement.name}") { viewModel.deleteSupplement(supplement) }
                }
            }
        }
    }

    if (creating || editing != null) {
        val current = editing
        var name by remember(current) { mutableStateOf(current?.name ?: "") }
        var dose by remember(current) { mutableStateOf(current?.dose ?: "") }

        AlertDialog(
            onDismissRequest = { creating = false; editing = null },
            title = { Text(if (current == null) "New supplement" else "Edit supplement") },
            text = {
                Column {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(dose, { dose = it }, label = { Text("Dose") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.saveSupplement(current?.id ?: 0, name.trim(), dose.trim())
                        creating = false
                        editing = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { creating = false; editing = null }) { Text("Cancel") }
            },
        )
    }
}

// ---------------------------------------------------------------------------
// Workout splits
// ---------------------------------------------------------------------------

@Composable
fun SplitsEditorScreen(modifier: Modifier = Modifier) {
    val viewModel = rememberSettingsViewModel()
    val templates by viewModel.workoutTemplates.collectAsStateWithLifecycle()
    val exercises by viewModel.templateExercises.collectAsStateWithLifecycle()

    var creatingSplit by remember { mutableStateOf(false) }
    var editingSplit by remember { mutableStateOf<WorkoutTemplate?>(null) }
    var exerciseTarget by remember { mutableStateOf<Long?>(null) }
    var editingExercise by remember { mutableStateOf<WorkoutTemplateExercise?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "add") {
            Button(onClick = { creatingSplit = true }, modifier = Modifier.fillMaxWidth()) {
                Text("+ Add split")
            }
        }
        items(items = templates, key = { it.id }) { template ->
            SettingsCard(template.name) {
                exercises.filter { it.templateId == template.id }
                    .sortedBy { it.orderIndex }
                    .forEach { exercise ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(exercise.exerciseName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${exercise.defaultSets} sets · " +
                                        MuscleGroup.decode(exercise.muscleGroups)
                                            .joinToString(", ") { it.label }
                                            .ifBlank { "no muscles tagged" },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            TextButton(onClick = {
                                editingExercise = exercise
                                exerciseTarget = template.id
                            }) { Text("Edit") }
                            DeleteIconButton("Delete ${exercise.exerciseName}") {
                                viewModel.deleteTemplateExercise(exercise)
                            }
                        }
                    }

                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        editingExercise = null
                        exerciseTarget = template.id
                    }) { Text("+ Exercise") }
                    Spacer(Modifier.height(0.dp))
                    TextButton(onClick = { editingSplit = template }) { Text("Rename") }
                    DeleteIconButton("Delete ${template.name}") {
                        viewModel.deleteWorkoutTemplate(template)
                    }
                }
            }
        }
    }

    if (creatingSplit || editingSplit != null) {
        val current = editingSplit
        var name by remember(current) { mutableStateOf(current?.name ?: "") }
        AlertDialog(
            onDismissRequest = { creatingSplit = false; editingSplit = null },
            title = { Text(if (current == null) "New split" else "Rename split") },
            text = {
                OutlinedTextField(name, { name = it }, label = { Text("Split name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.saveWorkoutTemplate(current?.id ?: 0, name.trim())
                        creatingSplit = false
                        editingSplit = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { creatingSplit = false; editingSplit = null }) { Text("Cancel") }
            },
        )
    }

    exerciseTarget?.let { templateId ->
        ExerciseDialog(
            initial = editingExercise,
            onDismiss = { exerciseTarget = null; editingExercise = null },
            onSave = { name, sets, muscles ->
                viewModel.saveTemplateExercise(
                    id = editingExercise?.id ?: 0,
                    templateId = templateId,
                    name = name,
                    defaultSets = sets,
                    muscles = muscles,
                )
                exerciseTarget = null
                editingExercise = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseDialog(
    initial: WorkoutTemplateExercise?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Set<MuscleGroup>) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.exerciseName ?: "") }
    var sets by remember { mutableStateOf(initial?.defaultSets?.toString() ?: "3") }
    val selected = remember {
        mutableStateListOf<MuscleGroup>().apply {
            addAll(MuscleGroup.decode(initial?.muscleGroups ?: ""))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New exercise" else "Edit exercise") },
        text = {
            LazyColumn {
                item {
                    OutlinedTextField(name, { name = it }, label = { Text("Exercise name") }, singleLine = true)
                    NumberField(sets, { sets = it }, "Default sets")
                    Spacer(Modifier.height(12.dp))
                    Text("Muscles worked", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MuscleGroup.entries.forEach { group ->
                            FilterChip(
                                selected = group in selected,
                                onClick = {
                                    if (group in selected) selected.remove(group) else selected.add(group)
                                },
                                label = { Text(group.label) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(name.trim(), sets.toIntOrNull() ?: 3, selected.toSet())
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onChange(raw.filter { it.isDigit() || it == '.' }) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun fmt(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
