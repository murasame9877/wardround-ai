package com.example.wardround.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 病历模板
 * 用于定义 DeepSeek 生成病程记录时的输出格式
 */
@Entity(tableName = "medical_templates")
data class MedicalTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                      // 模板名称
    val diseaseType: DiseaseType,          // 关联的疾病类型
    val fieldNames: String = "",           // 字段名列表（JSON数组），如 ["一般情况","主诉变化"]
    val templateContent: String,           // 模板格式内容（会注入到 AI 的 system prompt 中）
    val isPreset: Boolean = false,         // 是否为系统预置模板
    val createdAt: Long = System.currentTimeMillis()
)