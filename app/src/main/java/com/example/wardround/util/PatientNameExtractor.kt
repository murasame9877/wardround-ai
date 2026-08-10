package com.example.wardround.util

/**
 * 从转写文本中提取患者基本信息
 * 本地正则提取作为兜底，优先使用 DeepSeek LLM 提取
 */
object PatientNameExtractor {

    // 常见中文姓名：2-3个汉字
    private val NAME_PATTERN = Regex("[\u4e00-\u9fa5]{2,3}")

    // 提取模式：患者/病人/姓名 后接姓名
    private val PREFIX_PATTERNS = listOf(
        Regex("(?:患者|病人|姓名)\\s*([\u4e00-\u9fa5]{2,3})"),
        Regex("([\u4e00-\u9fa5]{2,3})\\s*(?:患者|病人)")
    )

    // 床号提取：数字 + 床/号床
    private val BED_NUMBER_PATTERN = Regex("(\\d+)\\s*(?:床|号床|号)")

    // 性别提取
    private val GENDER_PATTERN = Regex("(?:性别)?\\s*(男|女)[性]?")

    // 病历号提取
    private val MEDICAL_RECORD_PATTERN = Regex("(?:病历号|住院号|病案号)\\s*[:：]?\\s*(\\d+)")

    /**
     * 从文本中提取患者姓名
     * @return 提取到的姓名，未找到返回 null
     */
    fun extractName(text: String): String? {
        // 先尝试前缀模式匹配
        for (pattern in PREFIX_PATTERNS) {
            val match = pattern.find(text)
            match?.let {
                val name = it.groupValues[1]
                if (isValidName(name)) return name
            }
        }

        // 如果没找到前缀模式，尝试提取第一个有效的中文姓名
        val firstLine = text.lines().firstOrNull { it.isNotBlank() } ?: text
        val names = NAME_PATTERN.findAll(firstLine).map { it.value }.toList()
        for (name in names) {
            if (isValidName(name)) return name
        }

        return null
    }

    /**
     * 从文本中提取床号
     * @return 床号字符串（如"12"），未找到返回空字符串
     */
    fun extractBedNumber(text: String): String {
        val match = BED_NUMBER_PATTERN.find(text)
        return match?.groupValues?.get(1) ?: ""
    }

    /**
     * 从文本中提取性别
     * @return "男"、"女"或空字符串
     */
    fun extractGender(text: String): String {
        val match = GENDER_PATTERN.find(text)
        return match?.groupValues?.get(1) ?: ""
    }

    /**
     * 从文本中提取病历号
     * @return 病历号，未找到返回空字符串
     */
    fun extractMedicalRecordNumber(text: String): String {
        val match = MEDICAL_RECORD_PATTERN.find(text)
        return match?.groupValues?.get(1) ?: ""
    }

    /**
     * 从文本中推断疾病类型
     */
    fun inferDiseaseType(text: String): String? {
        return when {
            text.contains("脑梗") || text.contains("脑梗死") -> "脑梗死"
            text.contains("脊髓损伤") || text.contains("脊髓") -> "脊髓损伤"
            text.contains("关节置换") || text.contains("关节") -> "关节置换术后"
            else -> null
        }
    }

    /**
     * 从文本中提取所有能提取的患者基本信息（本地正则兜底）
     */
    fun extractBasicInfo(text: String): PatientBasicInfo {
        return PatientBasicInfo(
            name = extractName(text) ?: "",
            bedNumber = extractBedNumber(text),
            gender = extractGender(text),
            medicalRecordNumber = extractMedicalRecordNumber(text),
            diseaseTypeStr = inferDiseaseType(text) ?: ""
        )
    }

    private fun isValidName(name: String): Boolean {
        val invalidNames = setOf(
            "患者", "病人", "姓名", "年龄", "性别", "病历", "诊断", "入院",
            "查房", "记录", "今天", "现在", "一般", "情况", "目前", "主诉",
            "康复", "查体", "检查", "辅助", "定位", "定性", "鉴别", "上级",
            "医师", "意见", "措施", "目标", "下一位", "下一个", "换一个", "记录结束",
            "查房结束", "开始", "结束"
        )
        return name.length in 2..3 && name !in invalidNames
    }
}

/**
 * 本地正则提取的患者基本信息
 */
data class PatientBasicInfo(
    val name: String = "",
    val bedNumber: String = "",
    val gender: String = "",
    val medicalRecordNumber: String = "",
    val diseaseTypeStr: String = ""
)