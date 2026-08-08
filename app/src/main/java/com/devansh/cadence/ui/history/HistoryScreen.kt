package com.devansh.cadence.ui.history

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devansh.cadence.CadenceApplication
import com.devansh.cadence.data.DayRecord
import com.devansh.cadence.data.toMacros
import com.devansh.cadence.ui.components.MuscleMap
import com.devansh.cadence.ui.simpleViewModel
import com.devansh.cadence.util.formatDisplayDate

@Composable
fun HistoryScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as CadenceApplication
    val viewModel = simpleViewModel { HistoryViewModel(app.repository) }
    val days by viewModel.days.collectAsStateWithLifecycle()

    if (days.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Nothing logged yet. Meals, workouts and spending will show up here.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(32.dp),
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = days, key = { it.date }) { day -> DayCard(day) }
    }
}

@Composable
private fun DayCard(day: DayRecord) {
    var expanded by remember { mutableStateOf(false) }
    val macros = remember(day) { day.macros }
    val muscles = remember(day) { day.muscleGroups }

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
                formatDisplayDate(day.date),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(summaryLine(day), style = MaterialTheme.typography.bodyMedium)

            if (expanded) {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(16.dp))

                if (day.meals.isNotEmpty()) {
                    SectionTitle("Meals — ${macros.calories} kcal")
                    day.meals.forEach { meal ->
                        val m = meal.items.toMacros()
                        Text(
                            "${meal.log.name} — ${m.calories} kcal " +
                                "(P ${fmt(m.proteinG)} · C ${fmt(m.carbsG)} · F ${fmt(m.fatG)})",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (day.supplementsTaken.isNotEmpty()) {
                    SectionTitle("Supplements")
                    Text(day.supplementsTaken.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                }

                day.session?.let { session ->
                    SectionTitle("Workout — ${session.name}")
                    day.exercises.forEach { exercise ->
                        val sets = exercise.sets.joinToString(", ") {
                            "${it.reps}×${formatWeight(it.weightKg)}kg"
                        }
                        Text(
                            "${exercise.exercise.exerciseName}: " +
                                if (sets.isEmpty()) "no sets logged" else sets,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (muscles.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Muscles worked",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(8.dp))
                        MuscleMap(worked = muscles)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            muscles.joinToString(", ") { it.label },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (day.expenses.isNotEmpty()) {
                    SectionTitle("Expenses — ₹${"%.2f".format(day.totalSpent)}")
                    day.expenses.forEach { expense ->
                        Text(
                            "${expense.description} — ₹${"%.2f".format(expense.amount)}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp),
    )
}

private fun summaryLine(day: DayRecord): String {
    val parts = mutableListOf<String>()
    if (day.meals.isNotEmpty()) parts.add("${day.macros.calories} kcal")
    day.session?.let { parts.add(it.name) }
    if (day.expenses.isNotEmpty()) parts.add("₹${"%.0f".format(day.totalSpent)} spent")
    return if (parts.isEmpty()) "No activity logged" else parts.joinToString(" · ")
}

private fun fmt(value: Double): String = "%.0f".format(value)

private fun formatWeight(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
