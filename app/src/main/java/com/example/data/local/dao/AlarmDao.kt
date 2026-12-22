package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.AlarmRecordEntity
import com.example.domain.model.AlarmStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarm_records ORDER BY CASE WHEN status IN ('SCHEDULED', 'SNOOZED') THEN 0 ELSE 1 END ASC, trigger_at_millis ASC")
    fun observeAll(): Flow<List<AlarmRecordEntity>>

    @Query("SELECT * FROM alarm_records WHERE status IN ('SCHEDULED', 'SNOOZED') ORDER BY trigger_at_millis ASC")
    suspend fun getActiveAlarms(): List<AlarmRecordEntity>

    @Query("SELECT * FROM alarm_records WHERE payment_id = :paymentId LIMIT 1")
    suspend fun getByPaymentId(paymentId: Long): AlarmRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: AlarmRecordEntity): Long

    @Query("UPDATE alarm_records SET status = :status, updated_at_millis = :updatedAt WHERE payment_id = :paymentId")
    suspend fun updateStatusByPaymentId(paymentId: Long, status: AlarmStatus, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM alarm_records WHERE payment_id = :paymentId")
    suspend fun deleteByPaymentId(paymentId: Long)
}
