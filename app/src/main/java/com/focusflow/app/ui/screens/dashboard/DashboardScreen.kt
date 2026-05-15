package com.focusflow.app.ui.screens.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusflow.app.data.local.entity.AppUsageEntity
import com.focusflow.app.ui.theme.*
import com.focusflow.app.utils.DateUtils
import java.util.Calendar

@Composable
fun DashboardScreen(
    onFocus: () -> Unit,
    onAnalytics: () -> Unit,
    onGoals: () -> Unit,
    onRewards: () -> Unit,
    onSettings: () -> Unit,
    vm: DashboardViewModel = hiltViewModel()
) {
    val s by vm.state.collectAsStateWithLifecycle()

    val alpha by animateFloatAsState(
        targetValue = if (s.loading) 0f else 1f,
        animationSpec = tween(500),
        label = "alpha"
    )

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().graphicsLayer(alpha = alpha),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item { Header(s, onRewards, onSettings) }
            item { MotivationalBanner(s.message) }
            if (s.activeSession != null) {
                item { ActiveSessionBanner(onClick = onFocus) }
            }
            item { StatsRow(s) }
            item { ScoreCard(s.score, onAnalytics) }
            if (s.weeklyData.isNotEmpty()) {
                item { WeeklyBarChart(s.weeklyData) }
            }
            item { QuickActions(onFocus, onAnalytics, onGoals) }
            if (s.topApps.isNotEmpty()) {
                item { TopAppsSection(s.topApps, onAnalytics) }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

// ── Header ──────────────────────────────────────────────────────────────────

@Composable
private fun Header(s: DashboardState, onRewards: () -> Unit, onSettings: () -> Unit) {
    val avatars = listOf("🧑","👩","🧔","👱","🧑‍💻","👩‍💻","🧑‍🎓","👨‍🚀","🦸","🧙","🥷","🤖","🦊","🐺","🦁","🐉")
    val avatar  = avatars.getOrElse(s.profile?.avatarIndex ?: 0) { "🧑" }
    val name    = s.profile?.displayName ?: "Focus Hero"
    val coins   = s.profile?.coins ?: 0
    val level   = s.profile?.level ?: 1
    val streak  = s.profile?.currentStreak ?: 0

    Box(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(FocusPrimary.copy(alpha = 0.12f), Color.Transparent)))
            .padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Avatar
                    Box(
                        Modifier.size(48.dp).clip(CircleShape)
                            .background(Brush.linearGradient(listOf(FocusPrimary.copy(.25f), FocusSecondary.copy(.25f))))
                            .border(1.5.dp, FocusPrimary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text(avatar, fontSize = 24.sp) }
                    Column {
                        Text(greet(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground.copy(.5f))
                        Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Chip("🪙 $coins", onClick = onRewards)
                    Chip("LVL $level", gradient = true)
                    IconButton(onClick = onSettings, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Settings, null, tint = MaterialTheme.colorScheme.onSurface.copy(.6f), modifier = Modifier.size(20.dp))
                    }
                }
            }
            if (streak > 0) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("🔥", fontSize = 16.sp)
                    Text("$streak-day streak", style = MaterialTheme.typography.labelLarge, color = StreakOrange, fontWeight = FontWeight.SemiBold)
                    Text("• Keep it alive!", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.45f))
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String, onClick: (() -> Unit)? = null, gradient: Boolean = false) {
    val mod = if (onClick != null) Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick) else Modifier.clip(RoundedCornerShape(20.dp))
    Box(
        modifier = mod
            .background(
                if (gradient) Brush.linearGradient(listOf(FocusPrimary, FocusPrimaryDark))
                else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
            color = if (gradient) Color.White else MaterialTheme.colorScheme.onSurface)
    }
}

// ── Banner ───────────────────────────────────────────────────────────────────

@Composable
private fun MotivationalBanner(msg: String) {
    var vis by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vis = true }
    AnimatedVisibility(vis, enter = slideInVertically(tween(400, 100), { -30 }) + fadeIn(tween(400, 100))) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(FocusPrimary.copy(.18f), FocusSecondary.copy(.1f))))
                .border(1.dp, Brush.horizontalGradient(listOf(FocusPrimary.copy(.3f), FocusSecondary.copy(.3f))), RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 11.dp)
        ) {
            Text(msg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ActiveSessionBanner(onClick: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "pulse")
    val pa by inf.animateFloat(0.4f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pa")
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = FocusPrimary.copy(.13f)),
        border = BorderStroke(1.dp, FocusPrimary.copy(.5f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(FocusPrimary.copy(pa)))
            Column(Modifier.weight(1f)) {
                Text("Focus Session Active", style = MaterialTheme.typography.titleSmall, color = FocusPrimary, fontWeight = FontWeight.SemiBold)
                Text("Tap to return", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(.55f))
            }
            Icon(Icons.Default.ChevronRight, null, tint = FocusPrimary)
        }
    }
}

// ── Stats Row ────────────────────────────────────────────────────────────────

