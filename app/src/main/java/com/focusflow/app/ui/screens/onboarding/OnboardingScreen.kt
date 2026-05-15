package com.focusflow.app.ui.screens.onboarding

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import com.focusflow.app.ui.theme.*
import com.focusflow.app.utils.PermissionHelper
import kotlinx.coroutines.delay

private val AVATARS = listOf("🧑","👩","🧔","👱","🧑‍💻","👩‍💻","🧑‍🎓","👨‍🚀","🦸","🧙","🥷","🤖","🦊","🐺","🦁","🐉")

@Composable
fun OnboardingScreen(vm: OnboardingViewModel = hiltViewModel(), onComplete: () -> Unit) {
    val s by vm.state.collectAsState()
    AnimatedContent(
        targetState = s.page,
        transitionSpec = { slideInHorizontally(tween(350), { it }) togetherWith slideOutHorizontally(tween(350), { -it }) },
        label = "ob"
    ) { page ->
        when (page) {
            0 -> WelcomePage(onNext = vm::next)
            1 -> BenefitsPage(onNext = vm::next)
            2 -> ProfilePage(s.name, s.avatar, vm::setName, vm::setAvatar, vm::next)
            3 -> GoalPage(s.goalHours, vm::setGoal, vm::next)
            4 -> PermissionsPage { vm.finish(onComplete) }
        }
    }
}

@Composable private fun Scaffold(content: @Composable BoxScope.() -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(modifier = Modifier.fillMaxWidth().height(280.dp).background(
            Brush.verticalGradient(listOf(FocusPrimary.copy(alpha = 0.1f), Color.Transparent))))
        content()
    }
}

@Composable private fun PrimaryBtn(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        colors = ButtonDefaults.buttonColors(containerColor = FocusPrimary),
        shape = RoundedCornerShape(14.dp)) {
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

@Composable private fun WelcomePage(onNext: () -> Unit) {
    Scaffold {
        Column(Modifier.fillMaxSize().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(110.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(FocusPrimary, FocusSecondary))), Alignment.Center) {
                Text("🎯", fontSize = 54.sp)
            }
            Spacer(Modifier.height(36.dp))
            Text("FocusFlow", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text("Reclaim your attention.\nBuild real discipline.", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f), textAlign = TextAlign.Center)
            Spacer(Modifier.height(56.dp))
            PrimaryBtn("Get Started →", onNext)
        }
    }
}

@Composable private fun BenefitsPage(onNext: () -> Unit) {
    val items = listOf(
        Triple("🛡️","Block Distractions","Lock out Instagram, TikTok, or any app during focus"),
        Triple("🏆","Earn Rewards","Collect coins and XP for every focused minute"),
        Triple("📊","Real Insights","Charts showing exactly where your time goes"),
        Triple("🔥","Build Streaks","Daily streaks reinforce habits automatically")
    )
    Scaffold {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Text("Why FocusFlow?", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Everything you need to control your phone.", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            items.forEachIndexed { i, (e, t, d) ->
                var vis by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(i * 120L); vis = true }
                AnimatedVisibility(vis, enter = slideInHorizontally(tween(350), { it / 2 }) + fadeIn(tween(350))) {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(e, fontSize = 30.sp)
                            Column { Text(t, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold); Text(d, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)) }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(24.dp))
            PrimaryBtn("Sounds Good →", onNext)
        }
    }
}

@Composable private fun ProfilePage(name: String, avatar: Int, onName: (String)->Unit, onAvatar: (Int)->Unit, onNext: ()->Unit) {
    Scaffold {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text("Create Your Profile", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("No account needed. Stays on your device.", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), textAlign = TextAlign.Center)
            Box(Modifier.size(80.dp).clip(CircleShape).background(Brush.linearGradient(listOf(FocusPrimary.copy(0.25f), FocusSecondary.copy(0.25f)))).border(2.dp, FocusPrimary, CircleShape), Alignment.Center) {
                Text(AVATARS[avatar], fontSize = 40.sp)
            }
            AVATARS.chunked(4).forEachIndexed { row, chunk ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    chunk.forEachIndexed { col, em ->
                        val idx = row * 4 + col
                        val sel = idx == avatar
                        Box(Modifier.size(54.dp).clip(CircleShape)
                            .background(if (sel) FocusPrimary.copy(0.22f) else MaterialTheme.colorScheme.surfaceVariant)
                            .border(if (sel) 2.dp else 0.dp, if (sel) FocusPrimary else Color.Transparent, CircleShape)
                            .clickable { onAvatar(idx) }, Alignment.Center) { Text(em, fontSize = 24.sp) }
                    }
                }
            }
            OutlinedTextField(name, onName, label = { Text("Your name") }, placeholder = { Text("e.g. Alex") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FocusPrimary, focusedLabelColor = FocusPrimary))
            PrimaryBtn("Continue →", onNext, enabled = name.isNotBlank())
        }
    }
}

