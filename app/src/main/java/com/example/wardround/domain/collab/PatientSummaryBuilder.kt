package com.example.wardround.domain.collab

import com.example.wardround.data.local.entity.MedicalRecordEntity
import com.example.wardround.data.local.entity.PatientEntity

/**
 * 患者上下文/协作摘要构建器。
 *
 * buildContext 保持原先语音问答的完整上下文格式；
 * buildShareSummary 只输出多端协作需要的短摘要，避免把整份病历发到另一台设备。
 */
object PatientSummaryBuilder {

    fun buildContext(patient: PatientEntity, records: List<MedicalRecordEntity>): String =
        buildString {
            append("患者：${patient.name}，床号：${patient.bedNumber}，")
            append("疾病类型：${patient.diseaseType.displayName}，")
            append("入院诊断：${patient.admissionDiagnosis}\n")
            if (records.isEmpty()) {
                append("暂无病程记录。")
            } else {
                records.forEach { record ->
                    append("日期 ${record.date}：")
                    append("一般情况 ${record.generalCondition.take(160)}；")
                    append("主诉变化 ${record.chiefComplaintChange.take(160)}；")
                    append("查体 ${record.physicalExam.take(160)}；")
                    append("诊断 ${record.locationDiagnosis.take(80)} ${record.qualitativeDiagnosis.take(80)}；")
                    append("康复目标 ${record.rehabGoal.take(160)}\n")
                }
            }
        }

    /**
     * 给 B 医生看的短摘要。限制条数和每段长度，避免局域网原型误传过多内容。
     */
    fun buildShareSummary(
        patient: PatientEntity,
        records: List<MedicalRecordEntity>,
        maxRecords: Int = 2
    ): String = buildString {
        append("患者：${patient.name}")
        if (patient.bedNumber.isNotBlank()) append("（${patient.bedNumber}床）")
        append("，${patient.diseaseType.displayName}")
        if (patient.admissionDiagnosis.isNotBlank()) {
            append("\n入院诊断：${patient.admissionDiagnosis.take(120)}")
        }
        val recent = records.sortedByDescending { it.date }.take(maxRecords.coerceAtLeast(1))
        if (recent.isEmpty()) {
            append("\n暂无近期病程记录。")
        } else {
            append("\n最近病程：")
            recent.forEach { record ->
                append("\n- ${record.date}：")
                val parts = buildList {
                    if (record.generalCondition.isNotBlank()) add("一般情况 ${record.generalCondition.take(60)}")
                    if (record.chiefComplaintChange.isNotBlank()) add("主诉 ${record.chiefComplaintChange.take(60)}")
                    if (record.physicalExam.isNotBlank()) add("查体 ${record.physicalExam.take(60)}")
                    if (record.rehabGoal.isNotBlank()) add("康复目标 ${record.rehabGoal.take(60)}")
                }
                append(if (parts.isEmpty()) "暂无摘要" else parts.joinToString("；"))
            }
        }
    }
}
