package com.example.wardround.data.local.dao

import androidx.room.*
import com.example.wardround.data.local.entity.RoundRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoundRecordDao {
    @Query("SELECT * FROM round_records WHERE patientId = :patientId ORDER BY date DESC")
    fun getByPatient(patientId: Long): Flow<List<RoundRecordEntity>>

    @Query("SELECT * FROM round_records WHERE date = :date ORDER BY startTime ASC")
    fun getByDate(date: String): Flow<List<RoundRecordEntity>>

    @Query("SELECT * FROM round_records WHERE date = :date ORDER BY startTime ASC")
    suspend fun getByDateSync(date: String): List<RoundRecordEntity>

    @Query("SELECT * FROM round_records WHERE id = :id")
    suspend fun getById(id: Long): RoundRecordEntity?

    @Query("SELECT * FROM round_records WHERE hasConflict = 1 ORDER BY date DESC")
    fun getConflictRecords(): Flow<List<RoundRecordEntity>>

    @Query("SELECT * FROM round_records ORDER BY date DESC")
    suspend fun getAllSync(): List<RoundRecordEntity>

    @Query("SELECT DISTINCT date FROM round_records ORDER BY date DESC")
    fun getAllDates(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: RoundRecordEntity): Long

    @Update
    suspend fun update(record: RoundRecordEntity)

    @Delete
    suspend fun delete(record: RoundRecordEntity)
}