package com.example.data.local.database

import androidx.room.TypeConverter
import com.example.domain.model.AlarmStatus
import com.example.domain.model.PayCycle
import com.example.domain.model.PaymentStatus

class Converters {
    @TypeConverter
    fun fromPayCycle(value: PayCycle): String = value.name

    @TypeConverter
    fun toPayCycle(value: String): PayCycle =
        runCatching { PayCycle.valueOf(value) }.getOrDefault(PayCycle.MONTHLY)

    @TypeConverter
    fun fromPaymentStatus(value: PaymentStatus): String = value.name

    @TypeConverter
    fun toPaymentStatus(value: String): PaymentStatus =
        runCatching { PaymentStatus.valueOf(value) }.getOrDefault(PaymentStatus.UPCOMING)

    @TypeConverter
    fun fromAlarmStatus(value: AlarmStatus): String = value.name

    @TypeConverter
    fun toAlarmStatus(value: String): AlarmStatus =
        runCatching { AlarmStatus.valueOf(value) }.getOrDefault(AlarmStatus.SCHEDULED)
}