@Composable
private fun StatsRow(s: DashboardState) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard(
            Modifier.weight(1f), "Screen Time",
            DateUtils.formatDurationHuman(s.screenMs),
            "/ ${DateUtils.formatDurationHuman(s.screenGoalMs)}",
            (s.screenMs.toFloat() / s.screenGoalMs.coerceAtLeast(1)).coerceIn(0f,1f),
            if (s.screenMs > s.screenGoalMs) FocusAccent else FocusSecondary,
            Icons.Default.PhoneAndroid
        )
        StatCard(
            Modifier.weight(1f), "Focus Time",
            DateUtils.formatDurationHuman(s.focusMs),
            "/ ${DateUtils.formatDurationHuman(s.focusGoalMs)}",
            (s.focusMs.toFloat() / s.focusGoalMs.coerceAtLeast(1)).coerceIn(0f,1f),
            FocusPrimary, Icons.Default.Timer
        )
    }
}

@Composable
private fun StatCard(modifier: Modifier, title: String, value: String, sub: String, progress: Float, color: Color, icon: ImageVector) {
    val animP by animateFloatAsState(progress, tween(900, easing = FastOutSlowInEasing), label = "sp")
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(0.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(.55f))
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            LinearProgressIndicator(
                progress = { animP },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                color = color,
                trackColor = MaterialTheme.colorScheme.outline.copy(.18f)
            )
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(.38f))
        }
    }
}

// ── Score Card ───────────────────────────────────────────────────────────────

@Composable
private fun ScoreCard(score: Int, onClick: () -> Unit) {
    val animScore by animateIntAsState(score, tween(1100, easing = FastOutSlowInEasing), label = "sc")
    val color = when {
        score >= 75 -> FocusSecondary
        score >= 45 -> FocusGold
        else -> FocusAccent
    }
    val label = when {
        score >= 75 -> "Excellent 🌟"
        score >= 45 -> "Good 💪"
        else -> "Build momentum 🎯"
    }
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(FocusPrimary.copy(.28f), FocusSecondary.copy(.28f))))
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { animScore / 100f },
                    modifier = Modifier.size(70.dp),
                    strokeWidth = 6.dp, color = color,
                    trackColor = MaterialTheme.colorScheme.outline.copy(.15f),
                    strokeCap = StrokeCap.Round
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$animScore", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
                    Text("/100", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.45f))
                }
            }
            Column(Modifier.weight(1f)) {
                Text("Productivity Score", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(.6f))
                Spacer(Modifier.height(4.dp))
                Text("See full analytics →", style = MaterialTheme.typography.labelSmall, color = FocusPrimary)
            }
        }
    }
}

// ── Weekly Bar Chart ──────────────────────────────────────────────────────────

@Composable
private fun WeeklyBarChart(data: List<Pair<String, Long>>) {
    val maxMs = data.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1L
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("This Week", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().height(90.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                data.forEach { (day, ms) ->
                    val frac = ms.toFloat() / maxMs
                    val animH by animateFloatAsState(frac, tween(700, easing = FastOutSlowInEasing), label = "bh")
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.weight(1f)) {
                        Box(
                            Modifier.fillMaxWidth(.65f).fillMaxHeight(animH.coerceAtLeast(0.04f))
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(Brush.verticalGradient(
                                    if (frac > 0.85f) listOf(FocusAccent, FocusAccent)
                                    else listOf(FocusPrimary, FocusPrimaryDark)
                                ))
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                data.forEach { (day, _) ->
                    Text(day, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.5f), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

// ── Quick Actions ─────────────────────────────────────────────────────────────

@Composable
private fun QuickActions(onFocus: () -> Unit, onAnalytics: () -> Unit, onGoals: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Quick Actions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Button(
            onClick = onFocus,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FocusPrimary),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.PlayArrow, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Start Focus Session", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onAnalytics, modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(.3f))
            ) { Icon(Icons.Default.BarChart, null, Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)); Text("Analytics", style = MaterialTheme.typography.labelLarge) }
            OutlinedButton(
                onClick = onGoals, modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(.3f))
            ) { Icon(Icons.Default.Flag, null, Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)); Text("Goals", style = MaterialTheme.typography.labelLarge) }
        }
    }
}

// ── Top Apps ──────────────────────────────────────────────────────────────────

@Composable
private fun TopAppsSection(apps: List<AppUsageEntity>, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Top Apps Today", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            TextButton(onClick) { Text("See all →", style = MaterialTheme.typography.labelLarge, color = FocusPrimary) }
        }
        val maxMs = apps.maxOfOrNull { it.totalTimeMs } ?: 1L
        apps.take(5).forEach { AppRow(it, maxMs) }
    }
}

@Composable
private fun AppRow(app: AppUsageEntity, maxMs: Long) {
    val frac = (app.totalTimeMs.toFloat() / maxMs).coerceIn(0f, 1f)
    val animP by animateFloatAsState(frac, tween(700), label = "ap")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(9.dp))
                .background(if (app.isDistraction) FocusAccent.copy(.15f) else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(app.appName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                color = if (app.isDistraction) FocusAccent else FocusPrimary)
        }
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(app.appName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(DateUtils.formatDurationHuman(app.totalTimeMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(.55f))
            }
            Spacer(Modifier.height(3.dp))
            LinearProgressIndicator(
                progress = { animP },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                color = if (app.isDistraction) FocusAccent else FocusPrimary,
                trackColor = MaterialTheme.colorScheme.outline.copy(.15f)
            )
        }
    }
}

private fun greet(): String {
    return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good morning,"
        in 12..16 -> "Good afternoon,"
        else -> "Good evening,"
    }
}
