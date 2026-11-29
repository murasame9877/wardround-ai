package com.example.wardround.data.remote

import com.example.wardround.BuildConfig
import com.example.wardround.data.local.entity.DiseaseType
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DeepSeek 大模型 API 调用结果
 */
data class DeepSeekResult(
    val success: Boolean,
    val content: String = "",
    val error: String = ""
)

/**
 * 病程记录 AI 生成结果（解析后的结构化数据）
 */
data class GeneratedMedicalRecord(
    val generalCondition: String = "",
    val chiefComplaintChange: String = "",
    val physicalExam: String = "",
    val auxiliaryExam: String = "",
    val locationDiagnosis: String = "",
    val qualitativeDiagnosis: String = "",
    val differentialDiagnosis: String = "",
    val rehabGoal: String = "",
    val superiorOpinion: String = "",
    val hasConflict: Boolean = false,
    val conflictNote: String = "",
    val rawOutput: String = ""
)

/**
 * 从转写文本中提取的患者基本信息
 */
data class ExtractedPatientInfo(
    val name: String = "",
    val gender: String = "",
    val bedNumber: String = "",
    val admissionDiagnosis: String = "",
    val diseaseTypeStr: String = "",
    val medicalRecordNumber: String = "",
    val birthDate: String = "",
    val attendingPhysician: String = "",
    val admissionCondition: String = ""
)

// ── DeepSeek API 请求/响应模型 ──

private data class DeepSeekRequest(
    val model: String,
    val messages: List<Message>,
    val temperature: Double = 0.3,
    @SerializedName("max_tokens") val maxTokens: Int = 4096
)

private data class Message(
    val role: String,
    val content: String
)

private data class DeepSeekResponse(
    val id: String?,
    val choices: List<Choice>?,
    val error: DeepSeekError?
)

private data class Choice(
    val message: Message?
)

private data class DeepSeekError(
    val message: String?
)

/**
 * DeepSeek AI 服务
 * 调用 DeepSeek API 将查房口语转写整理为结构化病程记录
 */
@Singleton
class DeepSeekService @Inject constructor() {

    // ===== API 凭证（从 BuildConfig 注入，构建期由 local.properties 注入） =====
    // local.properties 受 .gitignore 保护，真实密钥不会进入任何 git 仓库
    private val apiKey = BuildConfig.DEEPSEEK_API_KEY
    private val apiUrl = "https://api.deepseek.com/v1/chat/completions"
    private val gson = Gson()

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * 根据查房转写文本，调用 DeepSeek 生成病程记录
     * @param templateContent 可选，自定义模板格式内容；为空时使用默认格式
     */
    suspend fun generateMedicalRecord(
        transcriptText: String,
        diseaseType: DiseaseType,
        patientName: String,
        date: String,
        templateContent: String = ""
    ): DeepSeekResult = withContext(Dispatchers.IO) {
        try {
            val systemPrompt = buildSystemPrompt(diseaseType, templateContent)
            val userMessage = buildUserMessage(transcriptText, patientName, date, diseaseType)

            val request = DeepSeekRequest(
                model = "deepseek-chat",
                messages = listOf(
                    Message("system", systemPrompt),
                    Message("user", userMessage)
                )
            )

            val jsonBody = gson.toJson(request)
            val httpRequest = Request.Builder()
                .url(apiUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(httpRequest).execute()
            val body = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext DeepSeekResult(
                    success = false,
                    error = "API 返回错误: ${response.code} ${response.message}"
                )
            }

            val apiResponse = gson.fromJson(body, DeepSeekResponse::class.java)

            if (apiResponse.error != null) {
                return@withContext DeepSeekResult(
                    success = false,
                    error = apiResponse.error.message ?: "未知API错误"
                )
            }

            val content = apiResponse.choices?.firstOrNull()?.message?.content ?: ""
            if (content.isBlank()) {
                return@withContext DeepSeekResult(
                    success = false,
                    error = "AI 返回内容为空"
                )
            }

            DeepSeekResult(success = true, content = content)
        } catch (e: Exception) {
            DeepSeekResult(
                success = false,
                error = "网络异常: ${e.message}"
            )
        }
    }

