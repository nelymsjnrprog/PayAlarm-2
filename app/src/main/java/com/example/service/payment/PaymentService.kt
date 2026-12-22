package com.example.service.payment

import com.example.data.local.dao.AlarmDao
import com.example.data.local.dao.PaymentDao
import com.example.data.local.dao.WorkerDao
import com.example.data.local.entity.PaymentEntity
import com.example.domain.model.AlarmStatus
import com.example.domain.model.PayCycle
import com.example.domain.model.PaymentStatus
import com.example.domain.model.PaymentWithWorker
import com.example.service.alarm.AlarmService
import kotlinx.coroutines.flow.Flow

class PaymentService(
    private val paymentDao: PaymentDao,
    private val workerDao: WorkerDao,
    private val alarmDao: AlarmDao,
    private val alarmService: AlarmService
) {
    val paymentsFlow: Flow<List<PaymentWithWorker>> = paymentDao.observePaymentsWithWorker()

    suspend fun schedulePayment(
        workerId: Long,
        amountCents: Long,
        currencyCode: String,
        dueAtMillis: Long,
        leadMinutes: Int,
        payCycle: PayCycle,
        alarmEnabled: Boolean,
        notes: String
    ): Long {
        val worker = workerDao.getById(workerId)
        val reminderAtMillis = maxOf(
            dueAtMillis - leadMinutes * 60_000L,
            System.currentTimeMillis() + 5_000L
        )
        val initialStatus = if (dueAtMillis <= System.currentTimeMillis()) {
            PaymentStatus.DUE
        } else {
            PaymentStatus.UPCOMING
        }

        val paymentId = paymentDao.insert(
            PaymentEntity(
                workerId = workerId,
                amountCents = amountCents.coerceAtLeast(0L),
                currencyCode = currencyCode,
                dueAtMillis = dueAtMillis,
                reminderAtMillis = reminderAtMillis,
                payCycle = payCycle,
                status = initialStatus,
                alarmEnabled = alarmEnabled,
                notes = notes.trim()
            )
        )

        if (alarmEnabled) {
            alarmService.schedulePaymentAlarm(
                paymentId = paymentId,
                label = worker?.name ?: "Worker Payment",
                amountCents = amountCents,
                currencyCode = currencyCode,
                triggerAtMillis = reminderAtMillis,
                status = AlarmStatus.SCHEDULED
            )
        }
        return paymentId
    }

    suspend fun markAsPaid(paymentId: Long) {
        paymentDao.updateStatus(
            id = paymentId,
            status = PaymentStatus.PAID,
            paidAtMillis = System.currentTimeMillis(),
            alarmEnabled = false
        )
        alarmService.cancelPaymentAlarm(paymentId)
    }

    suspend fun toggleAlarm(payment: PaymentWithWorker) {
        val enable = !payment.alarmEnabled
        val entity = paymentDao.getById(payment.id) ?: return
        paymentDao.update(entity.copy(alarmEnabled = enable))
        if (enable && entity.status != PaymentStatus.PAID) {
            val triggerAt = maxOf(entity.reminderAtMillis, System.currentTimeMillis() + 5_000L)
            alarmService.schedulePaymentAlarm(
                paymentId = entity.id,
                label = payment.workerName,
                amountCents = entity.amountCents,
                currencyCode = entity.currencyCode,
                triggerAtMillis = triggerAt
            )
        } else {
            alarmService.cancelPaymentAlarm(entity.id)
        }
    }

    suspend fun snoozePayment(paymentId: Long, durationMillis: Long) {
        val entity = paymentDao.getById(paymentId) ?: return
        val worker = workerDao.getById(entity.workerId)
        val newTrigger = System.currentTimeMillis() + durationMillis
        paymentDao.updateReminderTime(paymentId, newTrigger)
        alarmService.schedulePaymentAlarm(
            paymentId = paymentId,
            label = worker?.name ?: "Worker Payment",
            amountCents = entity.amountCents,
            currencyCode = entity.currencyCode,
            triggerAtMillis = newTrigger,
            status = AlarmStatus.SNOOZED
        )
    }

    suspend fun deletePayment(paymentId: Long) {
        alarmService.cancelPaymentAlarm(paymentId)
        alarmDao.deleteByPaymentId(paymentId)
        paymentDao.deleteById(paymentId)
    }

    suspend fun clearPaidHistory() {
        paymentDao.deleteAllPaid()
    }
}
