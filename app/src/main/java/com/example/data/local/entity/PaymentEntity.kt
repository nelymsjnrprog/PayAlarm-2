package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.PayCycle
import com.example.domain.model.PaymentStatus

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["worker_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["worker_id"]),
        Index(value = ["due_at_millis"]),
        Index(value = ["status"])
    ]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "worker_id") val workerId: Long,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String = "USD",
    @ColumnInfo(name = "due_at_millis") val dueAtMillis: Long,
    @ColumnInfo(name = "reminder_at_millis") val reminderAtMillis: Long,
    @ColumnInfo(name = "pay_cycle") val payCycle: PayCycle = PayCycle.MONTHLY,
    @ColumnInfo(name = "status") val status: PaymentStatus = PaymentStatus.UPCOMING,
    @ColumnInfo(name = "alarm_enabled") val alarmEnabled: Boolean = true,
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "paid_at_millis") val paidAtMillis: Long? = null,
    @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long = System.currentTimeMillis()
)
