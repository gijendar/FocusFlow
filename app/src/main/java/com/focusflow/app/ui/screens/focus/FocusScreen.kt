package com.focusflow.app.ui.screens.focus

import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusflow.app.services.FocusForegroundService
import com.focusflow.app.ui.theme.*
import com.focusflow.app.utils.DateUtils

@Composable
fun FocusScreen(
    onBack: () -> Unit,
    onAppSelector: () -> Unit,
    vm: FocusViewModel = hiltViewModel()
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val isActive = s.timerState is FocusForegroundService.TimerState.Running
    val isPaused = s.timerState is FocusForegroundService.TimerState.Paused
    val isIdle   = s.timerState is FocusForegroundService.TimerState.Idle

    if (s.showDone) {
        SessionCompleteDialog(
            coins = s.coinsToday,
            sessions = s.sessionsToday,
            onDismiss = { vm.dismissDone(); onBack() }
        )
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Radial glow behind timer
        Box(
            Modifier.align(Alignment.TopCenter).offset(y = 80.dp).size(320.dp)
                .background(Brush.radialGradient(listOf(FocusPrimary.copy(.15f), Color.Transparent)))
        )

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            // Top bar
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
                Text("Focus", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Box(Modifier.size(48.dp)) // spacer
            }

            Spacer(Modifier.height(24.dp))

            // Mode selector (hidden when session active)
            AnimatedVisibility(!isActive && !isPaused) {
                ModeSelector(s.mode) { vm.selectMode(it) }
            }

            Spacer(Modifier.height(28.dp))

            // Big timer ring
            TimerRing(s)

            Spacer(Modifier.height(32.dp))

            // Control buttons
            TimerControls(
                isActive = isActive, isPaused = isPaused, isIdle = isIdle,
                onStart = vm::start, onPause = vm::pause,
                onResume = vm::resume, onStop = vm::stop
            )

            Spacer(Modifier.height(24.dp))

            // Blocking toggle (idle only)
            AnimatedVisibility(isIdle) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BlockingToggle(s.isBlocking, vm::toggleBlocking)
                    if (s.isBlocking) {
                        TextButton(
                            onClick = onAppSelector,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Apps, null, Modifier.size(16.dp), tint = FocusPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (s.blockedApps.isEmpty()) "Select apps to block →"
                                else "${s.blockedApps.size} apps selected →",
                                color = FocusPrimary, style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Today's stats strip
            TodayStats(s.sessionsToday, s.focusMsToday, s.coinsToday)

            // Recent sessions
            if (s.recentSessions.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                RecentSessions(s.recentSessions.take(5))
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

// ── Mode Selector ─────────────────────────────────────────────────────────────

@Composable
private fun ModeSelector(selected: SessionMode, onSelect: (SessionMode) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Choose Mode", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface.copy(.55f), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SessionMode.values().forEach { mode ->
                val sel = mode == selected
                val bg by animateColorAsState(if (sel) FocusPrimary else MaterialTheme.colorScheme.surfaceVariant, label = "mbg")
                Card(
                    Modifier.weight(1f).clickable { onSelect(mode) },
                    colors = CardDefaults.cardColors(containerColor = bg),
                    shape = RoundedCornerShape(12.dp),
                    border = if (sel) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(.2f))
                ) {
                    Column(Modifier.padding(vertical = 10.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(mode.emoji, fontSize = 18.sp)
                        Text(mode.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                            color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
                        if (mode != SessionMode.CUSTOM) {
                            Text("${mode.ms / 60_000}m", style = MaterialTheme.typography.labelSmall,
                                color = if (sel) Color.White.copy(.75f) else MaterialTheme.colorScheme.onSurface.copy(.45f))
                        }
                    }
                }
            }
        }
    }
}

// ── Timer Ring ────────────────────────────────────────────────────────────────

@Composable
private fun TimerRing(s: FocusState) {
    val ts = s.timerState
    val remaining = when (ts) {
        is FocusForegroundService.TimerState.Running -> ts.remaining
        is FocusForegroundService.TimerState.Paused  -> ts.remaining
        else -> if (s.mode == SessionMode.CUSTOM) s.customMs else s.mode.ms
    }
    val total = when (ts) {
        is FocusForegroundService.TimerState.Running -> ts.total
        is FocusForegroundService.TimerState.Paused  -> ts.total
        else -> if (s.mode == SessionMode.CUSTOM) s.customMs else s.mode.ms
    }
    val progress = if (total > 0) 1f - (remaining.toFloat() / total) else 0f
    val animP by animateFloatAsState(progress, tween(800), label = "rp")

    val inf = rememberInfiniteTransition(label = "glow")
    val glowAlpha by inf.animateFloat(.4f, .9f, infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "ga")
    val isRunning = ts is FocusForegroundService.TimerState.Running

    Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        // Outer glow ring (only when running)
        if (isRunning) {
            Box(
                Modifier.size(240.dp).clip(CircleShape)
                    .background(Brush.radialGradient(listOf(FocusPrimary.copy(glowAlpha * .2f), Color.Transparent)))
            )
        }
        // Track circle
        CircularProgressIndicator(
            progress = { 1f },
            modifier = Modifier.size(220.dp),
            strokeWidth = 10.dp,
            color = MaterialTheme.colorScheme.outline.copy(.15f),
            strokeCap = StrokeCap.Round
        )
        // Progress arc
        CircularProgressIndicator(
            progress = { animP },
            modifier = Modifier.size(220.dp),
            strokeWidth = 10.dp,
            color = when {
                ts is FocusForegroundService.TimerState.Paused -> FocusGold
                progress > .85f -> FocusSecondary
                else -> FocusPrimary
            },
            strokeCap = StrokeCap.Round
        )
        // Center content
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                DateUtils.formatTimer(remaining),
                fontSize = 52.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = (-1).sp
            )
            val label = when (ts) {
                is FocusForegroundService.TimerState.Running -> "${s.mode.emoji} ${s.mode.label}"
                is FocusForegroundService.TimerState.Paused  -> "⏸ Paused"
                else -> "Ready"
            }
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(.55f))
            if (isRunning) {
                Text(
                    "${(progress * 100).toInt()}% complete",
                    style = MaterialTheme.typography.labelSmall,
                    color = FocusPrimary.copy(.8f)
                )
            }
        }
    }
}

