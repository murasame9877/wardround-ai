package com.example.wardround.data.repository

import com.example.wardround.data.local.dao.*
import com.example.wardround.data.local.entity.*
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoundRepository @Inject constructor(
    private val roundRecordDao: RoundRecordDao,
    private val transcriptSegmentDao: TranscriptSegmentDao,
    private val medicalRecordDao: MedicalRecordDao,
    private val conflictEventDao: ConflictEventDao
) {
    // ---- Round Records ----

    fun getByPatient(patientId: Long): Flow<List<RoundRecordEntity>> =
        roundRecordDao.getByPatient(patientId)

    fun getByDate(date: String): Flow<List<RoundRecordEntity>> =
        roundRecordDao.getByDate(date)

    suspend fun getByDateSync(date: String): List<RoundRecordEntity> =
        roundRecordDao.getByDateSync(date)

    suspend fun getRoundById(id: Long): RoundRecordEntity? =
        roundRecordDao.getById(id)

    fun getAllDates(): Flow<List<String>> = roundRecordDao.getAllDates()

    suspend fun createRound(
        patientId: Long = 0,
        startTime: Long,
        endTime: Long = startTime,
        durationSeconds: Int = 0,
        audioFilePath: String = "",
        hasConflict: Boolean = false
    ): Long {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(startTime))
        val record = RoundRecordEntity(
            patientId = patientId,
            date = date,
            startTime = startTime,
            endTime = endTime,
            durationSeconds = durationSeconds,
            audioFilePath = audioFilePath,
            hasConflict = hasConflict
        )
        return roundRecordDao.insert(record)
    }

    suspend fun updateRound(record: RoundRecordEntity) = roundRecordDao.update(record)

    suspend fun deleteRound(record: RoundRecordEntity) = roundRecordDao.delete(record)

    // ---- Transcript Segments ----

    suspend fun getSegmentsByRound(roundRecordId: Long): List<TranscriptSegmentEntity> =
        transcriptSegmentDao.getByRoundRecord(roundRecordId)

    /**
     * 按日期获取所有分段（用于日历视图）
     * 先查该日期的所有Round，再查各Round下的Segments
     */
    suspend fun getSegmentsByDate(date: String): List<TranscriptSegmentEntity> {
        val rounds = roundRecordDao.getByDateSync(date)
        return rounds.flatMap { transcriptSegmentDao.getByRoundRecord(it.id) }
    }

    suspend fun getSegmentById(id: Long): TranscriptSegmentEntity? =
        transcriptSegmentDao.getById(id)

    fun getConflictSegments(): Flow<List<TranscriptSegmentEntity>> =
        transcriptSegmentDao.getConflictSegments()

    suspend fun addSegment(segment: TranscriptSegmentEntity): Long =
        transcriptSegmentDao.insert(segment)

    suspend fun addSegments(segments: List<TranscriptSegmentEntity>) =
        transcriptSegmentDao.insertAll(segments)

    suspend fun matchPatientToSegment(segmentId: Long, patientId: Long, patientName: String) {
        transcriptSegmentDao.matchPatient(segmentId, patientId, patientName)
        conflictEventDao.updatePatientForSegment(segmentId, patientId)
    }

    suspend fun unmatchPatientFromSegment(segmentId: Long) =
        transcriptSegmentDao.unmatchPatient(segmentId)

    // ---- Medical Records ----

    suspend fun getMedicalRecordByRound(roundRecordId: Long): MedicalRecordEntity? =
        medicalRecordDao.getByRoundRecord(roundRecordId)

    fun getMedicalRecordsByPatient(patientId: Long): Flow<List<MedicalRecordEntity>> =
        medicalRecordDao.getByPatient(patientId)

    suspend fun getMedicalRecordById(id: Long): MedicalRecordEntity? =
        medicalRecordDao.getById(id)

    suspend fun saveMedicalRecord(record: MedicalRecordEntity): Long =
        medicalRecordDao.insert(record)

    suspend fun updateMedicalRecord(record: MedicalRecordEntity) =
        medicalRecordDao.update(record)

    suspend fun updateMedicalRecordStatus(id: Long, status: RecordStatus) =
        medicalRecordDao.updateStatus(id, status)

    suspend fun deleteMedicalRecord(id: Long) =
        medicalRecordDao.deleteById(id)
}