package com.devansh.cadence.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devansh.cadence.data.HomeData
import com.devansh.cadence.domain.MuscleGroup
import com.devansh.cadence.ui.components.MuscleMap
import com.devansh.cadence.ui.theme.GlassCard
import com.devansh.cadence.ui.theme.InnerShape
import com.devansh.cadence.ui.theme.Motion

@Composable
fun WidgetCard(
    title: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = isSystemInDarkTheme()
    GlassCard(modifier = modifier, dark = dark) {
        if (title != null) {
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
        }
        content()
    }
}

// ---------------------------------------------------------------------------

@Composable
fun CalorieRingWidget(data: HomeData, modifier: Modifier = Modifier) {
    val target = data.target.calories.coerceAtLeast(1)
    val fraction = (data.eaten.calories.toFloat() / target).coerceIn(0f, 1f)
    val sweep by animateFloatAsState(fraction, Motion.sweep(), label = "kcal-sweep")
    val shown by animateIntAsState(data.eaten.calories, Motion.counter(), label = "kcal-count")

    val track = MaterialTheme.colorScheme.surfaceVariant
    val accent = MaterialTheme.colorScheme.primary

    WidgetCard("Calories", modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 14.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = track,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * sweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$shown", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "kcal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.size(20.dp))

            Column {
                Text(
                    "of ${data.target.calories}",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${data.mealsLogged} of ${data.mealsPlanned} meals logged",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                val remaining = (data.target.calories - data.eaten.calories).coerceAtLeast(0)
                Text(
                    if (remaining > 0) "$remaining kcal to go" else "Target reached",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun MacroBarsWidget(data: HomeData, modifier: Modifier = Modifier) {
    WidgetCard("Macros", modifier) {
        MacroBar("Protein", data.eaten.proteinG, data.target.proteinG)
        Spacer(Modifier.height(12.dp))
        MacroBar("Carbs", data.eaten.carbsG, data.target.carbsG)
        Spacer(Modifier.height(12.dp))
        MacroBar("Fat", data.eaten.fatG, data.target.fatG)
    }
}

@Composable
private fun MacroBar(label: String, value: Double, target: Double) {
    val fraction = if (target <= 0) 0f else (value / target).toFloat().coerceIn(0f, 1f)
    val animated by animateFloatAsState(fraction, Motion.sweep(), label = "macro-$label")

    Column {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${"%.0f".format(value)} / ${"%.0f".format(target)} g",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(animated)
                    .height(8.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
    }
}

@Composable
fun TodayWorkoutWidget(
    data: HomeData,
    onOpenGym: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WidgetCard("Today's workout", modifier.clickable { onOpenGym() }) {
        val session = data.todaySession
        if (session == null) {
            Text("Nothing started", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "Tap to pick a split and begin",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(session.name, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${data.todaySetCount} sets" + if (data.isDraft) " · in progress" else " · saved",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (data.isDraft) {
                    Surface(
                        shape = InnerShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            "RESUME",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MuscleRecoveryWidget(data: HomeData, modifier: Modifier = Modifier) {
    WidgetCard("Muscles worked today", modifier) {
        if (data.muscleIntensity.isEmpty()) {
            Text(
                "No sets logged yet today.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            MuscleMap(
                worked = data.muscleIntensity.keys,
                intensity = data.muscleIntensity,
            )
        }
    }
}

@Composable
fun WeeklyActivityWidget(data: HomeData, modifier: Modifier = Modifier) {
    val peak = (data.weeklySessions.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    WidgetCard("This week", modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(90.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            data.weeklySessions.forEach { (date, count) ->
                val fraction = count.toFloat() / peak
                val animated by animateFloatAsState(fraction, Motion.sweep(), label = "bar-$date")
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        Modifier
                            .width(22.dp)
                            .height((8 + 62 * animated).dp)
                            .background(
                                if (count > 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                RoundedCornerShape(8.dp),
                            ),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        dayInitial(date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun SupplementsWidget(
    data: HomeData,
    onToggle: (Long, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    WidgetCard("Supplements", modifier) {
        if (data.supplements.isEmpty()) {
            Text(
                "None set up",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            data.supplements.forEach { supplement ->
                val checked = supplement.id in data.supplementsTaken
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(supplement.id, !checked) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = checked, onCheckedChange = { onToggle(supplement.id, it) })
                    Text(supplement.name, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun BudgetWidget(data: HomeData, modifier: Modifier = Modifier) {
    val today by animateIntAsState(data.spentToday.toInt(), Motion.counter(), label = "spend")
    WidgetCard("Spending", modifier) {
        Text("₹$today", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(2.dp))
        Text(
            "today",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "₹${"%.0f".format(data.spentThisMonth)} this month",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun StreakWidget(data: HomeData, modifier: Modifier = Modifier) {
    WidgetCard("Streak", modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.LocalFireDepartment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.size(8.dp))
            Text("${data.streakDays}", style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            if (data.streakDays == 1) "day logged" else "days logged",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun QuickActionsWidget(
    onLogMeal: () -> Unit,
    onStartWorkout: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WidgetCard("Quick actions", modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickAction("Log meal", Icons.Filled.Restaurant, Modifier.weight(1f), onLogMeal)
            QuickAction("Workout", Icons.Filled.FitnessCenter, Modifier.weight(1f), onStartWorkout)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickAction("Expense", Icons.Filled.AccountBalanceWallet, Modifier.weight(1f), onAddExpense)
            QuickAction("Add food", Icons.Filled.Add, Modifier.weight(1f), onOpenSettings)
        }
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = InnerShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        }
    }
}

private fun dayInitial(isoDate: String): String = runCatching {
    java.time.LocalDate.parse(isoDate)
        .dayOfWeek
        .getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault())
}.getOrDefault("")
