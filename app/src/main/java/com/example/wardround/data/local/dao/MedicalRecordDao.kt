package com.example.wardround.data.local.dao

import androidx.room.*
import com.example.wardround.data.local.entity.MedicalRecordEntity
import com.example.wardround.data.local.entity.RecordStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicalRecordDao {
    @Query("SELECT * FROM medical_records WHERE roundRecordId = :roundRecordId")
    suspend fun getByRoundRecord(roundRecordId: Long): MedicalRecordEntity?

    @Query("SELECT * FROM medical_records WHERE patientId = :patientId ORDER BY date DESC")
    fun getByPatient(patientId: Long): Flow<List<MedicalRecordEntity>>

    @Query("SELECT * FROM medical_records WHERE id = :id")
    suspend fun getById(id: Long): MedicalRecordEntity?

    @Query("SELECT * FROM medical_records ORDER BY date DESC")
    suspend fun getAllSync(): List<MedicalRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: MedicalRecordEntity): Long

    @Update
    suspend fun update(record: MedicalRecordEntity)

    @Query("UPDATE medical_records SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: RecordStatus)

    @Query("DELETE FROM medical_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}