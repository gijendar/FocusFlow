package com.focusflow.app.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.focusflow.app.data.local.dao.BlockedAppDao
import com.focusflow.app.data.local.dao.UserProfileDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import javax.inject.Inject

@AndroidEntryPoint
class AppBlockingAccessibilityService : AccessibilityService() {

    @Inject lateinit var blockedAppDao: BlockedAppDao
    @Inject lateinit var userProfileDao: UserProfileDao

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var blockedPackages = emptySet<String>()
    private var lastBlocked = ""
    private var lastBlockedTime = 0L

    companion object { var isRunning = false }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isRunning = true
        serviceInfo = AccessibilityServiceInfo().apply {
            eventTypes     = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType   = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 100
        }
        scope.launch {
            blockedAppDao.all().collect { list ->
                blockedPackages = list.map { it.packageName }.toSet()
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == "com.focusflow.app" || pkg.startsWith("com.android.systemui")) return
        if (!FocusForegroundService.isRunning) return
        if (!blockedPackages.contains(pkg)) return

        val now = System.currentTimeMillis()
        if (pkg == lastBlocked && now - lastBlockedTime < 2000) return
        lastBlocked     = pkg
        lastBlockedTime = now

        scope.launch(Dispatchers.Main) {
            userProfileDao.bumpDistractionsBlocked()
        }

        val intent = Intent(this, BlockingOverlayService::class.java).apply {
            action = BlockingOverlayService.ACTION_SHOW
            putExtra(BlockingOverlayService.EXTRA_PKG, pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startService(intent)
    }

    override fun onInterrupt() { isRunning = false }
    override fun onDestroy()   { super.onDestroy(); isRunning = false; scope.cancel() }
}
