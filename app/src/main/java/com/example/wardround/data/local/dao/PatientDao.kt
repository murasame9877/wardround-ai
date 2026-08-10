package com.example.wardround.data.local.dao

import androidx.room.*
import com.example.wardround.data.local.entity.PatientEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PatientDao {
    @Query("SELECT * FROM patients WHERE isActive = 1 ORDER BY bedNumber ASC")
    fun getAllActive(): Flow<List<PatientEntity>>

    @Query("SELECT * FROM patients WHERE isActive = 1 ORDER BY bedNumber ASC")
    suspend fun getAllActiveSync(): List<PatientEntity>

    @Query("SELECT * FROM patients WHERE id = :id")
    suspend fun getById(id: Long): PatientEntity?

    @Query("SELECT * FROM patients WHERE name LIKE '%' || :query || '%' OR bedNumber LIKE '%' || :query || '%'")
    suspend fun search(query: String): List<PatientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(patient: PatientEntity): Long

    @Update
    suspend fun update(patient: PatientEntity)

    @Query("UPDATE patients SET isActive = 0 WHERE id = :id")
    suspend fun deactivate(id: Long)

    @Delete
    suspend fun delete(patient: PatientEntity)
}