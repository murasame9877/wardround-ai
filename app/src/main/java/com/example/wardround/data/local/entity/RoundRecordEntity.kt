package com.example.wardround.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 一轮查房记录（每次"开始记录"到"记录结束"）
 */
@Entity(
    tableName = "round_records",
    indices = [Index("patientId")]
)
data class RoundRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: Long = 0,        // 0=未匹配患者
    val date: String,               // yyyy-MM-dd
    val startTime: Long,            // 录音开始时间戳
    val endTime: Long,              // 录音结束时间戳
    val durationSeconds: Int = 0,
    val audioFilePath: String = "", // PCM/WAV文件路径
    val aiSummary: String = "",     // AI摘要第一句
    val hasConflict: Boolean = false,
    val status: RecordStatus = RecordStatus.DRAFT
)

enum class RecordStatus {
    DRAFT,      // AI草稿
    EDITED,     // 已编辑
    CONFIRMED   // 已确认归档
}