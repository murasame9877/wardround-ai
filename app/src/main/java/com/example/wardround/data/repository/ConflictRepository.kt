package com.example.wardround.data.repository

import com.example.wardround.data.local.dao.ConflictEventDao
import com.example.wardround.data.local.entity.ConflictEventEntity
import com.example.wardround.data.local.entity.ConflictStatus
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConflictRepository @Inject constructor(
    private val conflictEventDao: ConflictEventDao
) {
    fun getAll(): Flow<List<ConflictEventEntity>> = conflictEventDao.getAll()

    fun getByPatient(patientId: Long): Flow<List<ConflictEventEntity>> =
        conflictEventDao.getByPatient(patientId)

    fun getByStatus(status: ConflictStatus): Flow<List<ConflictEventEntity>> =
        conflictEventDao.getByStatus(status)

    suspend fun getById(id: Long): ConflictEventEntity? = conflictEventDao.getById(id)

    suspend fun addEvent(event: ConflictEventEntity): Long = conflictEventDao.insert(event)

    suspend fun updateStatus(id: Long, status: ConflictStatus) =
        conflictEventDao.updateStatus(id, status)
}