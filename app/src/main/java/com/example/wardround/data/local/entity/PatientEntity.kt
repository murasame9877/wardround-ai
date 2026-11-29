package com.example.wardround.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 患者信息
 * 参考住院病历模板字段设计
 */
@Entity(tableName = "patients")
data class PatientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                          // 姓名 *
    val gender: String = "",                   // 性别
    val birthDate: String = "",                // 出生日期 yyyy-MM-dd
    val medicalRecordNumber: String = "",      // 病历号 *
    val admissionDiagnosis: String = "",       // 入院诊断 *
    val diseaseType: DiseaseType,              // 疾病类型
    val bedNumber: String = "",                // 床号
    val attendingPhysician: String = "",       // 负责主治医师
    val admissionCondition: String = "",       // 入院病情
    val medicalRecordFilePath: String = "",    // 病历文件路径（上传的docx等）
    val admissionDate: Long = System.currentTimeMillis(),
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

enum class DiseaseType {
    UNKNOWN,               // 需核对
    CEREBRAL_INFARCTION,  // 脑梗死
    JOINT_REPLACEMENT,     // 关节置换术后
    SPINAL_CORD_INJURY;    // 脊髓损伤

    val displayName: String
        get() = when (this) {
            UNKNOWN -> "需核对"
            CEREBRAL_INFARCTION -> "脑梗死"
            JOINT_REPLACEMENT -> "关节置换术后"
            SPINAL_CORD_INJURY -> "脊髓损伤"
        }
}