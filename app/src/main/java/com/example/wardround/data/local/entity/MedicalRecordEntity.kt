package com.example.wardround.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * AI生成的病程记录
 */
@Entity(
    tableName = "medical_records",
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
data class MedicalRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roundRecordId: Long,
    val patientId: Long,
    val diseaseType: DiseaseType,
    val date: String,
    // 共有字段
    val generalCondition: String = "",      // 今日一般情况
    val chiefComplaintChange: String = "",  // 主诉变化
    val physicalExam: String = "",          // 查体
    val auxiliaryExam: String = "",         // 辅助检查
    val locationDiagnosis: String = "",     // 定位诊断
    val qualitativeDiagnosis: String = "",  // 定性诊断
    val differentialDiagnosis: String = "", // 鉴别诊断
    val rehabGoal: String = "",             // 康复目标与措施
    val superiorOpinion: String = "",       // 上级医师意见
    // 手动补充字段（JSON格式存储各疾病专属字段）
    val manualFields: String = "",
    val rawAiOutput: String = "",           // AI原始输出
    val status: RecordStatus = RecordStatus.DRAFT,
    val createdAt: Long = System.currentTimeMillis()
)