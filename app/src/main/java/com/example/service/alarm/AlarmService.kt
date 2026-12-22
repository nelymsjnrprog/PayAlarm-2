package com.example.service.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.dao.AlarmDao
import com.example.data.local.entity.AlarmRecordEntity
import com.example.domain.model.AlarmStatus
import kotlinx.coroutines.flow.Flow

class AlarmService(
    private val context: Context,
    private val alarmDao: AlarmDao
) {
    private val alarmManager: AlarmManager? =
        context.getSystemService(AlarmManager::class.java)

    val alarmsFlow: Flow<List<AlarmRecordEntity>> = alarmDao.observeAll()

    companion object {
        const val EXTRA_PAYMENT_ID = "extra_payment_id"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_AMOUNT_CENTS = "extra_amount_cents"
        const val EXTRA_CURRENCY_CODE = "extra_currency_code"
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    suspend fun schedulePaymentAlarm(
        paymentId: Long,
        label: String,
        amountCents: Long,
        currencyCode: String,
        triggerAtMillis: Long,
        status: AlarmStatus = AlarmStatus.SCHEDULED
    ): AlarmRecordEntity {
        val requestCode = paymentIdToRequestCode(paymentId)
        val isExact = registerWithAlarmManager(
            paymentId = paymentId,
            requestCode = requestCode,
            label = label,
            amountCents = amountCents,
            currencyCode = currencyCode,
            triggerAtMillis = triggerAtMillis
        )

        val existing = alarmDao.getByPaymentId(paymentId)
        val record = AlarmRecordEntity(
            id = existing?.id ?: 0L,
            paymentId = paymentId,
            requestCode = requestCode,
            label = label,
            amountCents = amountCents,
            currencyCode = currencyCode,
            triggerAtMillis = triggerAtMillis,
            isExact = isExact,
            status = status,
            updatedAtMillis = System.currentTimeMillis()
        )
        alarmDao.upsert(record)
        return record
    }

    suspend fun cancelPaymentAlarm(paymentId: Long) {
        val requestCode = paymentIdToRequestCode(paymentId)
        val pendingIntent = buildPendingIntent(
            paymentId = paymentId,
            requestCode = requestCode,
            label = "",
            amountCents = 0L,
            currencyCode = "USD"
        )
        alarmManager?.cancel(pendingIntent)
        pendingIntent.cancel()
        alarmDao.updateStatusByPaymentId(paymentId, AlarmStatus.CANCELLED)
    }

    suspend fun markTriggered(paymentId: Long) {
        alarmDao.updateStatusByPaymentId(paymentId, AlarmStatus.TRIGGERED)
    }

    suspend fun rescheduleAllActiveAlarms(): Int {
        val activeAlarms = alarmDao.getActiveAlarms()
        val now = System.currentTimeMillis()
        var restored = 0
        for (alarm in activeAlarms) {
            // Keep overdue alarms firing shortly (5s) after reboot so nothing is silently missed.
            val targetTime = if (alarm.triggerAtMillis <= now) now + 5_000L else alarm.triggerAtMillis
            val isExact = registerWithAlarmManager(
                paymentId = alarm.paymentId,
                requestCode = alarm.requestCode,
                label = alarm.label,
                amountCents = alarm.amountCents,
                currencyCode = alarm.currencyCode,
                triggerAtMillis = targetTime
            )
            alarmDao.upsert(
                alarm.copy(
                    triggerAtMillis = targetTime,
                    isExact = isExact,
                    updatedAtMillis = now
                )
            )
            restored++
        }
        return restored
    }

    private fun registerWithAlarmManager(
        paymentId: Long,
        requestCode: Int,
        label: String,
        amountCents: Long,
        currencyCode: String,
        triggerAtMillis: Long
    ): Boolean {
        val manager = alarmManager ?: return false
        val pendingIntent = buildPendingIntent(
            paymentId = paymentId,
            requestCode = requestCode,
            label = label,
            amountCents = amountCents,
            currencyCode = currencyCode
        )
        val safeTrigger = maxOf(triggerAtMillis, System.currentTimeMillis() + 2_000L)
        return if (canScheduleExactAlarms()) {
            try {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTrigger,
                    pendingIntent
                )
                true
            } catch (_: SecurityException) {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTrigger,
                    pendingIntent
                )
                false
            }
        } else {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                safeTrigger,
                pendingIntent
            )
            false
        }
    }

    private fun buildPendingIntent(
        paymentId: Long,
        requestCode: Int,
        label: String,
        amountCents: Long,
        currencyCode: String
    ): PendingIntent {
        val intent = Intent(context, PaymentAlarmReceiver::class.java).apply {
            putExtra(EXTRA_PAYMENT_ID, paymentId)
            putExtra(EXTRA_LABEL, label)
            putExtra(EXTRA_AMOUNT_CENTS, amountCents)
            putExtra(EXTRA_CURRENCY_CODE, currencyCode)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun paymentIdToRequestCode(paymentId: Long): Int {
        return (paymentId and 0x0FFFFFFFL).toInt()
    }
}
