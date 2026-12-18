package com.example.ui.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R

object NotificationHelper {
    private const val CHANNEL_ID = "moneytrack_coin_notify_v1"
    private const val CHANNEL_NAME = "MoneyTrack Activity"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = Uri.parse("android.resource://${context.packageName}/${R.raw.coin_notify}")
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Plays the MoneyTrack coin ringtone when a track or task is completed"
                setSound(soundUri, audioAttributes)
                enableVibration(true)
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun notifyTrackCompleted(context: Context, detailMessage: String) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        playCoinRingtone(appContext)

        val canPost = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (!canPost) return

        try {
            val soundUri = Uri.parse("android.resource://${appContext.packageName}/${R.raw.coin_notify}")
            val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("THANKS FOR USING")
                .setContentText(detailMessage)
                .setStyle(NotificationCompat.BigTextStyle().bigText("THANKS FOR USING MoneyTrack! $detailMessage"))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setSound(soundUri)
                .setAutoCancel(true)
                .build()

            val notificationId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt().coerceAtLeast(1)
            NotificationManagerCompat.from(appContext).notify(notificationId, notification)
        } catch (e: SecurityException) {
            Log.w("NotificationHelper", "Notification permission not granted", e)
        }
    }

    private fun playCoinRingtone(context: Context) {
        try {
            val player = MediaPlayer.create(context, R.raw.coin_notify) ?: return
            player.setOnCompletionListener { mp ->
                try {
                    mp.release()
                } catch (_: Exception) {
                }
            }
            player.setOnErrorListener { mp, _, _ ->
                try {
                    mp.release()
                } catch (_: Exception) {
                }
                true
            }
            player.start()
        } catch (e: Exception) {
            Log.w("NotificationHelper", "Could not play coin ringtone: ${e.message}")
        }
    }
}