    /**
     * 解析 AI 返回的病程记录文本，提取各字段
     */
    fun parseMedicalRecord(rawOutput: String): GeneratedMedicalRecord {
        val hasConflict = rawOutput.contains("⚠️ 冲突标记")

        return GeneratedMedicalRecord(
            generalCondition = extractField(rawOutput, "今日一般情况"),
            chiefComplaintChange = extractField(rawOutput, "主诉变化"),
            physicalExam = extractField(rawOutput, "查体"),
            auxiliaryExam = extractField(rawOutput, "辅助检查"),
            locationDiagnosis = extractField(rawOutput, "定位诊断"),
            qualitativeDiagnosis = extractField(rawOutput, "定性诊断"),
            differentialDiagnosis = extractField(rawOutput, "鉴别诊断"),
            rehabGoal = extractField(rawOutput, "康复目标与措施"),
            superiorOpinion = extractField(rawOutput, "上级医师意见"),
            hasConflict = hasConflict,
            conflictNote = if (hasConflict) extractField(rawOutput, "冲突标记") else "",
            rawOutput = rawOutput
        )
    }

    private fun extractField(text: String, fieldName: String): String {
        val pattern = Regex("【$fieldName】\\s*\\n?([\\s\\S]*?)(?=\\n【|$)")
        return pattern.find(text)?.groupValues?.get(1)?.trim() ?: ""
    }

