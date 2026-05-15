package com.focusflow.app.ui.screens.rewards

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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusflow.app.ui.theme.*

@Composable
fun RewardsScreen(vm: RewardsViewModel = hiltViewModel(), onBack: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    val profile = s.profile

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
            Text("Rewards", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            // Hero level card
            item {
                LevelCard(
                    level = profile?.level ?: 1,
                    xp = profile?.totalXp ?: 0,
                    coins = profile?.coins ?: 0,
                    streak = profile?.currentStreak ?: 0
                )
            }

            // Stats row
            item {
                RewardStats(
                    sessions = profile?.totalSessionsCompleted ?: 0,
                    focusMin = profile?.totalFocusMinutes ?: 0,
                    blocked = profile?.totalDistractionsBlocked ?: 0,
                    longest = profile?.longestStreak ?: 0
                )
            }

            // Achievements header
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Achievements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val unlocked = s.achievements.count { it.isUnlocked }
                    Text("$unlocked / ${s.achievements.size}", style = MaterialTheme.typography.bodySmall, color = FocusPrimary)
                }
            }

            // Achievements grid (chunked rows to avoid nested lazy)
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    s.achievements.chunked(2).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { ach ->
                                AchievementCard(ach, Modifier.weight(1f))
                            }
                            // pad last row if odd count
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Recent rewards history
            if (s.rewards.isNotEmpty()) {
                item {
                    Text("Recent Rewards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                }
                items(s.rewards.take(10)) { r ->
                    RewardHistoryRow(r)
                }
            }
        }
    }
}

@Composable
private fun LevelCard(level: Int, xp: Int, coins: Int, streak: Int) {
    val xpInLevel = xp % 500
    val xpForNext = 500
    val progress  = xpInLevel.toFloat() / xpForNext
    val animP by animateFloatAsState(progress, tween(900), label = "lp")

    Box(
        Modifier.fillMaxWidth().padding(20.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(FocusPrimary, FocusPrimaryDark)))
    ) {
        // Stars bg decoration
        Box(Modifier.matchParentSize().background(
            Brush.radialGradient(listOf(Color.White.copy(.05f), Color.Transparent), radius = 300f)
        ))
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("LEVEL", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(.65f), letterSpacing = 2.sp)
                    Text("$level", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CoinBadge("🪙", "$coins", "Coins")
                    CoinBadge("🔥", "$streak", "Streak")
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("XP: $xpInLevel / $xpForNext", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(.75f))
                    Text("Next: LVL ${level + 1}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(.75f))
                }
                LinearProgressIndicator(
                    progress = { animP },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = FocusGold,
                    trackColor = Color.White.copy(.2f)
                )
            }
        }
    }
}

@Composable
private fun CoinBadge(emoji: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 20.sp)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(.6f))
    }
}

@Composable
private fun RewardStats(sessions: Int, focusMin: Long, blocked: Int, longest: Int) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Triple("🍅", "$sessions", "Sessions"),
            Triple("⏱", "${focusMin}m", "Focused"),
            Triple("🛡️", "$blocked", "Blocked"),
            Triple("🏆", "$longest", "Best Streak")
        ).forEach { (e, v, l) ->
            Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(e, fontSize = 18.sp)
                    Text(v, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(l, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.45f), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun AchievementCard(a: Achievement, modifier: Modifier = Modifier) {
    val rarityColor = when (a.rarity) {
        "RARE"      -> Color(0xFF4FC3F7)
        "EPIC"      -> Color(0xFFCE93D8)
        "LEGENDARY" -> FocusGold
        else        -> MaterialTheme.colorScheme.outline.copy(.4f)
    }

    Card(
        modifier.fillMaxWidth().alpha(if (a.isUnlocked) 1f else 0.45f),
        colors = CardDefaults.cardColors(
            containerColor = if (a.isUnlocked) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(.6f)
        ),
        border = if (a.isUnlocked) BorderStroke(1.dp, rarityColor.copy(.5f)) else null,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(14.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(
                if (a.isUnlocked) Brush.radialGradient(listOf(rarityColor.copy(.25f), Color.Transparent))
                else Brush.radialGradient(listOf(MaterialTheme.colorScheme.outline.copy(.1f), Color.Transparent))
            ), Alignment.Center) {
                Text(if (a.isUnlocked) a.emoji else "🔒", fontSize = 26.sp)
            }
            Text(a.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1)
            Text(a.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.55f), textAlign = TextAlign.Center, maxLines = 2, lineHeight = 16.sp)
            if (a.rarity != "COMMON") {
                Text(a.rarity, style = MaterialTheme.typography.labelSmall, color = rarityColor, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun RewardHistoryRow(r: com.focusflow.app.data.local.entity.RewardEntity) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(r.emoji, fontSize = 20.sp)
        Column(Modifier.weight(1f)) {
            Text(r.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text(r.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.45f), maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End) {
            if (r.coinsEarned > 0) Text("🪙 +${r.coinsEarned}", style = MaterialTheme.typography.labelSmall, color = FocusGold, fontWeight = FontWeight.SemiBold)
            if (r.xpEarned > 0)   Text("⚡ +${r.xpEarned} XP", style = MaterialTheme.typography.labelSmall, color = FocusPrimary)
        }
    }
}
