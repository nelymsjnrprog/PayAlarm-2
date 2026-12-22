package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.PayCycle

@Entity(
    tableName = "workers",
    indices = [Index(value = ["name"])]
)
data class WorkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "role") val role: String = "",
    @ColumnInfo(name = "phone_or_ref") val phoneOrRef: String = "",
    @ColumnInfo(name = "default_amount_cents") val defaultAmountCents: Long = 0L,
    @ColumnInfo(name = "currency_code") val currencyCode: String = "USD",
    @ColumnInfo(name = "pay_cycle") val payCycle: PayCycle = PayCycle.MONTHLY,
    @ColumnInfo(name = "start_date_millis") val startDateMillis: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long = System.currentTimeMillis()
)
