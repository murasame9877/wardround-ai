package com.example.wardround.data.local.dao

import androidx.room.*
import com.example.wardround.data.local.entity.TranscriptSegmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptSegmentDao {
    @Query("SELECT * FROM transcript_segments WHERE roundRecordId = :roundRecordId ORDER BY segmentIndex ASC")
    suspend fun getByRoundRecord(roundRecordId: Long): List<TranscriptSegmentEntity>

    @Query("SELECT * FROM transcript_segments WHERE id = :id")
    suspend fun getById(id: Long): TranscriptSegmentEntity?

    @Query("SELECT * FROM transcript_segments WHERE tensionLevel IN ('SUSPECTED', 'SEVERE') ORDER BY segmentIndex ASC")
    fun getConflictSegments(): Flow<List<TranscriptSegmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(segment: TranscriptSegmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(segments: List<TranscriptSegmentEntity>)

    @Update
    suspend fun update(segment: TranscriptSegmentEntity)

    @Query("UPDATE transcript_segments SET patientId = :patientId, patientName = :patientName, isMatched = 1 WHERE id = :id")
    suspend fun matchPatient(id: Long, patientId: Long, patientName: String)

    @Query("UPDATE transcript_segments SET patientId = NULL, patientName = NULL, isMatched = 0 WHERE id = :id")
    suspend fun unmatchPatient(id: Long)
}