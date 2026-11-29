package com.example.wardround.data.repository

import com.example.wardround.data.local.dao.MedicalTemplateDao
import com.example.wardround.data.local.entity.DiseaseType
import com.example.wardround.data.local.entity.MedicalTemplateEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MedicalTemplateRepository @Inject constructor(
    private val dao: MedicalTemplateDao
) {
    fun getAll(): Flow<List<MedicalTemplateEntity>> = dao.getAll()

    suspend fun getAllSync(): List<MedicalTemplateEntity> = dao.getAllSync()

    fun getByDiseaseType(diseaseType: DiseaseType): Flow<List<MedicalTemplateEntity>> =
        dao.getByDiseaseType(diseaseType)

    suspend fun getByDiseaseTypeSync(diseaseType: DiseaseType): List<MedicalTemplateEntity> =
        dao.getByDiseaseTypeSync(diseaseType)

    suspend fun getById(id: Long): MedicalTemplateEntity? = dao.getById(id)

    suspend fun save(template: MedicalTemplateEntity): Long = dao.insert(template)

    suspend fun update(template: MedicalTemplateEntity) = dao.update(template)

    suspend fun delete(template: MedicalTemplateEntity) = dao.delete(template)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    /**
     * 初始化预置模板（仅当该疾病类型尚无预置模板时）
     */
    suspend fun initPresetTemplates() {
        for (diseaseType in DiseaseType.entries) {
            if (diseaseType == DiseaseType.UNKNOWN) continue
            if (dao.countPresetsByType(diseaseType) == 0) {
                dao.insert(createPresetTemplate(diseaseType))
            }
        }
    }

    private fun createPresetTemplate(diseaseType: DiseaseType): MedicalTemplateEntity {
        val (name, content) = when (diseaseType) {
            DiseaseType.UNKNOWN -> "通用-需核对模板" to """
【主治医师查房记录】

【疾病类型】
需核对

【今日一般情况】
[从对话中提取]

【主诉变化】
[与昨日/前次查房比较的变化]

【查体】
[从对话中提取的查体信息]

【辅助检查】
[影像、超声、实验室结果]

【诊断】
[从医生口述中提取]

【鉴别诊断】
[逐条列出]

【康复目标与措施】
近期目标：
远期目标：
康复措施：

【上级医师意见】
[如有，提取；无则填"无特殊"]
            """.trimIndent()

            DiseaseType.CEREBRAL_INFARCTION -> "脑梗死-标准模板" to """
【主治医师查房记录】

【今日一般情况】
[从对话中提取]

【主诉变化】
[与昨日/前次查房比较的变化]

【查体】
T: [待确认] ℃  P: [待确认] 次/分  R: [待确认] 次/分  BP: [待确认] mmHg
神经系统查体：[肌力、肌张力、腱反射、病理征、共济运动、感觉、坐位平衡、ADL等]

【辅助检查】
[影像、超声、实验室结果]

【定位诊断】
[从医生口述中提取]

【定性诊断】
[从医生口述中提取]

【鉴别诊断】
[逐条列出]

【康复目标与措施】
近期目标：
远期目标：
康复措施：

【上级医师意见】
[如有，提取；无则填"无特殊"]
            """.trimIndent()

            DiseaseType.JOINT_REPLACEMENT -> "关节置换-标准模板" to """
【主治医师查房记录】

【今日一般情况】
[从对话中提取]

【主诉变化】
[与昨日/前次查房比较的变化]

【查体】
T: [待确认] ℃  P: [待确认] 次/分  R: [待确认] 次/分  BP: [待确认] mmHg
专科查体：
  伤口敷料：[干燥/渗出/污染]
  局部肿胀：[有/无]
  局部皮温：[正常/升高]
  压痛：[有/无]
  关节活动度（主动）：屈曲 [待确认]° / 伸展 [待确认]°
  关节活动度（被动）：屈曲 [待确认]° / 伸展 [待确认]°
  周径：膝上10cm [待确认] cm / 膝下10cm [待确认] cm
  浮髌试验：[待确认]

【辅助检查】
[X线、下肢静脉超声等]

【诊断】
[从医生口述中提取]

【鉴别诊断】
1) 术后感染
2) 伤口不愈合

【康复目标与措施】
近期目标：
远期目标：
康复措施：

【上级医师意见】
[如有，提取；无则填"无特殊"]
            """.trimIndent()

            DiseaseType.SPINAL_CORD_INJURY -> "脊髓损伤-标准模板" to """
【主治医师查房记录】

【今日一般情况】
[从对话中提取]

【主诉变化】
[与昨日/前次查房比较的变化]

【查体】
T: [待确认] ℃  P: [待确认] 次/分  R: [待确认] 次/分  BP: [待确认] mmHg
神经系统查体：[意识、颅神经、感觉平面、关键肌肌力、腱反射、病理征]
ASIA 分级：[待确认]
神经损伤平面：感觉 [待确认] / 运动 [待确认]
坐位平衡：[待确认] 级
ADL：[待确认] 分

【辅助检查】
[CT/MRI及其他]

【定位诊断】
[从医生口述中提取]

【定性诊断】
[从医生口述中提取]

【鉴别诊断】
[逐条列出]

【并发症管理】
[体位性低血压、压疮、二便管理等]

【康复目标与措施】
近期目标：
远期目标：
康复措施：

【上级医师意见】
[如有，提取；无则填"无特殊"]
            """.trimIndent()
        }

        return MedicalTemplateEntity(
            name = name,
            diseaseType = diseaseType,
            fieldNames = """["今日一般情况","主诉变化","查体","辅助检查","定位诊断","定性诊断","鉴别诊断","康复目标与措施","上级医师意见"]""",
            templateContent = content,
            isPreset = true
        )
    }
}