package com.focusflow.app.services

import android.app.*
import android.content.Intent
import android.os.*
import androidx.core.app.NotificationCompat
import com.focusflow.app.MainActivity
import com.focusflow.app.R
import com.focusflow.app.data.local.dao.FocusSessionDao
import com.focusflow.app.data.local.dao.UserProfileDao
import com.focusflow.app.data.local.dao.RewardDao
import com.focusflow.app.data.local.entity.RewardEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@AndroidEntryPoint
class FocusForegroundService : Service() {

    @Inject lateinit var focusSessionDao: FocusSessionDao
    @Inject lateinit var userProfileDao: UserProfileDao
    @Inject lateinit var rewardDao: RewardDao

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var timerJob: Job? = null
    private var sessionId = -1L
    private var durationMs = 25 * 60_000L
    private var elapsedMs  = 0L
    private var running    = false

    private val vibrator: Vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        else
            @Suppress("DEPRECATION") getSystemService(VIBRATOR_SERVICE) as Vibrator
    }

    companion object {
        var isRunning   = false
        var remainingMs = 0L

        private val _state = MutableStateFlow<TimerState>(TimerState.Idle)
        val state: StateFlow<TimerState> = _state

        const val CH_ID  = "focus_ch"
        const val NID    = 1001
        const val A_START  = "START"
        const val A_PAUSE  = "PAUSE"
        const val A_RESUME = "RESUME"
        const val A_STOP   = "STOP"
        const val EX_SID   = "session_id"
        const val EX_DUR   = "duration_ms"
    }

    sealed class TimerState {
        object Idle : TimerState()
        data class Running(val id: Long, val remaining: Long, val total: Long) : TimerState()
        data class Paused (val id: Long, val remaining: Long, val total: Long) : TimerState()
        data class Done   (val id: Long, val total: Long)                      : TimerState()
    }

    override fun onCreate() { super.onCreate(); createChannel() }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            A_START  -> { sessionId = intent.getLongExtra(EX_SID, -1); durationMs = intent.getLongExtra(EX_DUR, 25*60_000L); elapsedMs = 0L; startTimer() }
            A_PAUSE  -> pauseTimer()
            A_RESUME -> resumeTimer()
            A_STOP   -> stopSession(false)
        }
        return START_STICKY
    }

    private fun startTimer() {
        running   = true
        isRunning = true
        startForeground(NID, buildNotif(durationMs))
        tick()
    }

    private fun tick() {
        timerJob?.cancel()
        timerJob = scope.launch {
            val t0 = System.currentTimeMillis() - elapsedMs
            while (running) {
                elapsedMs   = System.currentTimeMillis() - t0
                val rem     = (durationMs - elapsedMs).coerceAtLeast(0)
                remainingMs = rem
                _state.value = TimerState.Running(sessionId, rem, durationMs)
                updateNotif(rem)
                if (rem <= 0) { onComplete(); break }
                delay(1000L)
            }
        }
    }

    private fun pauseTimer() {
        running = false
        timerJob?.cancel()
        _state.value = TimerState.Paused(sessionId, durationMs - elapsedMs, durationMs)
    }

    private fun resumeTimer() { running = true; tick() }

    private fun onComplete() {
        vibrate()
        scope.launch {
            focusSessionDao.getById(sessionId)?.let { s ->
                val coins = (durationMs / 60_000).toInt()
                val xp    = coins * 2
                focusSessionDao.update(s.copy(
                    status = "COMPLETED",
                    endTime = System.currentTimeMillis(),
                    actualDurationMs = durationMs,
                    coinsEarned = coins,
                    xpEarned = xp
                ))
                userProfileDao.addCoins(coins)
                userProfileDao.addXp(xp)
                userProfileDao.recordSession(durationMs / 60_000)
                rewardDao.insert(RewardEntity(
                    type = "SESSION_COMPLETE",
                    title = "Session Complete!",
                    description = "Completed a ${durationMs/60_000} minute focus session",
                    emoji = "✅",
                    coinsEarned = coins,
                    xpEarned = xp
                ))
            }
            _state.value = TimerState.Done(sessionId, durationMs)
        }
        stopSession(true)
    }

    private fun stopSession(completed: Boolean) {
        running   = false
        isRunning = false
        timerJob?.cancel()
        if (!completed) {
            scope.launch {
                focusSessionDao.getById(sessionId)?.let { s ->
                    focusSessionDao.update(s.copy(status = "ABANDONED", endTime = System.currentTimeMillis(), actualDurationMs = elapsedMs))
                }
                _state.value = TimerState.Idle
            }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun vibrate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0,200,100,300,100,200), -1))
        else
            @Suppress("DEPRECATION") vibrator.vibrate(longArrayOf(0,200,100,300), -1)
    }

    private fun createChannel() {
        val ch = NotificationChannel(CH_ID, "Focus Session", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Focus session timer"
            setShowBadge(false)
        }
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
    }

    private fun buildNotif(rem: Long): Notification {
        val time = "%02d:%02d".format(rem/60_000, (rem%60_000)/1000)
        val open = PendingIntent.getActivity(this, 0,
            Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1,
            Intent(this, FocusForegroundService::class.java).apply { action = A_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CH_ID)
            .setContentTitle("🎯 Focus Session")
            .setContentText("Remaining: $time")
            .setSmallIcon(R.drawable.ic_focus)
            .setContentIntent(open)
            .addAction(R.drawable.ic_stop, "Stop", stop)
            .setOngoing(true).setSilent(true).setOnlyAlertOnce(true)
            .setProgress(100, ((elapsedMs.toFloat()/durationMs)*100).toInt(), false)
            .build()
    }

    private fun updateNotif(rem: Long) =
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(NID, buildNotif(rem))

    override fun onBind(i: Intent?) = null
    override fun onDestroy() { super.onDestroy(); running = false; isRunning = false; scope.cancel() }
}