@Composable private fun GoalPage(selected: Int, onSelect: (Int)->Unit, onNext: ()->Unit) {
    val opts = listOf(Triple(1,"Strict","Max 1 hour screen time daily"), Triple(2,"Balanced","2 hours — healthy digital diet"),
        Triple(3,"Moderate","3 hours — realistic with focus blocks"), Triple(5,"Relaxed","5 hours — I'll tighten later"))
    Scaffold {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Set Your Daily Limit", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Average person uses their phone 7+ hours.\nLet's set a healthier target.", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            opts.forEach { (h, label, desc) ->
                val sel = selected == h
                val bg by animateColorAsState(if (sel) FocusPrimary.copy(0.12f) else MaterialTheme.colorScheme.surfaceVariant, label = "bg")
                Card(Modifier.fillMaxWidth().clickable { onSelect(h) },
                    colors = CardDefaults.cardColors(containerColor = bg),
                    border = if (sel) BorderStroke(1.5.dp, FocusPrimary) else null,
                    shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(46.dp).clip(CircleShape).background(if (sel) FocusPrimary.copy(0.2f) else MaterialTheme.colorScheme.background.copy(0.5f)), Alignment.Center) {
                            Text("${h}h", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (sel) FocusPrimary else MaterialTheme.colorScheme.onSurface)
                        }
                        Column(Modifier.weight(1f)) { Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold); Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(0.6f)) }
                        if (sel) Icon(Icons.Default.Check, null, tint = FocusPrimary)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            PrimaryBtn("Set My Goal →", onNext)
        }
    }
}

@Composable private fun PermissionsPage(onDone: () -> Unit) {
    val ctx = LocalContext.current
    var usage by remember { mutableStateOf(PermissionHelper.hasUsageStatsPermission(ctx)) }
    var overlay by remember { mutableStateOf(PermissionHelper.hasOverlayPermission(ctx)) }
    var a11y by remember { mutableStateOf(PermissionHelper.hasAccessibilityPermission(ctx)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(600)
            usage   = PermissionHelper.hasUsageStatsPermission(ctx)
            overlay = PermissionHelper.hasOverlayPermission(ctx)
            a11y    = PermissionHelper.hasAccessibilityPermission(ctx)
        }
    }
    Scaffold {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Enable Features", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("All permissions stay on your device.\nNo data ever leaves your phone.", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(0.5f), textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            PermRow("📊","Usage Access","See which apps you actually use", usage) { PermissionHelper.openUsageStats(ctx) }
            PermRow("🛡️","Display Over Apps","Show the blocking overlay screen", overlay) { PermissionHelper.openOverlay(ctx) }
            PermRow("♿","Accessibility Service","Detect and block distracting apps", a11y) { PermissionHelper.openAccessibility(ctx) }
            Spacer(Modifier.weight(1f))
            PrimaryBtn(if (usage && overlay && a11y) "All set! Let's go 🚀" else "Continue anyway →", onDone)
            if (!usage || !overlay || !a11y) Text("You can grant these later in Settings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground.copy(0.35f))
        }
    }
}

@Composable private fun PermRow(emoji: String, title: String, desc: String, granted: Boolean, onGrant: ()->Unit) {
    val bg by animateColorAsState(if (granted) FocusSecondary.copy(0.1f) else MaterialTheme.colorScheme.surfaceVariant, label = "pb")
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = bg), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(emoji, fontSize = 26.sp)
            Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold); Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(0.6f)) }
            if (granted) Box(Modifier.size(30.dp).clip(CircleShape).background(FocusSecondary), Alignment.Center) { Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
            else TextButton(onGrant) { Text("Enable", color = FocusPrimary, style = MaterialTheme.typography.labelLarge) }
        }
    }
}
