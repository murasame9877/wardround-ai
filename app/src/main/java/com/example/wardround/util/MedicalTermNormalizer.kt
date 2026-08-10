package com.example.wardround.util

/**
 * 医学术语规范化工具
 * 将口语化的转写文本转换为标准医学专业术语
 */
object MedicalTermNormalizer {

    // 口语 → 专业术语映射
    private val TERM_MAP = mapOf(
        "脑梗" to "脑梗死",
        "脑梗塞" to "脑梗死",
        "脑干梗死" to "脑干梗死",
        "脑出血" to "脑出血",
        "脑溢血" to "脑出血",
        "蛛网膜下腔出血" to "蛛网膜下腔出血",
        "脊髓损伤" to "脊髓损伤",
        "脊髓损害" to "脊髓损伤",
        "截瘫" to "截瘫",
        "四肢瘫" to "四肢瘫",
        "偏瘫" to "偏瘫",
        "全髋置换" to "全髋关节置换术后",
        "全膝关节置换" to "全膝关节置换术后",
        "关节置换" to "关节置换术后",
        "膝关节置换" to "膝关节置换术后",
        "髋关节置换" to "髋关节置换术后",
        "骨折" to "骨折",
        "股骨颈骨折" to "股骨颈骨折",
        "腰椎间盘突出" to "腰椎间盘突出症",
        "颈椎病" to "颈椎病",
        "颅脑损伤" to "颅脑损伤",
        "脑外伤" to "颅脑损伤",
        "面瘫" to "面神经麻痹",
        "帕金森" to "帕金森病",
        "心梗" to "心肌梗死",
        "心衰" to "心力衰竭",
        "高血压" to "高血压病",
        "糖尿病" to "糖尿病",
        "糖高" to "糖尿病",
        "慢阻肺" to "慢性阻塞性肺疾病",
        "COPD" to "慢性阻塞性肺疾病"
    )

    // 疾病类型 → 标准入院诊断描述
    private val DIAGNOSIS_TEMPLATES = mapOf(
        "脑梗死" to "脑梗死",
        "脑干梗死" to "脑干梗死",
        "脑出血" to "脑出血",
        "蛛网膜下腔出血" to "蛛网膜下腔出血",
        "脊髓损伤" to "脊髓损伤",
        "截瘫" to "截瘫（脊髓损伤后）",
        "四肢瘫" to "四肢瘫（脊髓损伤后）",
        "偏瘫" to "偏瘫（脑卒中后）",
        "颅脑损伤" to "颅脑损伤",
        "股骨颈骨折" to "股骨颈骨折",
        "骨折" to "骨折",
        "全髋关节置换术后" to "全髋关节置换术后",
        "全膝关节置换术后" to "膝关节置换术后",
        "关节置换术后" to "关节置换术后",
        "腰椎间盘突出症" to "腰椎间盘突出症",
        "颈椎病" to "颈椎病",
        "帕金森病" to "帕金森病",
        "面神经麻痹" to "面神经麻痹",
        "心肌梗死" to "心肌梗死",
        "心力衰竭" to "心力衰竭",
        "高血压病" to "高血压病",
        "糖尿病" to "糖尿病",
        "慢性阻塞性肺疾病" to "慢性阻塞性肺疾病"
    )

    /**
     * 从转写文本中提取并规范化入院诊断
     * @param transcript 转写文本
     * @return 规范化后的入院诊断，若无法识别则返回空字符串
     */
    fun extractAdmissionDiagnosis(transcript: String): String {
        // 按优先级匹配：先匹配长词，再匹配短词
        val sortedTerms = TERM_MAP.keys.sortedByDescending { it.length }

        for (term in sortedTerms) {
            if (transcript.contains(term, ignoreCase = true)) {
                val normalized = TERM_MAP[term] ?: continue
                return DIAGNOSIS_TEMPLATES[normalized] ?: normalized
            }
        }

        return ""
    }

    /**
     * 规范化文本中的医学术语（替换口语为专业术语）
     */
    fun normalizeTranscript(text: String): String {
        var result = text
        // 按长度降序替换，避免短词先匹配
        val sortedTerms = TERM_MAP.keys.sortedByDescending { it.length }
        for (term in sortedTerms) {
            val normalized = TERM_MAP[term] ?: continue
            if (term != normalized) {
                result = result.replace(term, normalized, ignoreCase = true)
            }
        }
        return result
    }
}