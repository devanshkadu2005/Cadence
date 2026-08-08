package com.devansh.cadence.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/**
 * One set's input row. All text state is local to this composable, so typing in
 * one set never recomposes the surrounding exercise list — the main jank risk on
 * this screen.
 *
 * A logged set collapses to a summary with two actions: untick (back to editing)
 * and delete (remove the row entirely).
 */
@Composable
fun SetRow(
    setNumber: Int,
    loggedReps: Int?,
    loggedWeightKg: Double?,
    onCommit: (reps: Int, weightKg: Double) -> Unit,
    onUntick: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val isLogged = loggedReps != null && loggedWeightKg != null

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (isLogged) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        if (isLogged) {
            LoggedSetRow(
                setNumber = setNumber,
                reps = loggedReps,
                weightKg = loggedWeightKg,
                onUntick = onUntick,
                onDelete = onDelete,
            )
        } else {
            EditableSetRow(
                setNumber = setNumber,
                onCommit = onCommit,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun LoggedSetRow(
    setNumber: Int,
    reps: Int,
    weightKg: Double,
    onUntick: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "Set $setNumber",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.width(56.dp),
        )
        Text(
            text = "$reps reps  ·  ${formatWeight(weightKg)} kg",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onUntick) {
            Icon(
                Icons.Outlined.Close,
                contentDescription = "Undo set $setNumber and edit",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete set $setNumber",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun EditableSetRow(
    setNumber: Int,
    onCommit: (reps: Int, weightKg: Double) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val haptics = LocalHapticFeedback.current
    var repsText by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "Set $setNumber",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(56.dp),
        )
        OutlinedTextField(
            value = repsText,
            onValueChange = { repsText = it.filter(Char::isDigit).take(3) },
            label = { Text("Reps") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(88.dp),
        )
        Spacer(Modifier.width(8.dp))
        OutlinedTextField(
            value = weightText,
            onValueChange = { new -> weightText = new.filter { it.isDigit() || it == '.' }.take(6) },
            label = { Text("kg") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.width(88.dp),
        )
        IconButton(
            onClick = {
                val reps = repsText.toIntOrNull()
                val weight = weightText.toDoubleOrNull()
                if (reps != null && weight != null) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCommit(reps, weight)
                }
            },
        ) {
            Icon(
                Icons.Filled.Check,
                contentDescription = "Log set $setNumber",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove set $setNumber",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

internal fun formatWeight(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
