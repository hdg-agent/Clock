package com.hdg.clock.system.service

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.format.DateFormat
import androidx.core.net.toUri
import com.hdg.clock.data.local.AlarmEntity
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.repository.AlarmRepository
import com.hdg.clock.system.ActiveAlarmHolder
import com.hdg.clock.system.AlarmScheduler
import com.hdg.clock.system.NotificationHelper
import com.hdg.clock.ui.alarm.AlarmRingingActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

private const val VOLUME_STEP = 0.1f
private const val INITIAL_VOLUME = 0.1f
private const val MAX_VOLUME = 1.0f
private const val VOLUME_RAMP_INTERVAL_MS = 1000L
private const val VIBRATION_ON_MS = 500L
private const val VIBRATION_OFF_MS = 500L
private const val MILLIS_PER_SECOND = 1000L

@AndroidEntryPoint
class AlarmService : Service() {

    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var preferences: ClockPreferences
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var notificationManager: NotificationManager
    @Inject lateinit var activeAlarmHolder: ActiveAlarmHolder

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var volumeJob: Job? = null
    private var timeoutJob: Job? = null
    private var activeAlarm: AlarmEntity? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_ALARM
        val alarmId = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1) ?: -1

        if (action == ACTION_STOP_ALARM) {
            if (activeAlarm?.id == alarmId || alarmId == -1) {
                stopSelf()
            }
            return START_NOT_STICKY
        }

        if (alarmId == -1) {
            stopSelf()
            return START_NOT_STICKY
        }

        serviceScope.launch {
            val alarm = alarmRepository.getAlarm(alarmId)
            if (alarm == null) {
                stopSelf()
                return@launch
            }
            val prefs = preferences.settings.first()
            val use24Hour = prefs.use24HourFormat ?: DateFormat.is24HourFormat(this@AlarmService)
            val notification = notificationHelper.buildActiveAlarmNotification(alarm, use24Hour)
            startForeground(NotificationHelper.NOTIFICATION_ALARM_ID, notification)
            notificationManager.cancel(NotificationHelper.UPCOMING_ALARM_TAG, alarm.id)

            val previous = activeAlarm
            if (previous != null && previous.id == alarm.id) return@launch

            if (previous != null) {
                stopEffects()
                notificationHelper.postMissedAlarmNotification(previous, use24Hour, replaced = true)
                alarmRepository.dismissAlarm(previous.id)
            }

            activeAlarm = alarm
            activeAlarmHolder.setActiveAlarm(alarm.id)
            launchAlarmRingingActivity(this@AlarmService, alarm.id)
            startEffects(alarm, prefs.gradualVolumeIncrease)
            startAutoDismiss(alarm, prefs.alarmTimeoutSeconds, use24Hour)
        }

        return START_STICKY
    }

    private fun startEffects(alarm: AlarmEntity, gradualVolume: Boolean) {
        val uriString = alarm.soundUri
        if (uriString != SILENT_URI) {
            val soundUri = uriString?.toUri()
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            if (soundUri != null) {
                startAudio(soundUri, gradualVolume)
            }
        }
        if (alarm.vibrate) {
            startVibration()
        }
    }

    private fun startAudio(soundUri: android.net.Uri, gradualVolume: Boolean) {
        try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val player = MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(this@AlarmService, soundUri)
                isLooping = true
                prepare()
                if (gradualVolume) {
                    setVolume(INITIAL_VOLUME, INITIAL_VOLUME)
                }
                start()
            }
            mediaPlayer = player
            if (gradualVolume) {
                volumeJob = serviceScope.launch {
                    var currentVolume = INITIAL_VOLUME
                    while (isActive && currentVolume < MAX_VOLUME) {
                        delay(VOLUME_RAMP_INTERVAL_MS)
                        currentVolume = (currentVolume + VOLUME_STEP).coerceAtMost(MAX_VOLUME)
                        mediaPlayer?.setVolume(currentVolume, currentVolume)
                    }
                }
            }
        } catch (_: IOException) {
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (_: IllegalStateException) {
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    private fun startVibration() {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator = vib
        vib.vibrate(
            VibrationEffect.createWaveform(longArrayOf(VIBRATION_ON_MS, VIBRATION_OFF_MS), 0),
        )
    }

    private fun startAutoDismiss(alarm: AlarmEntity, timeoutSeconds: Int, use24Hour: Boolean) {
        timeoutJob?.cancel()
        timeoutJob = serviceScope.launch {
            delay(timeoutSeconds * MILLIS_PER_SECOND)
            if (activeAlarm?.id == alarm.id) {
                notificationHelper.postMissedAlarmNotification(alarm, use24Hour, replaced = false)
                alarmRepository.dismissAlarm(alarm.id)
                stopSelf()
            }
        }
    }

    private fun stopEffects() {
        volumeJob?.cancel()
        volumeJob = null
        timeoutJob?.cancel()
        timeoutJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: IllegalStateException) {
            // Player was not in started state.
        }
        mediaPlayer?.release()
        mediaPlayer = null
        vibrator?.cancel()
        vibrator = null
    }

    override fun onDestroy() {
        stopEffects()
        activeAlarm = null
        activeAlarmHolder.setActiveAlarm(null)
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(NotificationHelper.NOTIFICATION_ALARM_ID)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START_ALARM = "com.hdg.clock.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.hdg.clock.ACTION_STOP_ALARM"
        const val SILENT_URI = "silent"
    }
}

private fun launchAlarmRingingActivity(context: Context, alarmId: Int) {
    val ringingIntent = Intent(context, AlarmRingingActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_NO_USER_ACTION
        putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
    }
    try {
        context.startActivity(ringingIntent)
    } catch (_: SecurityException) {
        // Fallback to notification fullScreenIntent when background launch is restricted.
    } catch (_: IllegalStateException) {
        // Fallback to notification fullScreenIntent when background launch is restricted.
    }
}
