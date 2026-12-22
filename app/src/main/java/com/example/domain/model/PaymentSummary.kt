package com.example.domain.model

import androidx.room.ColumnInfo

data class PaymentWithWorker(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "worker_id") val workerId: Long,
    @ColumnInfo(name = "worker_name") val workerName: String,
    @ColumnInfo(name = "worker_role") val workerRole: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "due_at_millis") val dueAtMillis: Long,
    @ColumnInfo(name = "reminder_at_millis") val reminderAtMillis: Long,
    @ColumnInfo(name = "pay_cycle") val payCycle: PayCycle,
    @ColumnInfo(name = "status") val status: PaymentStatus,
    @ColumnInfo(name = "alarm_enabled") val alarmEnabled: Boolean,
    @ColumnInfo(name = "notes") val notes: String,
    @ColumnInfo(name = "paid_at_millis") val paidAtMillis: Long?
) {
    fun isOverdue(nowMillis: Long): Boolean =
        status != PaymentStatus.PAID && dueAtMillis < nowMillis
}

data class DashboardMetrics(
    val activeWorkerCount: Int = 0,
    val upcomingPaymentCount: Int = 0,
    val overduePaymentCount: Int = 0,
    val armedAlarmCount: Int = 0,
    /** Sum of unpaid upcoming payments falling on the earliest upcoming pay day only. */
    val upcomingDueTotalCents: Long = 0L,
    val upcomingDueCurrencyCode: String = "USD",
    val upcomingDueDateMillis: Long? = null,
    val upcomingDueCount: Int = 0,
    val nextAlarmMillis: Long? = null,
    val nextAlarmLabel: String? = null
)

data class AppSettings(
    val currency: CurrencyOption = CurrencyOption.USD,
    val defaultLeadTime: LeadTimeOption = LeadTimeOption.ONE_HOUR,
    val soundMode: AlarmSoundMode = AlarmSoundMode.SYSTEM_ALARM,
    val vibrationEnabled: Boolean = true,
    val autoCheckUpdates: Boolean = false,
    val lastUpdateCheckMillis: Long = 0L
)
