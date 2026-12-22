package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.PaymentEntity
import com.example.domain.model.PaymentStatus
import com.example.domain.model.PaymentWithWorker
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {
    @Query(
        """
        SELECT 
            p.id,
            p.worker_id,
            w.name AS worker_name,
            w.role AS worker_role,
            p.amount_cents,
            p.currency_code,
            p.due_at_millis,
            p.reminder_at_millis,
            p.pay_cycle,
            p.status,
            p.alarm_enabled,
            p.notes,
            p.paid_at_millis
        FROM payments p
        INNER JOIN workers w ON w.id = p.worker_id
        ORDER BY 
            CASE WHEN p.status = 'PAID' THEN 1 ELSE 0 END ASC,
            p.due_at_millis ASC
        """
    )
    fun observePaymentsWithWorker(): Flow<List<PaymentWithWorker>>

    @Query("SELECT * FROM payments WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PaymentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payment: PaymentEntity): Long

    @Update
    suspend fun update(payment: PaymentEntity)

    @Query(
        "UPDATE payments SET status = :status, paid_at_millis = :paidAtMillis, alarm_enabled = :alarmEnabled WHERE id = :id"
    )
    suspend fun updateStatus(
        id: Long,
        status: PaymentStatus,
        paidAtMillis: Long?,
        alarmEnabled: Boolean
    )

    @Query("UPDATE payments SET reminder_at_millis = :newReminderMillis, alarm_enabled = 1 WHERE id = :id")
    suspend fun updateReminderTime(id: Long, newReminderMillis: Long)

    @Query("DELETE FROM payments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM payments WHERE status = 'PAID'")
    suspend fun deleteAllPaid()
}
