package com.example.wardround.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 语音片段（按"下一位"分割后的每段）
 */
@Entity(
    tableName = "transcript_segments",
    foreignKeys = [
        ForeignKey(
            entity = RoundRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["roundRecordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("roundRecordId")]
)
data class TranscriptSegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roundRecordId: Long,
    val patientId: Long? = null,       // 匹配到的患者ID（可为空）
    val patientName: String? = null,   // 从语音中提取的姓名
    val segmentIndex: Int,             // 在本次查房中的顺序
    val beginTimeSeconds: Float,       // 片段起始时间（秒）
    val endTimeSeconds: Float,         // 片段结束时间（秒）
    val fullTranscript: String = "",   // 完整转写文本
    val tensionScore: Int = 0,         // 紧张度综合评分 0-100
    val tensionLevel: TensionLevel = TensionLevel.NORMAL,
    val isMatched: Boolean = false     // 是否已匹配患者
)

enum class TensionLevel {
    NORMAL,       // 正常 0-29
    ATTENTION,    // 关注 30-49
    SUSPECTED,    // 疑似冲突 50-69
    SEVERE        // 严重冲突 70-100
}