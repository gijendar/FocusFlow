package com.focusflow.app.ui.screens.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusflow.app.ui.theme.*
import com.focusflow.app.utils.PermissionHelper

private val AVATARS = listOf(
    "🧑","👩","🧔","👱","🧑‍💻","👩‍💻","🧑‍🎓","👨‍🚀",
    "🦸","🧙","🥷","🤖","🦊","🐺","🦁","🐉"
)

@Composable
fun SettingsScreen(vm: SettingsViewModel = hiltViewModel(), onBack: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    val ctx = LocalContext.current

    // Name edit dialog
    if (s.showNameDialog) {
        AlertDialog(
            onDismissRequest = vm::hideNameEdit,
            title = { Text("Edit Name") },
            text = {
                OutlinedTextField(
                    value = s.newName,
                    onValueChange = vm::setNewName,
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FocusPrimary)
                )
            },
            confirmButton = {
                TextButton(onClick = vm::saveName) {
                    Text("Save", color = FocusPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::hideNameEdit) { Text("Cancel") }
            }
        )
    }

    // Reset confirmation dialog
    if (s.showResetDialog) {
        AlertDialog(
            onDismissRequest = vm::hideReset,
            title = { Text("Reset All Data?") },
            text = { Text("This will erase all your sessions, goals, coins, XP and streak. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = vm::resetAllData) {
                    Text("Reset", color = FocusAccent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::hideReset) { Text("Cancel") }
            }
        )
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Top bar
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
            Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

            // ── Profile card ────────────────────────────────────────────────
            ProfileCard(
                name   = s.profile?.displayName ?: "Focus Hero",
                avatar = AVATARS.getOrElse(s.profile?.avatarIndex ?: 0) { "🧑" },
                level  = s.profile?.level ?: 1,
                onEditName   = vm::showNameEdit,
                onAvatarPick = vm::setAvatar
            )

            Spacer(Modifier.height(8.dp))

            // ── Appearance ──────────────────────────────────────────────────
            SectionHeader("Appearance")
            ToggleRow(Icons.Default.DarkMode, "Dark Mode", "Switch between dark and light theme", s.isDarkMode, vm::setDarkMode)

            // ── Focus Defaults ───────────────────────────────────────────────
            SectionHeader("Focus Defaults")
            SliderRow(
                icon   = Icons.Default.Timer,
                title  = "Focus Duration",
                value  = s.focusDurationMin.toFloat(),
                range  = 5f..120f,
                steps  = 22,
                label  = "${s.focusDurationMin} min",
                onValueChange = { vm.setFocusDuration(it.toInt()) }
            )
            SliderRow(
                icon   = Icons.Default.HourglassEmpty,
                title  = "Break Duration",
                value  = s.breakDurationMin.toFloat(),
                range  = 1f..30f,
                steps  = 28,
                label  = "${s.breakDurationMin} min",
                onValueChange = { vm.setBreakDuration(it.toInt()) }
            )

            // ── Daily Goals ──────────────────────────────────────────────────
            SectionHeader("Daily Goals")
            SliderRow(
                icon   = Icons.Default.PhoneAndroid,
                title  = "Screen Time Limit",
                value  = s.screenGoalHours,
                range  = 0.5f..12f,
                steps  = 22,
                label  = "${"%.1f".format(s.screenGoalHours)} h",
                onValueChange = { vm.setScreenGoal(it) }
            )
            SliderRow(
                icon   = Icons.Default.FlashOn,
                title  = "Focus Time Goal",
                value  = s.focusGoalHours,
                range  = 0.5f..8f,
                steps  = 14,
                label  = "${"%.1f".format(s.focusGoalHours)} h",
                onValueChange = { vm.setFocusGoal(it) }
            )

            // ── Notifications ────────────────────────────────────────────────
            SectionHeader("Notifications & Sound")
            ToggleRow(Icons.Default.Notifications, "Daily Reminders", "Get reminded to focus each day", s.notificationsEnabled, vm::setNotifications)
            ToggleRow(Icons.Default.VolumeUp,      "Sound Effects",   "Sounds on session complete",      s.soundEnabled,           vm::setSound)
            ToggleRow(Icons.Default.Vibration,     "Haptic Feedback", "Vibration on timer events",       s.hapticEnabled,           vm::setHaptic)

            // ── Permissions ──────────────────────────────────────────────────
            SectionHeader("Permissions")
            PermissionRow(
                icon    = Icons.Default.BarChart,
                title   = "Usage Access",
                desc    = "Required to track screen time",
                granted = PermissionHelper.hasUsageStatsPermission(ctx),
                onClick = { PermissionHelper.openUsageStats(ctx) }
            )
            PermissionRow(
                icon    = Icons.Default.Fullscreen,
                title   = "Display Over Apps",
                desc    = "Required to show blocking screen",
                granted = PermissionHelper.hasOverlayPermission(ctx),
                onClick = { PermissionHelper.openOverlay(ctx) }
            )
            PermissionRow(
                icon    = Icons.Default.Accessible,
                title   = "Accessibility Service",
                desc    = "Required to block apps during focus",
                granted = PermissionHelper.hasAccessibilityPermission(ctx),
                onClick = { PermissionHelper.openAccessibility(ctx) }
            )

            // ── Danger zone ──────────────────────────────────────────────────
            SectionHeader("Data")
            DangerRow(
                icon  = Icons.Default.Delete,
                title = "Reset All Data",
                desc  = "Erase sessions, goals, coins and streak",
                onClick = vm::showReset
            )

            Spacer(Modifier.height(40.dp))
        }
    }
}

