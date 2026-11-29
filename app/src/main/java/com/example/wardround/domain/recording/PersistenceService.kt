package com.example.wardround.domain.recording

import com.example.wardround.data.local.dao.ConflictEventDao
import com.example.wardround.data.local.entity.ConflictEventEntity
import com.example.wardround.data.local.entity.ConflictStatus
import com.example.wardround.data.local.entity.TensionLevel
import com.example.wardround.data.local.entity.TranscriptSegmentEntity
import com.example.wardround.data.repository.RoundRepository
import com.example.wardround.util.PcmToWavConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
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
    private val roundRepository: RoundRepository,
    private val conflictEventDao: ConflictEventDao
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
            val audioPath = withContext(Dispatchers.IO) {
                if (pcmFilePath.isNotBlank() && File(pcmFilePath).exists()) {
                    PcmToWavConverter.convert(pcmFilePath) ?: pcmFilePath
                } else {
                    ""
                }
            }

            val recordId = roundRepository.createRound(
                patientId = 0,
                startTime = now - durationSeconds * 1000L,
                endTime = now,
                durationSeconds = durationSeconds,
                audioFilePath = audioPath,
                hasConflict = hasConflict
            )

            segments.forEachIndexed { index, seg ->
                val segmentId = roundRepository.addSegment(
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

                val result = seg.conflictResult
                if (result.tensionLevel.ordinal >= TensionLevel.SUSPECTED.ordinal) {
                    conflictEventDao.insert(
                        ConflictEventEntity(
                            segmentId = segmentId,
                            roundRecordId = recordId,
                            patientId = null,
                            timestamp = now - durationSeconds * 1000L +
                                (seg.beginTimeSeconds * 1000f).toLong(),
                            tensionScore = result.tensionScore,
                            tensionLevel = result.tensionLevel,
                            volumeScore = result.volumeScore,
                            keywordScore = result.keywordScore,
                            keywordsHit = result.keywordsHit.joinToString(","),
                            speedScore = result.speedScore,
                            interruptionScore = result.interruptionScore,
                            emotionLabel = result.emotionLabel,
                            emotionConfidence = result.emotionConfidence,
                            acousticEvent = result.acousticEvent,
                            acousticConfidence = result.acousticConfidence,
                            conflictStatus = ConflictStatus.SUSPECTED
                        )
                    )
                }
            }

            Result.success(recordId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}