package com.example.service.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.PayAlarmApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PaymentAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val paymentId = intent.getLongExtra(AlarmService.EXTRA_PAYMENT_ID, -1L)
        if (paymentId <= 0L) return

        val label = intent.getStringExtra(AlarmService.EXTRA_LABEL).orEmpty().ifBlank { "Worker Payment" }
        val amountCents = intent.getLongExtra(AlarmService.EXTRA_AMOUNT_CENTS, 0L)
        val currencyCode = intent.getStringExtra(AlarmService.EXTRA_CURRENCY_CODE).orEmpty().ifBlank { "USD" }

        val pendingResult = goAsync()
        val app = context.applicationContext as PayAlarmApplication

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.settingsStore.getSnapshot()
                app.notificationService.showPaymentDueNotification(
                    paymentId = paymentId,
                    workerName = label,
                    amountCents = amountCents,
                    currencyCode = currencyCode,
                    settings = settings
                )
                app.alarmService.markTriggered(paymentId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
