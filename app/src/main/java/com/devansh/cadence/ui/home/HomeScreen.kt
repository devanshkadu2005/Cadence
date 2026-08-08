package com.devansh.cadence.ui.home

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.devansh.cadence.CadenceApplication
import com.devansh.cadence.data.HomeData
import com.devansh.cadence.data.HomeWidgetConfig
import com.devansh.cadence.domain.HomeWidgetType
import com.devansh.cadence.ui.simpleViewModel
import com.devansh.cadence.ui.theme.Motion
import java.io.File
import java.time.LocalTime
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    onOpenMeals: () -> Unit,
    onOpenGym: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val app = LocalContext.current.applicationContext as CadenceApplication
    val viewModel = simpleViewModel { HomeViewModel(app.repository) }

    // Collected once here and passed down. Previously each widget collected the
    // same flow independently, which meant nine subscriptions and nine
    // recomposition scopes waking on every emission.
    val data by viewModel.data.collectAsStateWithLifecycle()
    val widgets by viewModel.widgets.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()

    var editing by remember { mutableStateOf(false) }

    val visible = remember(widgets, editing) {
        if (editing) widgets else widgets.filter { it.isVisible }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            HomeHeader(
                name = profile?.displayName ?: "there",
                photoPath = profile?.photoPath,
                subtitle = subtitleFor(data.mealsLogged, data.todaySession?.name, data.todaySetCount),
                editing = editing,
                onToggleEdit = { editing = !editing },
                onOpenProfile = onOpenSettings,
            )
        }

        itemsIndexed(items = visible, key = { _, config -> config.id }) { index, config ->
            val type = HomeWidgetType.fromName(config.widgetType)
            if (type != null) {
                EntranceStagger(index = index) {
                    WidgetSlot(
                        config = config,
                        editing = editing,
                        onMoveUp = { viewModel.move(config, up = true) },
                        onMoveDown = { viewModel.move(config, up = false) },
                        onToggleVisible = { viewModel.setVisible(config, !config.isVisible) },
                    ) {
                        RenderWidget(
                            type = type,
                            data = data,
                            onToggleSupplement = viewModel::toggleSupplement,
                            onOpenMeals = onOpenMeals,
                            onOpenGym = onOpenGym,
                            onOpenBudget = onOpenBudget,
                            onOpenSettings = onOpenSettings,
                        )
                    }
                }
            }
        }

        if (editing) {
            item(key = "reset") {
                TextButton(
                    onClick = { viewModel.resetLayout() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Reset to default layout") }
            }
        }
    }
}

/** Fades and lifts each card in, offset by its position in the list. */
@Composable
private fun EntranceStagger(index: Int, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(
            durationMillis = 320,
            delayMillis = (index.coerceAtMost(6)) * Motion.STAGGER_STEP,
        ),
        label = "entrance",
    )

    Box(
        Modifier
            .alpha(progress)
            .offset { IntOffset(0, ((1f - progress) * 28f).roundToInt()) },
    ) {
        content()
    }
}

@Composable
private fun RenderWidget(
    type: HomeWidgetType,
    data: HomeData,
    onToggleSupplement: (Long, Boolean) -> Unit,
    onOpenMeals: () -> Unit,
    onOpenGym: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    when (type) {
        HomeWidgetType.CALORIE_RING -> CalorieRingWidget(data)
        HomeWidgetType.MACRO_BARS -> MacroBarsWidget(data)
        HomeWidgetType.TODAY_WORKOUT -> TodayWorkoutWidget(data, onOpenGym)
        HomeWidgetType.MUSCLE_RECOVERY -> MuscleRecoveryWidget(data)
        HomeWidgetType.WEEKLY_ACTIVITY -> WeeklyActivityWidget(data)
        HomeWidgetType.SUPPLEMENTS -> SupplementsWidget(data, onToggleSupplement)
        HomeWidgetType.BUDGET_TODAY -> BudgetWidget(data)
        HomeWidgetType.STREAK -> StreakWidget(data)
        HomeWidgetType.QUICK_ACTIONS -> QuickActionsWidget(
            onLogMeal = onOpenMeals,
            onStartWorkout = onOpenGym,
            onAddExpense = onOpenBudget,
            onOpenSettings = onOpenSettings,
        )
    }
}

/**
 * Edit-mode chrome. Reordering uses explicit up/down controls rather than free
 * drag — drag-reorder inside a LazyColumn is fiddly and arrows are unambiguous
 * on a phone.
 */
@Composable
private fun WidgetSlot(
    config: HomeWidgetConfig,
    editing: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleVisible: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (editing) 0.97f else 1f,
        animationSpec = Motion.standard(),
        label = "slot-scale",
    )

    Column(
        Modifier
            .fillMaxWidth()
            .scale(scale)
            .animateContentSize(Motion.sizeSpring),
    ) {
        Box(Modifier.alpha(if (editing && !config.isVisible) 0.4f else 1f)) {
            content()
        }

        if (editing) {
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleVisible) {
                    Icon(
                        if (config.isVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = if (config.isVisible) "Hide widget" else "Show widget",
                    )
                }
                IconButton(onClick = onMoveUp) {
                    Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Move up")
                }
                IconButton(onClick = onMoveDown) {
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Move down")
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    name: String,
    photoPath: String?,
    subtitle: String,
    editing: Boolean,
    onToggleEdit: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "${greeting()}, $name",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        IconButton(onClick = onToggleEdit) {
            Icon(
                if (editing) Icons.Filled.Check else Icons.Filled.Tune,
                contentDescription = if (editing) "Done editing" else "Customise home",
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        // Settings lives behind this avatar rather than in the nav bar.
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable { onOpenProfile() },
            contentAlignment = Alignment.Center,
        ) {
            if (photoPath != null) {
                AsyncImage(
                    model = if (photoPath.startsWith("http")) photoPath else File(photoPath),
                    contentDescription = "Profile and settings",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp),
                )
            } else {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = "Profile and settings",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

private fun greeting(): String = runCatching {
    when (LocalTime.now().hour) {
        in 5..11 -> "Morning"
        in 12..16 -> "Afternoon"
        in 17..21 -> "Evening"
        else -> "Hi"
    }
}.getOrDefault("Hi")

private fun subtitleFor(mealsLogged: Int, splitName: String?, sets: Int): String {
    val parts = mutableListOf<String>()
    if (mealsLogged > 0) parts.add("$mealsLogged meal${if (mealsLogged == 1) "" else "s"} logged")
    if (splitName != null && sets > 0) parts.add("$splitName · $sets sets")
    return if (parts.isEmpty()) "Nothing logged yet today" else parts.joinToString(" · ")
}
