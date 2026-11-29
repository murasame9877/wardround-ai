package com.example.wardround.data.local.dao

import androidx.room.*
import com.example.wardround.data.local.entity.ConflictEventEntity
import com.example.wardround.data.local.entity.ConflictStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ConflictEventDao {
    @Query("SELECT * FROM conflict_events ORDER BY timestamp DESC")
    fun getAll(): Flow<List<ConflictEventEntity>>

    @Query("SELECT * FROM conflict_events WHERE id = :id")
    suspend fun getById(id: Long): ConflictEventEntity?

    @Query("SELECT * FROM conflict_events WHERE patientId = :patientId ORDER BY timestamp DESC")
    fun getByPatient(patientId: Long): Flow<List<ConflictEventEntity>>

    @Query("SELECT * FROM conflict_events WHERE conflictStatus = :status ORDER BY timestamp DESC")
    fun getByStatus(status: ConflictStatus): Flow<List<ConflictEventEntity>>

    @Query("SELECT * FROM conflict_events ORDER BY timestamp DESC")
    suspend fun getAllSync(): List<ConflictEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: ConflictEventEntity): Long

    @Update
    suspend fun update(event: ConflictEventEntity)

    @Query("UPDATE conflict_events SET conflictStatus = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: ConflictStatus)

    @Query("UPDATE conflict_events SET patientId = :patientId WHERE segmentId = :segmentId")
    suspend fun updatePatientForSegment(segmentId: Long, patientId: Long)
}