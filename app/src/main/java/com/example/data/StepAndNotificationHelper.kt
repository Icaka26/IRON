package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import java.util.Locale

class IronDeviceBridge(private val context: Context) {

    companion object {
        private const val CHANNEL_LIVE_WORKOUT = "iron_live_workout"
        private const val CHANNEL_REMINDERS = "iron_smart_reminders"
        private const val NOTIF_ID_LIVE_TIMER = 4101
        private const val NOTIF_ID_REMINDER = 4102
    }

    init {
        ensureNotificationChannels()
    }

    private fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val liveChannel = NotificationChannel(
                CHANNEL_LIVE_WORKOUT,
                "IRON Live Workout Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Lock-screen countdown timer for active rest intervals."
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "IRON Smart Reminders & PR Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Meal timing, hydration, pre-workout fuel, and PR milestone celebrations."
            }
            manager.createNotificationChannel(liveChannel)
            manager.createNotificationChannel(reminderChannel)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun updateLiveWorkoutNotification(
        exerciseLabel: String,
        remainingSeconds: Int,
        paused: Boolean
    ) {
        if (!hasNotificationPermission()) return
        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)
        val status = if (paused) "Paused" else "Resting"
        val notification = NotificationCompat.Builder(context, CHANNEL_LIVE_WORKOUT)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("IRON • Live Workout ($formatted)")
            .setContentText("$exerciseLabel • $status")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_LIVE_TIMER, notification)
        } catch (_: SecurityException) {
            // Permission revoked mid-session
        }
    }

    fun clearLiveWorkoutNotification() {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIF_ID_LIVE_TIMER)
        } catch (_: Exception) {
        }
    }

    fun postSmartAlert(title: String, body: String) {
        if (!hasNotificationPermission()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_REMINDER, notification)
        } catch (_: SecurityException) {
        }
    }

    fun pulseHaptic(heavy: Boolean = false) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            val durationMs = if (heavy) 110L else 28L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(
                        durationMs,
                        if (heavy) VibrationEffect.DEFAULT_AMPLITUDE else 90
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }

    fun readHardwareStepSensor(onResult: (Int?) -> Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (sensorManager == null || stepSensor == null) {
            onResult(null)
            return
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val steps = event?.values?.firstOrNull()?.toInt()
                sensorManager.unregisterListener(this)
                onResult(steps)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
    }
}
