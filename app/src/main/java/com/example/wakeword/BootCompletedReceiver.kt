package com.example.wakeword

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val TAG = "BootCompletedReceiver"

/**
 * Respects user Auto Start preference after reboot. On Android 14+ (API 34+), OS policy
 * restricts starting microphone foreground services directly from BOOT_COMPLETED; when
 * blocked by the OS, posts a clear tap-to-resume notification instead of failing silently.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(context.applicationContext).getSettingsSnapshot()
                if (settings.autoStartEnabled && settings.wakeWordEnabled) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        // Android 14+ restricts starting FGS_TYPE_MICROPHONE from BOOT_COMPLETED.
                        postResumeWakeWordNotification(context.applicationContext)
                    } else {
                        try {
                            WakeWordService.start(context.applicationContext)
                        } catch (e: Exception) {
                            Log.w(TAG, "OS prevented boot wake-word start; posting notification", e)
                            postResumeWakeWordNotification(context.applicationContext)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postResumeWakeWordNotification(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                WakeWordService.CHANNEL_ID,
                "Hey ARJAL Wake-Word Service",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pi = PendingIntent.getActivity(
            context,
            2,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, WakeWordService.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Resume Hey ARJAL")
            .setContentText("Tap to re-enable Hey ARJAL wake-word listening after device restart.")
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        try {
            manager.notify(WakeWordService.NOTIFICATION_ID + 1, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS not granted; skipping boot resume reminder", e)
        }
    }
}
