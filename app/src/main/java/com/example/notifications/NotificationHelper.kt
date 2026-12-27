package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.EmailMessageEntity
import com.example.domain.AppUpdateInfo

object NotificationHelper {
    const val CHANNEL_ID = "maildrop_incoming_mail"
    const val CHANNEL_UPDATES_ID = "maildrop_app_updates_v2"
    const val EXTRA_MESSAGE_ID = "extra_message_id"
    const val EXTRA_OTP_CODE = "extra_otp_code"
    private const val UPDATE_NOTIFICATION_ID = 9001
    private const val ALLOWED_RELEASE_PREFIX = "https://github.com/Yogeshkh-debug/Maildrop/"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNewEmailNotification(context: Context, message: EmailMessageEntity, recipientAddress: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_MESSAGE_ID, message.id)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            message.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyPreview = buildString {
            if (!message.extractedOtp.isNullOrBlank()) {
                append("Code: ${message.extractedOtp}  •  ")
            }
            append(message.intro.ifBlank { "Tap to read safely with Tracker Shield." })
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_maildrop)
            .setContentTitle(message.subject.ifBlank { message.senderName })
            .setContentText(bodyPreview)
            .setSubText(recipientAddress)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyPreview))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        val otp = message.extractedOtp
        if (!otp.isNullOrBlank()) {
            val copyIntent = Intent(context, CopyOtpReceiver::class.java).apply {
                putExtra(EXTRA_OTP_CODE, otp)
            }
            val copyPendingIntent = PendingIntent.getBroadcast(
                context,
                otp.hashCode(),
                copyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_stat_maildrop,
                "Copy $otp",
                copyPendingIntent
            )
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(message.id.hashCode(), builder.build())
        }
    }

    fun ensureUpdatesChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_UPDATES_ID,
                context.getString(R.string.notification_updates_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_updates_channel_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun showUpdateAvailableNotification(context: Context, update: AppUpdateInfo): Boolean {
        if (!hasNotificationPermission(context)) return false
        val safeUrl = update.releaseUrl.trim()
        if (!safeUrl.startsWith(ALLOWED_RELEASE_PREFIX, ignoreCase = true)) return false

        ensureUpdatesChannel(context)

        val openReleaseIntent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            openReleaseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES_ID)
            .setSmallIcon(R.drawable.ic_stat_maildrop)
            .setContentTitle("Maildrop Update Ready (${update.versionLabel})")
            .setContentText("Tap to download the latest APK release.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(update.releaseNotes))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }
}
