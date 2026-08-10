package com.example.wardround.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 冲突事件详情
 */
@Entity(
    tableName = "conflict_events",
    foreignKeys = [
        ForeignKey(
            entity = TranscriptSegmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["segmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("segmentId")]
)
data class ConflictEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val segmentId: Long,
    val roundRecordId: Long,
    val patientId: Long? = null,
    val timestamp: Long,
    val tensionScore: Int,              // 0-100
    val tensionLevel: TensionLevel,
    // 六项指标
    val volumeScore: Float = 0f,        // 音量层 RMS突增
    val keywordScore: Float = 0f,       // 文本层 关键词命中
    val keywordsHit: String = "",       // 命中的关键词（逗号分隔）
    val speedScore: Float = 0f,         // 语速突升
    val interruptionScore: Float = 0f,  // 话语打断频率
    val emotionLabel: String = "",      // 情感标签 ANGRY/FEARFUL等
    val emotionConfidence: Float = 0f,
    val acousticEvent: String = "",     // 声学事件 Shout/Yell等
    val acousticConfidence: Float = 0f,
    val conflictStatus: ConflictStatus = ConflictStatus.SUSPECTED
)

enum class ConflictStatus {
    SUSPECTED,   // 疑似
    CONFIRMED,   // 已确认
    IGNORED      // 误报忽略
}