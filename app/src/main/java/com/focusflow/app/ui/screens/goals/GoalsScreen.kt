package com.focusflow.app.ui.screens.goals

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusflow.app.data.local.entity.GoalEntity
import com.focusflow.app.ui.theme.*
import com.focusflow.app.utils.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(vm: GoalsViewModel = hiltViewModel(), onBack: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()

    if (s.showAddSheet) {
        AddGoalSheet(
            state = s,
            onTitle = vm::setTitle,
            onType = vm::setType,
            onTargetHours = vm::setTargetHours,
            onTargetSessions = vm::setTargetSessions,
            onSave = vm::addGoal,
            onDismiss = vm::hideAdd
        )
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
            Text("Goals", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = vm::showAdd) {
                Icon(Icons.Default.Add, "Add goal", tint = FocusPrimary)
            }
        }

        if (s.goals.isEmpty()) {
            EmptyGoals(onAdd = vm::showAdd)
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(s.goals, key = { it.id }) { goal ->
                    GoalCard(goal = goal, onDelete = { vm.deleteGoal(goal) })
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun EmptyGoals(onAdd: () -> Unit) {
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("🎯", fontSize = 56.sp)
            Text("No Goals Yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Set daily goals to track your progress\nand build better habits.",
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground.copy(.55f))
            Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = FocusPrimary), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Your First Goal", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun GoalCard(goal: GoalEntity, onDelete: () -> Unit) {
    val progress = if (goal.targetValue > 0) (goal.currentValue.toFloat() / goal.targetValue).coerceIn(0f, 1f) else 0f
    val animP by animateFloatAsState(progress, tween(800, easing = FastOutSlowInEasing), label = "gp")
    val isDone = progress >= 1f

    val color = when (goal.type) {
        "SCREEN_TIME"    -> FocusAccent
        "FOCUS_SESSIONS" -> FocusPrimary
        "FOCUS_TIME"     -> FocusSecondary
        else             -> FocusGold
    }
    val emoji = when (goal.type) {
        "SCREEN_TIME"    -> "📱"
        "FOCUS_SESSIONS" -> "🍅"
        "FOCUS_TIME"     -> "⏱"
        else             -> "🎯"
    }

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (isDone) color.copy(.1f) else MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        border = if (isDone) BorderStroke(1.dp, color.copy(.4f)) else null
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(emoji, fontSize = 22.sp)
                    Column {
                        Text(goal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(goal.repeatType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.45f))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isDone) Text("✅", fontSize = 18.sp)
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.onSurface.copy(.35f), modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Progress bar
            LinearProgressIndicator(
                progress = { animP },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = color,
                trackColor = MaterialTheme.colorScheme.outline.copy(.18f)
            )

            // Current vs target
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val curStr = if (goal.unit == "MS") DateUtils.formatDurationHuman(goal.currentValue) else "${goal.currentValue}"
                val tgtStr = if (goal.unit == "MS") DateUtils.formatDurationHuman(goal.targetValue)  else "${goal.targetValue}"
                Text("$curStr / $tgtStr", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(.6f))
                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = color)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGoalSheet(
    state: GoalsState,
    onTitle: (String) -> Unit,
    onType: (String) -> Unit,
    onTargetHours: (Float) -> Unit,
    onTargetSessions: (Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("New Goal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            // Type selector
            val types = listOf("SCREEN_TIME" to "📱 Screen Time", "FOCUS_SESSIONS" to "🍅 Sessions", "FOCUS_TIME" to "⏱ Focus Time")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                types.forEach { (t, label) ->
                    val sel = state.newType == t
                    FilterChip(
                        selected = sel,
                        onClick = { onType(t) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FocusPrimary, selectedLabelColor = Color.White)
                    )
                }
            }

            // Title
            OutlinedTextField(
                value = state.newTitle, onValueChange = onTitle,
                label = { Text("Goal title (optional)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FocusPrimary)
            )

            // Target
            if (state.newType == "FOCUS_SESSIONS") {
                Text("Target: ${state.newTargetSessions} sessions", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Slider(value = state.newTargetSessions.toFloat(), onValueChange = { onTargetSessions(it.toInt()) },
                    valueRange = 1f..20f, steps = 18,
                    colors = SliderDefaults.colors(thumbColor = FocusPrimary, activeTrackColor = FocusPrimary))
            } else {
                Text("Target: ${state.newTargetHours}h", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Slider(value = state.newTargetHours, onValueChange = onTargetHours,
                    valueRange = 0.5f..12f, steps = 22,
                    colors = SliderDefaults.colors(thumbColor = FocusPrimary, activeTrackColor = FocusPrimary))
            }

            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FocusPrimary),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Save Goal", fontWeight = FontWeight.SemiBold) }
        }
    }
}
