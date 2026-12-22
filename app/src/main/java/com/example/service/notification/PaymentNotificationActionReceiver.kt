package com.example.service.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.PayAlarmApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PaymentNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val paymentId = intent.getLongExtra(NotificationService.EXTRA_PAYMENT_ID, -1L)
        val notificationId = intent.getIntExtra(NotificationService.EXTRA_NOTIFICATION_ID, -1)
        if (paymentId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as PayAlarmApplication

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    NotificationService.ACTION_MARK_PAID -> {
                        app.paymentService.markAsPaid(paymentId)
                    }
                    NotificationService.ACTION_SNOOZE_1H -> {
                        app.paymentService.snoozePayment(paymentId, durationMillis = 3_600_000L)
                    }
                }
                if (notificationId > 0) {
                    app.notificationService.cancelNotification(notificationId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