// ── Controls ──────────────────────────────────────────────────────────────────

@Composable
private fun TimerControls(
    isActive: Boolean, isPaused: Boolean, isIdle: Boolean,
    onStart: () -> Unit, onPause: () -> Unit, onResume: () -> Unit, onStop: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        when {
            isIdle -> {
                Button(
                    onClick = onStart,
                    modifier = Modifier.size(72.dp).clip(CircleShape),
                    colors = ButtonDefaults.buttonColors(containerColor = FocusPrimary),
                    contentPadding = PaddingValues(0.dp)
                ) { Icon(Icons.Default.PlayArrow, "Start", Modifier.size(32.dp)) }
            }
            isActive -> {
                IconButton(
                    onClick = onStop,
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                ) { Icon(Icons.Default.Stop, "Stop", Modifier.size(24.dp), tint = FocusAccent) }
                Spacer(Modifier.width(20.dp))
                Button(
                    onClick = onPause,
                    modifier = Modifier.size(72.dp).clip(CircleShape),
                    colors = ButtonDefaults.buttonColors(containerColor = FocusPrimary),
                    contentPadding = PaddingValues(0.dp)
                ) { Icon(Icons.Default.Pause, "Pause", Modifier.size(32.dp)) }
            }
            isPaused -> {
                IconButton(
                    onClick = onStop,
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
                ) { Icon(Icons.Default.Stop, "Stop", Modifier.size(24.dp), tint = FocusAccent) }
                Spacer(Modifier.width(20.dp))
                Button(
                    onClick = onResume,
                    modifier = Modifier.size(72.dp).clip(CircleShape),
                    colors = ButtonDefaults.buttonColors(containerColor = FocusGold),
                    contentPadding = PaddingValues(0.dp)
                ) { Icon(Icons.Default.PlayArrow, "Resume", Modifier.size(32.dp), tint = Color.Black) }
            }
        }
    }
}

// ── Blocking Toggle ───────────────────────────────────────────────────────────

@Composable
private fun BlockingToggle(enabled: Boolean, onToggle: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("🛡️", fontSize = 20.sp)
                Column {
                    Text("Block distracting apps", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Requires Accessibility permission", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.5f))
                }
            }
            Switch(
                checked = enabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = FocusPrimary)
            )
        }
    }
}

// ── Stats Strip ───────────────────────────────────────────────────────────────

@Composable
private fun TodayStats(sessions: Int, focusMs: Long, coins: Int) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            StatPill("🍅", "$sessions", "Sessions")
            VertDiv()
            StatPill("⏱", DateUtils.formatDurationHuman(focusMs), "Focused")
            VertDiv()
            StatPill("🪙", "$coins", "Coins")
        }
    }
}

@Composable private fun StatPill(emoji: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 18.sp)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.5f))
    }
}

@Composable private fun VertDiv() {
    Box(Modifier.width(1.dp).height(40.dp).background(MaterialTheme.colorScheme.outline.copy(.2f)))
}

// ── Recent Sessions ───────────────────────────────────────────────────────────

@Composable
private fun RecentSessions(sessions: List<com.focusflow.app.data.local.entity.FocusSessionEntity>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Recent Sessions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        sessions.forEach { sess ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val (emoji, color) = when (sess.status) {
                        "COMPLETED"  -> "✅" to FocusSecondary
                        "ABANDONED"  -> "⚠️" to FocusGold
                        else         -> "▶️" to FocusPrimary
                    }
                    Text(emoji, fontSize = 16.sp)
                    Column {
                        Text(sess.sessionType.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(sess.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.45f))
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(DateUtils.formatDurationHuman(sess.actualDurationMs), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text("🪙 ${sess.coinsEarned}", style = MaterialTheme.typography.labelSmall, color = FocusGold)
                }
            }
        }
    }
}

// ── Completion Dialog ──────────────────────────────────────────────────────────

@Composable
private fun SessionCompleteDialog(coins: Int, sessions: Int, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🎉", fontSize = 52.sp)
                Spacer(Modifier.height(6.dp))
                Text("Session Complete!", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Amazing work! You stayed focused.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface.copy(.7f))
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🪙 $coins", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FocusGold)
                        Text("Coins earned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.5f))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🍅 $sessions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FocusPrimary)
                        Text("Today's total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.5f))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = FocusPrimary),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Keep Going 🚀", fontWeight = FontWeight.SemiBold) }
        }
    )
}
