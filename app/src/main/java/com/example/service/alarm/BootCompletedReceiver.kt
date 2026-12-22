package com.example.service.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.PayAlarmApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    private val recoveryActions = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_LOCKED_BOOT_COMPLETED,
        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED,
        Intent.ACTION_MY_PACKAGE_REPLACED
    )

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in recoveryActions) return

        val pendingResult = goAsync()
        val app = context.applicationContext as PayAlarmApplication

        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.notificationService.ensureChannels()
                app.alarmService.rescheduleAllActiveAlarms()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
