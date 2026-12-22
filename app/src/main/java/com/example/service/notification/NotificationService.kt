package com.example.service.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.util.FormatUtils
import com.example.domain.model.AlarmSoundMode
import com.example.domain.model.AppSettings

class NotificationService(private val context: Context) {

    companion object {
        const val CHANNEL_PAYMENT_ALARM = "payalarm_channel_alarm"
        const val CHANNEL_PAYMENT_CHIME = "payalarm_channel_chime"
        const val CHANNEL_PAYMENT_SILENT = "payalarm_channel_silent"

        const val ACTION_MARK_PAID = "com.example.payalarm.ACTION_MARK_PAID"
        const val ACTION_SNOOZE_1H = "com.example.payalarm.ACTION_SNOOZE_1H"

        const val EXTRA_PAYMENT_ID = "extra_payment_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        private const val TEST_NOTIFICATION_ID = 900_001
    }

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val chimeSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val alarmAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val chimeAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmChannel = NotificationChannel(
            CHANNEL_PAYMENT_ALARM,
            context.getString(R.string.channel_payment_alarms_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_payment_alarms_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 200, 400)
            setSound(alarmSound, alarmAttributes)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }

        val chimeChannel = NotificationChannel(
            CHANNEL_PAYMENT_CHIME,
            "${context.getString(R.string.channel_payment_alarms_name)} (Chime)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_payment_alarms_desc)
            enableVibration(true)
            setSound(chimeSound, chimeAttributes)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }

        val silentChannel = NotificationChannel(
            CHANNEL_PAYMENT_SILENT,
            context.getString(R.string.channel_payment_silent_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_payment_silent_desc)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }

        manager.createNotificationChannels(listOf(alarmChannel, chimeChannel, silentChannel))
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showPaymentDueNotification(
        paymentId: Long,
        workerName: String,
        amountCents: Long,
        currencyCode: String,
        settings: AppSettings
    ): Boolean {
        ensureChannels()
        if (!hasNotificationPermission()) return false

        val notificationId = paymentId.toInt() and 0x7FFFFFFF
        val formattedAmount = FormatUtils.formatMoney(amountCents, currencyCode)
        val channelId = when (settings.soundMode) {
            AlarmSoundMode.SYSTEM_ALARM -> CHANNEL_PAYMENT_ALARM
            AlarmSoundMode.NOTIFICATION_CHIME -> CHANNEL_PAYMENT_CHIME
            AlarmSoundMode.SILENT -> CHANNEL_PAYMENT_SILENT
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markPaidIntent = Intent(context, PaymentNotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_PAID
            putExtra(EXTRA_PAYMENT_ID, paymentId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val markPaidPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 100_000,
            markPaidIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, PaymentNotificationActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_1H
            putExtra(EXTRA_PAYMENT_ID, paymentId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 200_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.notif_payment_due_title, workerName))
            .setContentText(context.getString(R.string.notif_payment_due_body, formattedAmount))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, context.getString(R.string.notif_action_mark_paid), markPaidPendingIntent)
            .addAction(0, context.getString(R.string.notif_action_snooze), snoozePendingIntent)

        if (settings.vibrationEnabled && settings.soundMode != AlarmSoundMode.SILENT) {
            builder.setVibrate(longArrayOf(0, 400, 200, 400))
        }

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showTestNotification(settings: AppSettings): Boolean {
        ensureChannels()
        if (!hasNotificationPermission()) return false

        val channelId = when (settings.soundMode) {
            AlarmSoundMode.SYSTEM_ALARM -> CHANNEL_PAYMENT_ALARM
            AlarmSoundMode.NOTIFICATION_CHIME -> CHANNEL_PAYMENT_CHIME
            AlarmSoundMode.SILENT -> CHANNEL_PAYMENT_SILENT
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            TEST_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.notif_test_title))
            .setContentText(context.getString(R.string.notif_test_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        return try {
            NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelNotification(notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
