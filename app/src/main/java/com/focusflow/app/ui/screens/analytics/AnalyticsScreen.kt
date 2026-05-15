package com.focusflow.app.ui.screens.analytics

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import com.focusflow.app.data.local.entity.AppUsageEntity
import com.focusflow.app.ui.theme.*
import com.focusflow.app.utils.DateUtils

@Composable
fun AnalyticsScreen(vm: AnalyticsViewModel = hiltViewModel(), onBack: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Top bar
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
            Text("Analytics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        if (s.loading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = FocusPrimary) }
            return
        }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            // Insight banner
            InsightBanner(s.insight)

            // Lifetime stats
            LifetimeStats(s.totalSessions, s.totalFocusMin, s.profile?.currentStreak ?: 0, s.profile?.coins ?: 0)

            // Today summary
            TodaySummary(s.todayScreenMs, s.todayFocusMs)

            // Weekly screen time
            if (s.weeklyScreenMs.isNotEmpty()) {
                SectionChart("📱 Screen Time (7 days)", s.weeklyScreenMs, FocusAccent)
            }

            // Weekly focus time
            if (s.weeklyFocusMs.isNotEmpty()) {
                SectionChart("🎯 Focus Time (7 days)", s.weeklyFocusMs, FocusPrimary)
            }

            // Top apps
            if (s.topApps.isNotEmpty()) {
                AppUsageSection("Top Apps Today", s.topApps)
            }

            // Distracting apps
            if (s.distractingApps.isNotEmpty()) {
                AppUsageSection("⚠️ Distracting Apps", s.distractingApps, highlight = FocusAccent)
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun InsightBanner(msg: String) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(FocusPrimary.copy(.18f), FocusSecondary.copy(.1f))))
            .border(1.dp, Brush.horizontalGradient(listOf(FocusPrimary.copy(.3f), FocusSecondary.copy(.25f))), RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Text("💡", fontSize = 20.sp)
            Text(msg, style = MaterialTheme.typography.bodyMedium, lineHeight = 22.sp)
        }
    }
}

@Composable
private fun LifetimeStats(sessions: Int, focusMin: Long, streak: Int, coins: Int) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LifeStat(Modifier.weight(1f), "🍅", "$sessions", "Sessions")
        LifeStat(Modifier.weight(1f), "⏱", "${focusMin}m", "Focused")
        LifeStat(Modifier.weight(1f), "🔥", "$streak", "Streak")
        LifeStat(Modifier.weight(1f), "🪙", "$coins", "Coins")
    }
}

@Composable
private fun LifeStat(modifier: Modifier, emoji: String, value: String, label: String) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 20.sp)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.5f))
        }
    }
}

@Composable
private fun TodaySummary(screenMs: Long, focusMs: Long) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Today", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            TodayBar("📱 Screen Time", screenMs, 8 * 3_600_000L, FocusAccent)
            TodayBar("🎯 Focus Time",  focusMs,  4 * 3_600_000L, FocusPrimary)
        }
    }
}

@Composable
private fun TodayBar(label: String, ms: Long, maxMs: Long, color: Color) {
    val frac = (ms.toFloat() / maxMs).coerceIn(0f, 1f)
    val anim by animateFloatAsState(frac, tween(900, easing = FastOutSlowInEasing), label = "tb")
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(DateUtils.formatDurationHuman(ms), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = color)
        }
        LinearProgressIndicator(
            progress = { anim },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.outline.copy(.15f)
        )
    }
}

@Composable
private fun SectionChart(title: String, data: List<Pair<String, Long>>, barColor: Color) {
    val maxMs = data.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1L
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                data.forEach { (day, ms) ->
                    val frac = ms.toFloat() / maxMs
                    val anim by animateFloatAsState(frac.coerceAtLeast(0.03f), tween(700), label = "bc")
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        if (ms > 0) {
                            Text(
                                DateUtils.formatDurationHuman(ms),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(.45f),
                                fontSize = 8.sp
                            )
                            Spacer(Modifier.height(2.dp))
                        }
                        Box(
                            Modifier.fillMaxWidth(.7f).fillMaxHeight(anim)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    Brush.verticalGradient(
                                        if (frac > .85f) listOf(FocusAccent, FocusAccent)
                                        else listOf(barColor.copy(.9f), barColor.copy(.5f))
                                    )
                                )
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                data.forEach { (day, _) ->
                    Text(day, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.45f),
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun AppUsageSection(title: String, apps: List<AppUsageEntity>, highlight: Color = FocusPrimary) {
    val maxMs = apps.maxOfOrNull { it.totalTimeMs }?.coerceAtLeast(1) ?: 1L
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            apps.forEach { app ->
                val frac = (app.totalTimeMs.toFloat() / maxMs).coerceIn(0f, 1f)
                val anim by animateFloatAsState(frac, tween(700), label = "au")
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(app.appName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text(DateUtils.formatDurationHuman(app.totalTimeMs), style = MaterialTheme.typography.bodySmall, color = highlight)
                    }
                    LinearProgressIndicator(
                        progress = { anim },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = highlight,
                        trackColor = MaterialTheme.colorScheme.outline.copy(.15f)
                    )
                }
            }
        }
    }
}
