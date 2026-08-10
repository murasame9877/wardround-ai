package com.example.wardround.domain.recording

import com.example.wardround.data.local.entity.TensionLevel
import com.example.wardround.data.local.entity.TranscriptSegmentEntity
import com.example.wardround.data.repository.RoundRepository
import javax.inject.Inject
import javax.inject.Singleton

interface PersistenceService {
    suspend fun saveRecordingSession(
        pcmFilePath: String,
        durationSeconds: Int,
        segments: List<AsrSegmentData>
    ): Result<Long>
}

@Singleton
class PersistenceServiceImpl @Inject constructor(
    private val roundRepository: RoundRepository
) : PersistenceService {

    override suspend fun saveRecordingSession(
        pcmFilePath: String,
        durationSeconds: Int,
        segments: List<AsrSegmentData>
    ): Result<Long> {
        return try {
            val now = System.currentTimeMillis()
            val hasConflict = segments.any {
                it.conflictResult.tensionLevel.ordinal >= TensionLevel.SUSPECTED.ordinal
            }

            val recordId = roundRepository.createRound(
                patientId = 0,
                startTime = now - durationSeconds * 1000L,
                endTime = now,
                durationSeconds = durationSeconds,
                audioFilePath = pcmFilePath,
                hasConflict = hasConflict
            )

            segments.forEachIndexed { index, seg ->
                roundRepository.addSegment(
                    TranscriptSegmentEntity(
                        roundRecordId = recordId,
                        segmentIndex = index,
                        beginTimeSeconds = seg.beginTimeSeconds,
                        endTimeSeconds = seg.endTimeSeconds,
                        fullTranscript = seg.text,
                        tensionScore = seg.conflictResult.tensionScore,
                        tensionLevel = seg.conflictResult.tensionLevel
                    )
                )
            }

            Result.success(recordId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}