    /**
     * 回答医生关于患者病历的自然语言提问。
     * 只允许依据传入的病历上下文回答，找不到时明确说“病历中没有找到”。
     */
    suspend fun answerPatientQuestion(question: String, context: String): DeepSeekResult =
        withContext(Dispatchers.IO) {
            try {
                val systemPrompt = """
你是查房语音助手。只能依据下方「病历上下文」回答医生的问题。

规则：
1. 不得编造上下文之外的信息，不得做诊断或用药建议。
2. 如果上下文中没有答案，明确回答“病历中没有找到相关记录”。
3. 回答简短，控制在 120 个汉字以内；先给结论，再给患者姓名/床号或日期依据。
4. 如果问题指向多个患者，先说明匹配到的患者，再回答；无法确定时请医生补充姓名或床号。

病历上下文：
$context
                """.trimIndent()

                val request = DeepSeekRequest(
                    model = "deepseek-chat",
                    messages = listOf(
                        Message("system", systemPrompt),
                        Message("user", question)
                    ),
                    temperature = 0.1,
                    maxTokens = 512
                )
                val httpRequest = Request.Builder()
                    .url(apiUrl)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .post(gson.toJson(request).toRequestBody("application/json".toMediaType()))
                    .build()

                val response = client.newCall(httpRequest).execute()
                val body = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    return@withContext DeepSeekResult(
                        success = false,
                        error = "API 返回错误: ${response.code} ${response.message}"
                    )
                }
                val apiResponse = gson.fromJson(body, DeepSeekResponse::class.java)
                apiResponse.error?.let {
                    return@withContext DeepSeekResult(false, error = it.message ?: "未知API错误")
                }
                val content = apiResponse.choices?.firstOrNull()?.message?.content?.trim().orEmpty()
                if (content.isBlank()) {
                    return@withContext DeepSeekResult(false, error = "AI 返回内容为空")
                }
                DeepSeekResult(success = true, content = content)
            } catch (e: Exception) {
                DeepSeekResult(success = false, error = "网络异常: ${e.message}")
            }
        }

    /**
     * 从查房转写文本中提取患者基本信息（姓名、床号、入院诊断等）
     * 使用 DeepSeek 大模型精准识别口语中提到的患者信息
     */
    suspend fun extractPatientInfo(transcriptText: String): ExtractedPatientInfo = withContext(Dispatchers.IO) {
        try {
            val systemPrompt = """
你是一个医疗信息提取助手。你的任务是从查房对话转写文本中，提取患者的基本信息。

请仔细分析文本，提取以下字段（未提及的字段留空）：
- name: 患者姓名（如"王某"、"张三"等）
- gender: 性别（男/女）
- bedNumber: 床号（如"12床"、"3床"等，只提取数字部分，如"12"）
- admissionDiagnosis: 入院诊断（如"脑梗死"、"脊髓损伤"等，请转换为标准医学名称）
- diseaseTypeStr: 疾病类型，仅当文本明确提及时填写（脑梗死/关节置换术后/脊髓损伤）；无法判断必须留空，不要猜测
- medicalRecordNumber: 病历号
- birthDate: 出生日期
- attendingPhysician: 负责主治医师姓名
- admissionCondition: 入院病情简述

重要规则：
1. 只提取文本中明确提到的信息，不要编造
2. 床号如有"12床"格式，只提取数字"12"
3. 入院诊断请转换为标准医学专业术语（如"脑梗"→"脑梗死"）
4. 如果文本中提到了多个患者信息，只提取当前正在讨论的那位患者
5. diseaseTypeStr 和 admissionDiagnosis 如果文本没有明确提及，必须留空，绝对不能默认成脑梗死或任何疾病

请以JSON格式输出，不要附加任何解释：
{
  "name": "",
  "gender": "",
  "bedNumber": "",
  "admissionDiagnosis": "",
  "diseaseTypeStr": "",
  "medicalRecordNumber": "",
  "birthDate": "",
  "attendingPhysician": "",
  "admissionCondition": ""
}
            """.trimIndent()

            val request = DeepSeekRequest(
                model = "deepseek-chat",
                messages = listOf(
                    Message("system", systemPrompt),
                    Message("user", "查房对话转写：\n$transcriptText")
                ),
                temperature = 0.1,
                maxTokens = 1024
            )

            val jsonBody = gson.toJson(request)
            val httpRequest = Request.Builder()
                .url(apiUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(httpRequest).execute()
            val body = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext ExtractedPatientInfo()
            }

            val apiResponse = gson.fromJson(body, DeepSeekResponse::class.java)
            if (apiResponse.error != null) {
                return@withContext ExtractedPatientInfo()
            }

            val content = apiResponse.choices?.firstOrNull()?.message?.content ?: ""
            parsePatientInfo(content)
        } catch (e: Exception) {
            android.util.Log.e("DeepSeekService", "extractPatientInfo failed: ${e.message}", e)
            ExtractedPatientInfo()
        }
    }

    /**
     * 解析 DeepSeek 返回的 JSON 格式患者信息
     */
    private fun parsePatientInfo(jsonContent: String): ExtractedPatientInfo {
        return try {
            // 提取 JSON 部分（可能被 markdown 代码块包裹）
            val jsonStr = jsonContent
                .replace("```json", "")
                .replace("```", "")
                .trim()
            val jsonObj = gson.fromJson(jsonStr, Map::class.java) as? Map<*, *>
                ?: return ExtractedPatientInfo()

            ExtractedPatientInfo(
                name = (jsonObj["name"] as? String)?.trim() ?: "",
                gender = (jsonObj["gender"] as? String)?.trim() ?: "",
                bedNumber = (jsonObj["bedNumber"] as? String)?.trim() ?: "",
                admissionDiagnosis = (jsonObj["admissionDiagnosis"] as? String)?.trim() ?: "",
                diseaseTypeStr = (jsonObj["diseaseTypeStr"] as? String)?.trim() ?: "",
                medicalRecordNumber = (jsonObj["medicalRecordNumber"] as? String)?.trim() ?: "",
                birthDate = (jsonObj["birthDate"] as? String)?.trim() ?: "",
                attendingPhysician = (jsonObj["attendingPhysician"] as? String)?.trim() ?: "",
                admissionCondition = (jsonObj["admissionCondition"] as? String)?.trim() ?: ""
            )
        } catch (e: Exception) {
            android.util.Log.e("DeepSeekService", "parsePatientInfo failed: ${e.message}", e)
            ExtractedPatientInfo()
        }
    }

    // ── Prompt 构建 ──

    private fun buildSystemPrompt(diseaseType: DiseaseType, templateContent: String = ""): String {
        val formatSection = if (templateContent.isNotBlank()) {
            templateContent
        } else {
            getFormatSection(diseaseType)
        }
        return """
你是一名清华长庚医院康复科的主治医师。你的任务是将查房时的医患对话转写（口语），整理成一份规范的「主治医师查房记录」草稿。

你需要完成三件事：
1. 将口语表达转换为医学规范用语（参考下方的对照表）；
2. 只提取有医学意义的事实，忽略寒暄、闲聊、非医学内容；
3. 按照固定的病程记录结构输出，不确定的信息标注为 [待确认]。

重要约束：
- 绝对不要编造你没有在对话中看到的事实。
- 如果对话中有矛盾或含糊的信息，标注 [待确认] 而非自行判断。
- 生命体征（T/P/R/BP）、量表评分、精确的关节角度/肌力等级等数值——如果对话中医生没有明确念出具体数字，一律填 [待确认]。
- 患者姓名如在对话中出现，保留原始称呼；如未出现，用 [患者] 代替。
- 遇到明显冲突场景（患者或家属情绪激动、提出投诉、威胁性语言），在输出末尾追加一行「⚠️ 冲突标记：」并简述触发原因。

## 口语 → 医学术语对照表

症状描述：
- 好点了/强多了/好多了 → 症状较前改善
- 还是不行/没变化/没啥进展 → 症状无明显变化
- 更差了/退步了 → 症状较前加重
- 没什么不舒服/都挺好的 → 未诉特殊不适
- 我疼/疼得厉害 → 疼痛未缓解/疼痛较前加重
- 不那么疼了 → 疼痛较前减轻

运动功能：
- 手没劲/抬不起来 → 上肢肌力减退
- 腿没劲/站不住 → 下肢肌力减退
- 走路晃/走不稳 → 步态不稳
- 弯不了/打不了弯 → 关节屈曲受限
- 伸不直 → 关节伸展受限
- 坐不起来/坐不住 → 坐位平衡功能受限

认知语言：
- 记性不好/老忘事 → 近记忆力下降
- 说话不清楚/大舌头 → 构音障碍
- 听不懂 → 听理解障碍
- 咽东西费劲/喝水呛 → 吞咽困难/饮水呛咳

查体体征：
- 有点肿/还肿着 → 局部肿胀
- 肿消了 → 肿胀消退
- 伤口长得还行 → 伤口愈合良好
- 伤口没长好/有点渗 → 伤口愈合欠佳/可见渗出

二便：
- 大小便不行 → 二便障碍
- 插着尿管 → 留置导尿
- 好几天没大便 → 排便困难/便秘

辅助检查：
- 片子/拍个片子 → 影像学检查
- CT没事 → CT未见明显异常
- 还没出结果 → 结果尚未回报 [待确认]

治疗康复：
- 药继续吃 → 继续当前药物治疗
- 多练练/多活动 → 加强功能训练
- 先别练/先歇着 → 暂限制康复训练/暂制动
- 血压高 → 血压控制不佳
- 不烧了 → 体温恢复正常

## 输出格式

$formatSection

请直接输出病程记录，不要附加任何解释说明。
        """.trimIndent()
    }

    private fun getFormatSection(diseaseType: DiseaseType): String = when (diseaseType) {
        DiseaseType.UNKNOWN -> """
【主治医师查房记录】

【疾病类型】
需核对（对话中未明确提及，请医生补充）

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

        DiseaseType.CEREBRAL_INFARCTION -> """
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

        DiseaseType.JOINT_REPLACEMENT -> """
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

        DiseaseType.SPINAL_CORD_INJURY -> """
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

    private fun buildUserMessage(
        transcript: String,
        patientName: String,
        date: String,
        diseaseType: DiseaseType
    ): String {
        return """
请根据以下查房对话转写，生成一份主治医师查房记录。

患者：$patientName
日期：$date
疾病类型：${diseaseType.displayName}

查房对话转写：
$transcript
        """.trimIndent()
    }
}