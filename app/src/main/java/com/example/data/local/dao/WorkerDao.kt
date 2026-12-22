package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.WorkerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkerDao {
    @Query("SELECT * FROM workers ORDER BY is_active DESC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<WorkerEntity>>

    @Query("SELECT COUNT(*) FROM workers WHERE is_active = 1")
    fun observeActiveCount(): Flow<Int>

    @Query("SELECT * FROM workers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WorkerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(worker: WorkerEntity): Long

    @Update
    suspend fun update(worker: WorkerEntity)

    @Delete
    suspend fun delete(worker: WorkerEntity)

    @Query("DELETE FROM workers WHERE id = :id")
    suspend fun deleteById(id: Long)
}
