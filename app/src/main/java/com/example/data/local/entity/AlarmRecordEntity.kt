package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AlarmStatus

@Entity(
    tableName = "alarm_records",
    foreignKeys = [
        ForeignKey(
            entity = PaymentEntity::class,
            parentColumns = ["id"],
            childColumns = ["payment_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["payment_id"], unique = true),
        Index(value = ["trigger_at_millis"]),
        Index(value = ["status"])
    ]
)
data class AlarmRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "payment_id") val paymentId: Long,
    @ColumnInfo(name = "request_code") val requestCode: Int,
    @ColumnInfo(name = "label") val label: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "trigger_at_millis") val triggerAtMillis: Long,
    @ColumnInfo(name = "is_exact") val isExact: Boolean,
    @ColumnInfo(name = "status") val status: AlarmStatus = AlarmStatus.SCHEDULED,
    @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long = System.currentTimeMillis()
)
