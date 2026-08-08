package com.devansh.cadence.ui.meals

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devansh.cadence.CadenceApplication
import com.devansh.cadence.data.FoodItem
import com.devansh.cadence.data.TemplateWithItems
import com.devansh.cadence.data.toMacros
import com.devansh.cadence.domain.MacroCalculator
import com.devansh.cadence.domain.MacroContribution
import com.devansh.cadence.domain.Macros
import com.devansh.cadence.ui.simpleViewModel

@Composable
fun MealsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as CadenceApplication
    val viewModel = simpleViewModel { MealsViewModel(app.repository) }

    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val loggedMeals by viewModel.loggedMeals.collectAsStateWithLifecycle()
    val supplements by viewModel.supplements.collectAsStateWithLifecycle()
    val intakes by viewModel.intakes.collectAsStateWithLifecycle()

    val eaten by remember(loggedMeals) {
        derivedStateOf { loggedMeals.fold(Macros()) { acc, meal -> acc + meal.items.toMacros() } }
    }

    val target by remember(templates) {
        derivedStateOf {
            templates.fold(Macros()) { acc, template -> acc + template.plannedMacros() }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "totals") { DailyTotalsCard(eaten, target) }

        if (templates.isEmpty()) {
            item(key = "no-templates") {
                Text(
                    "No meals set up yet. Add one in Settings.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(items = templates, key = { it.template.id }) { template ->
            val logged = loggedMeals.firstOrNull { it.log.templateId == template.template.id }
            MealCard(
                template = template,
                isLogged = logged != null,
                loggedMacros = logged?.items?.toMacros(),
                onLog = { entries ->
                    viewModel.logMeal(
                        templateId = template.template.id,
                        name = template.template.name,
                        orderIndex = template.template.orderIndex,
                        entries = entries,
                    )
                },
                onUnlog = { viewModel.unlogMeal(template.template.id) },
            )
        }

        if (supplements.isNotEmpty()) {
            item(key = "supplements") {
                SupplementsCard(
                    supplements = supplements,
                    takenIds = intakes.filter { it.taken }.map { it.supplementId }.toSet(),
                    onToggle = viewModel::toggleSupplement,
                )
            }
        }
    }
}

private fun TemplateWithItems.plannedMacros(): Macros {
    val foodsById = foods.associateBy { it.id }
    return MacroCalculator.total(
        items.mapNotNull { item ->
            foodsById[item.foodItemId]?.let { food ->
                MacroContribution(
                    item.quantity,
                    food.kcalPerUnit,
                    food.proteinPerUnit,
                    food.carbsPerUnit,
                    food.fatPerUnit,
                )
            }
        },
    )
}

@Composable
private fun DailyTotalsCard(eaten: Macros, target: Macros) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Today's totals", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                "${eaten.calories} / ${target.calories} kcal",
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "P ${fmt(eaten.proteinG)}/${fmt(target.proteinG)}g   " +
                    "C ${fmt(eaten.carbsG)}/${fmt(target.carbsG)}g   " +
                    "F ${fmt(eaten.fatG)}/${fmt(target.fatG)}g",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun MealCard(
    template: TemplateWithItems,
    isLogged: Boolean,
    loggedMacros: Macros?,
    onLog: (List<Pair<FoodItem, Double>>) -> Unit,
    onUnlog: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val foodsById = remember(template) { template.foods.associateBy { it.id } }

    // Editable quantities, seeded from the template each time it changes.
    val quantities = remember(template.template.id, template.items) {
        mutableStateMapOf<Long, Double>().apply {
            template.items.forEach { put(it.foodItemId, it.quantity) }
        }
    }

    val liveMacros by remember {
        derivedStateOf {
            MacroCalculator.total(
                quantities.mapNotNull { (foodId, quantity) ->
                    foodsById[foodId]?.let {
                        MacroContribution(quantity, it.kcalPerUnit, it.proteinPerUnit, it.carbsPerUnit, it.fatPerUnit)
                    }
                },
            )
        }
    }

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
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(20.dp),
        ) {
            Text(
                template.template.name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                if (isLogged) {
                    "${loggedMacros?.calories ?: 0} kcal · logged"
                } else {
                    "${liveMacros.calories} kcal · not logged"
                },
                style = MaterialTheme.typography.bodyMedium,
            )

            if (expanded) {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(16.dp))

                if (template.items.isEmpty()) {
                    Text("No ingredients yet — add some in Settings.", style = MaterialTheme.typography.bodyMedium)
                }

                template.items.forEach { item ->
                    val food = foodsById[item.foodItemId] ?: return@forEach
                    val step = defaultStepFor(food.unitLabel)
                    QuantityStepper(
                        label = food.name,
                        value = quantities[item.foodItemId] ?: item.quantity,
                        unit = food.unitLabel,
                        onDelta = { delta ->
                            val current = quantities[item.foodItemId] ?: item.quantity
                            quantities[item.foodItemId] = (current + delta).coerceAtLeast(0.0)
                        },
                        step = step,
                    )
                    Spacer(Modifier.height(10.dp))
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            "${liveMacros.calories} kcal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "P ${fmt1(liveMacros.proteinG)}g   C ${fmt1(liveMacros.carbsG)}g   F ${fmt1(liveMacros.fatG)}g",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLog(
                                quantities.mapNotNull { (foodId, quantity) ->
                                    foodsById[foodId]?.let { it to quantity }
                                },
                            )
                            expanded = false
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (isLogged) "Update" else "Log meal")
                    }
                    if (isLogged) {
                        TextButton(onClick = onUnlog) { Text("Remove") }
                    }
                }
            }
        }
    }
}

private fun defaultStepFor(unit: String): Double = when (unit.lowercase()) {
    "g" -> 10.0
    "ml" -> 25.0
    else -> 0.5
}

/**
 * Stepper controls use filled tonal icon buttons with an explicit content
 * colour — plain IconButtons rendered near-invisible against the card.
 */
@Composable
private fun QuantityStepper(
    label: String,
    value: Double,
    unit: String,
    step: Double,
    onDelta: (Double) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = { onDelta(-step) },
                modifier = Modifier.size(36.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                shape = CircleShape,
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "Less $label", modifier = Modifier.size(18.dp))
            }
            Text(
                text = fmtQty(value) + if (unit == "unit") "" else " $unit",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .width(78.dp)
                    .padding(horizontal = 6.dp),
            )
            FilledTonalIconButton(
                onClick = { onDelta(step) },
                modifier = Modifier.size(36.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                shape = CircleShape,
            ) {
                Icon(Icons.Filled.Add, contentDescription = "More $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SupplementsCard(
    supplements: List<com.devansh.cadence.data.Supplement>,
    takenIds: Set<Long>,
    onToggle: (Long, Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                "Supplements",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            supplements.forEach { supplement ->
                val checked = supplement.id in takenIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(supplement.id, !checked) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = checked, onCheckedChange = { onToggle(supplement.id, it) })
                    Column {
                        Text(
                            supplement.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(supplement.dose, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun fmt(value: Double): String = "%.0f".format(value)
private fun fmt1(value: Double): String = "%.1f".format(value)
private fun fmtQty(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else "%.1f".format(value)
