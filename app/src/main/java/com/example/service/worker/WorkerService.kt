package com.example.service.worker

import com.example.data.local.dao.WorkerDao
import com.example.data.local.entity.WorkerEntity
import com.example.domain.model.PayCycle
import kotlinx.coroutines.flow.Flow

class WorkerService(private val workerDao: WorkerDao) {

    val workersFlow: Flow<List<WorkerEntity>> = workerDao.observeAll()
    val activeCountFlow: Flow<Int> = workerDao.observeActiveCount()

    suspend fun getWorkerById(id: Long): WorkerEntity? = workerDao.getById(id)

    suspend fun addWorker(
        name: String,
        role: String,
        phoneOrRef: String,
        defaultAmountCents: Long,
        currencyCode: String,
        payCycle: PayCycle,
        startDateMillis: Long,
        notes: String
    ): Long {
        val entity = WorkerEntity(
            name = name.trim(),
            role = role.trim(),
            phoneOrRef = phoneOrRef.trim(),
            defaultAmountCents = defaultAmountCents.coerceAtLeast(0L),
            currencyCode = currencyCode,
            payCycle = payCycle,
            startDateMillis = startDateMillis,
            notes = notes.trim(),
            isActive = true,
            createdAtMillis = System.currentTimeMillis()
        )
        return workerDao.insert(entity)
    }

    suspend fun toggleActive(worker: WorkerEntity) {
        workerDao.update(worker.copy(isActive = !worker.isActive))
    }

    suspend fun deleteWorker(workerId: Long) {
        workerDao.deleteById(workerId)
    }
}
