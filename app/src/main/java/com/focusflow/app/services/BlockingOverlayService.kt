package com.focusflow.app.services

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import androidx.savedstate.*
import com.focusflow.app.ui.theme.*
import com.focusflow.app.utils.DateUtils
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BlockingOverlayService : Service() {

    private var wm: WindowManager? = null
    private var overlay: View? = null

    companion object {
        const val ACTION_SHOW  = "SHOW"
        const val ACTION_HIDE  = "HIDE"
        const val EXTRA_PKG    = "pkg"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SHOW -> showOverlay(intent.getStringExtra(EXTRA_PKG) ?: "")
            ACTION_HIDE -> hideOverlay()
        }
        return START_NOT_STICKY
    }

    private fun showOverlay(pkg: String) {
        if (overlay != null) return
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(FakeLifecycle())
            setViewTreeSavedStateRegistryOwner(FakeSavedState())
            setContent {
                FocusFlowTheme(darkTheme = true) {
                    OverlayContent(
                        pkg = pkg,
                        remaining = FocusForegroundService.remainingMs,
                        onBack = {
                            hideOverlay()
                            packageManager.getLaunchIntentForPackage(packageName)
                                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                ?.let { startActivity(it) }
                        }
                    )
                }
            }
        }
        overlay = view
        wm?.addView(view, params)
    }

    private fun hideOverlay() { overlay?.let { wm?.removeView(it) }; overlay = null }

    override fun onBind(i: Intent?): IBinder? = null
    override fun onDestroy() { super.onDestroy(); hideOverlay() }
}

@Composable
private fun OverlayContent(pkg: String, remaining: Long, onBack: () -> Unit) {
    val msgs = listOf(
        "Stay strong! Every second counts. 💪",
        "Your future self will thank you. 🌟",
        "Deep work creates extraordinary results. 🎯",
        "Champions are made in moments like this. 🏆",
        "Distractions avoided = coins earned! 🪙"
    )
    val msg = remember { msgs.random() }
    val appLabel = pkg.split(".").lastOrNull()?.replaceFirstChar { it.uppercase() } ?: pkg

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0D0D14), Color(0xFF1A1A2E), Color(0xFF0D0D14)))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(36.dp)
        ) {
            Text("🛡️", fontSize = 72.sp)
            Text("App Blocked", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(
                "$appLabel is blocked during your focus session.",
                color = Color(0xFFAAAAAE), fontSize = 15.sp,
                textAlign = TextAlign.Center, lineHeight = 22.sp
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E2E)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Focus session ends in", color = Color(0xFFAAAAAE), fontSize = 13.sp)
                    Text(
                        DateUtils.formatTimer(remaining),
                        color = FocusPrimary, fontSize = 46.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(msg, color = Color(0xFFCCCCDD), fontSize = 15.sp, textAlign = TextAlign.Center, lineHeight = 22.sp)
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = FocusPrimary),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("← Return to Focus", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private class FakeLifecycle : LifecycleOwner {
    private val reg = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
    override val lifecycle: Lifecycle = reg
}
private class FakeSavedState : SavedStateRegistryOwner {
    private val ctrl = SavedStateRegistryController.create(this).apply { performRestore(null) }
    override val savedStateRegistry: SavedStateRegistry = ctrl.savedStateRegistry
    override val lifecycle: Lifecycle = FakeLifecycle().lifecycle
}
