package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.engine.AmbientSoundType
import com.example.engine.FocusSoundEngine
import com.example.ui.FocusSessionUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Shared in-process state controller synchronizing the Focus Timer + 5 Ambient Soundscapes
 * between the Compose UI (`StepLearnViewModel`) and [FocusSessionForegroundService].
 */
object FocusSessionController {

    private val _state = MutableStateFlow(FocusSessionUiState())
    val state: StateFlow<FocusSessionUiState> = _state.asStateFlow()

    fun selectDuration(minutes: Int) {
        val secs = minutes.coerceAtLeast(1) * 60
        _state.update {
            it.copy(
                selectedMinutes = minutes.coerceAtLeast(1),
                totalSeconds = secs,
                remainingSeconds = secs,
                isRunning = false
            )
        }
    }

    fun toggleTimer(): Boolean {
        val current = _state.value
        return if (current.isRunning) {
            _state.update { it.copy(isRunning = false) }
            false
        } else {
            val startSecs = if (current.remainingSeconds <= 0) current.totalSeconds else current.remainingSeconds
            _state.update { it.copy(remainingSeconds = startSecs, isRunning = true) }
            true
        }
    }

    fun resetTimer() {
        _state.update {
            it.copy(
                remainingSeconds = it.totalSeconds,
                isRunning = false
            )
        }
    }

    fun toggleSound(sound: AmbientSoundType): Set<AmbientSoundType> {
        var nextSet: Set<AmbientSoundType> = emptySet()
        _state.update { s ->
            val updated = if (sound in s.activeSounds) s.activeSounds - sound else s.activeSounds + sound
            nextSet = updated
            s.copy(activeSounds = updated)
        }
        return nextSet
    }

    fun setVolume(volume: Float): Float {
        val clamped = volume.coerceIn(0f, 1f)
        _state.update { it.copy(volume = clamped) }
        return clamped
    }

    fun tickOneSecond(): Boolean {
        var finished = false
        _state.update { current ->
            if (!current.isRunning) return@update current
            val next = current.remainingSeconds - 1
            if (next <= 0) {
                finished = true
                current.copy(
                    remainingSeconds = 0,
                    isRunning = false,
                    completedSessions = current.completedSessions + 1
                )
            } else {
                current.copy(remainingSeconds = next)
            }
        }
        return finished
    }

    fun stopSessionCompletely() {
        _state.update {
            it.copy(
                isRunning = false,
                remainingSeconds = it.totalSeconds,
                activeSounds = emptySet()
            )
        }
    }

    fun hasActiveForegroundWork(s: FocusSessionUiState = _state.value): Boolean {
        return s.isRunning || (s.activeSounds.isNotEmpty() && s.volume > 0.01f)
    }
}

/**
 * Lightweight ForegroundService (`mediaPlayback`) keeping the 5/12-minute focus countdown
 * and 5 procedural offline ambient soundscapes alive smoothly even when the screen locks.
 * Provides live notification controls: Play/Pause and Finish Session.
 */
class FocusSessionForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val soundEngine = FocusSoundEngine()
    private var timerJob: Job? = null
    private var isInForeground = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PAUSE -> {
                FocusSessionController.toggleTimer()
            }
            ACTION_STOP -> {
                FocusSessionController.stopSessionCompletely()
                soundEngine.stopPlayback()
                timerJob?.cancel()
                stopForegroundCleanly()
                return START_NOT_STICKY
            }
            ACTION_SYNC_STATE, null -> Unit
        }

        val current = FocusSessionController.state.value
        syncAudioAndTimer(current)

        if (FocusSessionController.hasActiveForegroundWork(current)) {
            promoteOrUpdateNotification(current)
            return START_STICKY
        } else {
            // Keep brief paused notification if user paused mid-session with sounds off?
            // If timer was paused mid-way, stop foreground gracefully so no lingering notification stays stuck.
            stopForegroundCleanly()
            return START_NOT_STICKY
        }
    }

    private fun syncAudioAndTimer(state: FocusSessionUiState) {
        soundEngine.updateMix(state.activeSounds, state.volume)

        if (state.isRunning) {
            if (timerJob?.isActive != true) {
                timerJob = serviceScope.launch {
                    while (FocusSessionController.state.value.isRunning) {
                        delay(1_000L)
                        val finished = FocusSessionController.tickOneSecond()
                        val updated = FocusSessionController.state.value
                        if (finished && updated.activeSounds.isEmpty()) {
                            soundEngine.stopPlayback()
                            stopForegroundCleanly()
                            break
                        } else if (FocusSessionController.hasActiveForegroundWork(updated)) {
                            updateNotification(updated)
                        }
                    }
                }
            }
        } else {
            timerJob?.cancel()
            timerJob = null
        }
    }

    private fun promoteOrUpdateNotification(state: FocusSessionUiState) {
        val notification = buildNotification(state)
        if (!isInForeground) {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            runCatching {
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
                isInForeground = true
            }
        } else {
            updateNotification(state)
        }
    }

    private fun updateNotification(state: FocusSessionUiState) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching {
            nm.notify(NOTIFICATION_ID, buildNotification(state))
        }
    }

    private fun buildNotification(state: FocusSessionUiState): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, FocusSessionForegroundService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
        }
        val togglePi = PendingIntent.getService(
            this,
            1,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FocusSessionForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundsSummary = if (state.activeSounds.isEmpty()) {
            "بدون صوت خلفية"
        } else {
            state.activeSounds.joinToString(" · ") { it.labelAr }
        }
        val title = if (state.isRunning) {
            "جلسة التركيز · ${state.formattedTime}"
        } else {
            "أصوات التركيز الهادئة"
        }
        val toggleLabel = if (state.isRunning) "إيقاف مؤقت" else "تشغيل المؤقت"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(soundsSummary)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(contentPi)
            .addAction(0, toggleLabel, togglePi)
            .addAction(0, "إنهاء", stopPi)
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.focus_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "إشعار خفيف للتحكم بمؤقت التركيز وأصوات الخلفية الهادئة."
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun stopForegroundCleanly() {
        isInForeground = false
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        stopSelf()
    }

    override fun onDestroy() {
        timerJob?.cancel()
        soundEngine.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "steplearn_focus_channel"
        const val NOTIFICATION_ID = 6024
        const val ACTION_SYNC_STATE = "com.example.service.FOCUS_SYNC_STATE"
        const val ACTION_TOGGLE_PAUSE = "com.example.service.FOCUS_TOGGLE_PAUSE"
        const val ACTION_STOP = "com.example.service.FOCUS_STOP"

        fun syncService(context: Context) {
            val hasWork = FocusSessionController.hasActiveForegroundWork()
            val intent = Intent(context, FocusSessionForegroundService::class.java).apply {
                action = if (hasWork) ACTION_SYNC_STATE else ACTION_STOP
            }
            runCatching {
                if (hasWork) {
                    ContextCompat.startForegroundService(context, intent)
                } else {
                    context.stopService(intent)
                }
            }
        }
    }
}