// ── Profile card ─────────────────────────────────────────────────────────────

@Composable
private fun ProfileCard(
    name: String,
    avatar: String,
    level: Int,
    onEditName: () -> Unit,
    onAvatarPick: (Int) -> Unit
) {
    var showAvatarPicker by remember { mutableStateOf(false) }

    Card(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Avatar tap-to-change
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(FocusPrimary.copy(.3f), FocusSecondary.copy(.3f))))
                        .border(2.dp, FocusPrimary, CircleShape)
                        .clickable { showAvatarPicker = !showAvatarPicker },
                    contentAlignment = Alignment.Center
                ) {
                    Text(avatar, fontSize = 32.sp)
                }
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Level $level", style = MaterialTheme.typography.bodySmall, color = FocusPrimary)
                }
                IconButton(onClick = onEditName) {
                    Icon(Icons.Default.Edit, "Edit name", tint = MaterialTheme.colorScheme.onSurface.copy(.5f))
                }
            }

            // Avatar grid (shown when tapped)
            if (showAvatarPicker) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(.15f))
                Text("Choose Avatar", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(.5f))
                val rows = AVATARS.chunked(8)
                rows.forEachIndexed { rowIdx, row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEachIndexed { colIdx, em ->
                            val idx = rowIdx * 8 + colIdx
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (em == avatar) FocusPrimary.copy(.2f) else Color.Transparent)
                                    .clickable {
                                        onAvatarPick(idx)
                                        showAvatarPicker = false
                                    },
                                contentAlignment = Alignment.Center
                            ) { Text(em, fontSize = 22.sp) }
                        }
                    }
                }
            }
        }
    }
}

// ── Reusable row types ────────────────────────────────────────────────────────

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = FocusPrimary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
        letterSpacing = 0.8.sp
    )
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, null, tint = FocusPrimary, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(.5f))
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedTrackColor = FocusPrimary, checkedThumbColor = Color.White)
        )
    }
}

@Composable
private fun SliderRow(
    icon: ImageVector,
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    label: String,
    onValueChange: (Float) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, null, tint = FocusPrimary, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f))
            Text(label, style = MaterialTheme.typography.labelLarge,
                color = FocusPrimary, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(thumbColor = FocusPrimary, activeTrackColor = FocusPrimary)
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    desc: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, null, tint = if (granted) FocusSecondary else FocusPrimary, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(desc, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(.5f))
        }
        if (granted) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(FocusSecondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        } else {
            Text("Grant →", style = MaterialTheme.typography.labelLarge,
                color = FocusPrimary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DangerRow(
    icon: ImageVector,
    title: String,
    desc: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(FocusAccent.copy(.08f))
            .border(1.dp, FocusAccent.copy(.3f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, null, tint = FocusAccent, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium, color = FocusAccent)
            Text(desc, style = MaterialTheme.typography.bodySmall,
                color = FocusAccent.copy(.6f))
        }
        Icon(Icons.Default.ChevronRight, null, tint = FocusAccent.copy(.6f))
    }
}
