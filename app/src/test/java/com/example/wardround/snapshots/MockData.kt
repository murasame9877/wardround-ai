package com.example.wardround.snapshots

import com.example.wardround.data.local.entity.*
import com.example.wardround.sdk.HeadsetState

/**
 * 落地页截图用的静态 Mock 数据
 * 真实场景的模拟数据，与 app 实际使用保持一致
 */
object MockData {

    // ============ 患者数据 ============
    val patients = listOf(
        PatientEntity(
            id = 1,
            name = "王继文",
            gender = "男",
            birthDate = "1995-08-12",
            medicalRecordNumber = "MRN-20240801",
            admissionDiagnosis = "颈髓损伤，四肢不全瘫",
            diseaseType = DiseaseType.SPINAL_CORD_INJURY,
            bedNumber = "13",
            attendingPhysician = "张主任",
            admissionCondition = "高处坠落致四肢活动障碍 3 周",
            medicalRecordFilePath = "",
            admissionDate = 1722470400000L,
            isActive = true,
            createdAt = 1722470400000L
        ),
        PatientEntity(
            id = 2,
            name = "李美华",
            gender = "女",
            birthDate = "1952-04-23",
            medicalRecordNumber = "MRN-20240805",
            admissionDiagnosis = "急性脑梗死（左侧基底节区）",
            diseaseType = DiseaseType.CEREBRAL_INFARCTION,
            bedNumber = "08",
            attendingPhysician = "陈医生",
            admissionCondition = "突发右侧肢体无力 2 天",
            admissionDate = 1722643200000L,
            isActive = true,
            createdAt = 1722643200000L
        ),
        PatientEntity(
            id = 3,
            name = "张建国",
            gender = "男",
            birthDate = "1948-11-15",
            medicalRecordNumber = "MRN-20240809",
            admissionDiagnosis = "右侧全膝关节置换术后",
            diseaseType = DiseaseType.JOINT_REPLACEMENT,
            bedNumber = "21",
            attendingPhysician = "刘医生",
            admissionCondition = "膝关节置换术后第 5 天，康复中",
            admissionDate = 1722816000000L,
            isActive = true,
            createdAt = 1722816000000L
        ),
        PatientEntity(
            id = 4,
            name = "赵晓燕",
            gender = "女",
            birthDate = "1985-02-08",
            medicalRecordNumber = "MRN-20240810",
            admissionDiagnosis = "脑梗死恢复期",
            diseaseType = DiseaseType.CEREBRAL_INFARCTION,
            bedNumber = "15",
            attendingPhysician = "张主任",
            admissionCondition = "脑梗死 1 月余，康复治疗中",
            admissionDate = 1722902400000L,
            isActive = true,
            createdAt = 1722902400000L
        ),
        PatientEntity(
            id = 5,
            name = "陈志强",
            gender = "男",
            birthDate = "1960-07-19",
            medicalRecordNumber = "MRN-20240811",
            admissionDiagnosis = "脊髓损伤（T12 平面）",
            diseaseType = DiseaseType.SPINAL_CORD_INJURY,
            bedNumber = "19",
            attendingPhysician = "陈医生",
            admissionCondition = "车祸致脊髓损伤 2 月，康复中",
            admissionDate = 1722988800000L,
            isActive = true,
            createdAt = 1722988800000L
        )
    )

    // ============ 录音页转写文本（来自对话.docx）============
    val recordingTranscriptLines = listOf(
        "13床，王继文对吧，来看看你。今天感觉怎么样？",
        "医生，我今天没啥特殊难受的地方，就是身上还是没力气。",
        "好的，我先跟你核对一下你的情况。你是3周前因为高处坠落受伤，当时摔下来之后四肢就没法自己活动了，对吧？",
        "对，当时摔完直接手脚都动不了了，头也不疼，身上也没破皮流血。",
        "你当时在当地医院做了CT，查出是颈髓损伤，之后做了手术，也一直在做康复治疗。",
        "是的，比刚受伤的时候好多了，但还是浑身没劲，手脚活动不方便。",
        "我重点说下你的神经恢复情况：你脑子很清醒，双上肢肌力3级，双下肢肌力4级。"
    )

    val recordingPartialText = "那你接下来我主要怎么治疗、怎么康复呀？"

    // ============ 耳机状态 ============
    val headsetReady = HeadsetState(
        isBluetoothEnabled = true,
        isSppConnected = true,
        isAppVerified = true,
        isDeviceVerified = true,
        isRecording = true,
        leftPower = 78,
        rightPower = 82,
        deviceName = "Viaim AirGo",
        deviceMac = "AA:BB:CC:11:22:33",
        statusText = "耳机已连接"
    )

    val headsetDisconnected = HeadsetState(
        isBluetoothEnabled = true,
        isSppConnected = false,
        isAppVerified = false,
        isDeviceVerified = false,
        isRecording = false,
        leftPower = -1,
        rightPower = -1,
        deviceName = "",
        deviceMac = "",
        statusText = "未连接"
    )

    // ============ 冲突事件 ============
    val conflictEvents = listOf(
        ConflictEventEntity(
            id = 1,
            segmentId = 12,
            roundRecordId = 8,
            patientId = 3,
            timestamp = System.currentTimeMillis() - 3600_000L,
            tensionScore = 68,
            tensionLevel = TensionLevel.SUSPECTED,
            volumeScore = 0.72f,
            keywordScore = 0.85f,
            keywordsHit = "不合理,投诉,问题",
            speedScore = 0.45f,
            interruptionScore = 0.62f,
            emotionLabel = "ANGRY",
            emotionConfidence = 0.78f,
            acousticEvent = "Yell",
            acousticConfidence = 0.65f,
            conflictStatus = ConflictStatus.SUSPECTED
        ),
        ConflictEventEntity(
            id = 2,
            segmentId = 8,
            roundRecordId = 7,
            patientId = 1,
            timestamp = System.currentTimeMillis() - 86_400_000L,
            tensionScore = 82,
            tensionLevel = TensionLevel.SEVERE,
            volumeScore = 0.88f,
            keywordScore = 0.92f,
            keywordsHit = "要投诉,医德,态度差",
            speedScore = 0.71f,
            interruptionScore = 0.83f,
            emotionLabel = "ANGRY",
            emotionConfidence = 0.91f,
            acousticEvent = "Shout",
            acousticConfidence = 0.87f,
            conflictStatus = ConflictStatus.CONFIRMED
        ),
        ConflictEventEntity(
            id = 3,
            segmentId = 5,
            roundRecordId = 9,
            patientId = 2,
            timestamp = System.currentTimeMillis() - 3 * 86_400_000L,
            tensionScore = 35,
            tensionLevel = TensionLevel.ATTENTION,
            volumeScore = 0.42f,
            keywordScore = 0.30f,
            keywordsHit = "麻烦",
            speedScore = 0.28f,
            interruptionScore = 0.35f,
            emotionLabel = "ANXIOUS",
            emotionConfidence = 0.55f,
            acousticEvent = "",
            acousticConfidence = 0f,
            conflictStatus = ConflictStatus.IGNORED
        )
    )

    // ============ 病程记录（按 MedicalRecordEntity 真实字段）============
    val medicalRecords = listOf(
        MedicalRecordEntity(
            id = 1,
            roundRecordId = 1,
            patientId = 1,
            diseaseType = DiseaseType.SPINAL_CORD_INJURY,
            date = "2024-08-01",
            generalCondition = "患者神清，精神可，体温正常。",
            chiefComplaintChange = "四肢活动障碍 3 周余",
            physicalExam = "双上肢肌力 3 级，双下肢肌力 4 级。",
            auxiliaryExam = "颈椎 CT：颈髓损伤",
            locationDiagnosis = "颈髓 C4-C5",
            qualitativeDiagnosis = "外伤性颈髓损伤",
            differentialDiagnosis = "颈椎病、脊髓炎",
            rehabGoal = "恢复部分生活自理能力",
            superiorOpinion = "同意当前治疗方案",
            status = RecordStatus.CONFIRMED,
            createdAt = 1722470400000L
        ),
        MedicalRecordEntity(
            id = 2,
            roundRecordId = 8,
            patientId = 1,
            diseaseType = DiseaseType.SPINAL_CORD_INJURY,
            date = "2024-08-09",
            generalCondition = "患者一般情况可，无发热、咳嗽。",
            chiefComplaintChange = "无新发不适",
            physicalExam = "神清，精神可，双上肢肌力 3 级，双下肢肌力 4 级。",
            auxiliaryExam = "",
            locationDiagnosis = "",
            qualitativeDiagnosis = "",
            differentialDiagnosis = "",
            rehabGoal = "继续当前康复治疗方案",
            superiorOpinion = "",
            status = RecordStatus.EDITED,
            createdAt = 1723161600000L
        ),
        MedicalRecordEntity(
            id = 3,
            roundRecordId = 9,
            patientId = 1,
            diseaseType = DiseaseType.SPINAL_CORD_INJURY,
            date = "2024-08-08",
            generalCondition = "患者精神可，体温正常。",
            chiefComplaintChange = "偶有双下肢麻木感",
            physicalExam = "肌力较前无明显变化。",
            status = RecordStatus.DRAFT,
            createdAt = 1723075200000L
        ),
        MedicalRecordEntity(
            id = 4,
            roundRecordId = 10,
            patientId = 1,
            diseaseType = DiseaseType.SPINAL_CORD_INJURY,
            date = "2024-08-07",
            generalCondition = "查房见患者精神可，体温正常。",
            chiefComplaintChange = "无明显不适",
            status = RecordStatus.CONFIRMED,
            createdAt = 1722988800000L
        ),
        MedicalRecordEntity(
            id = 5,
            roundRecordId = 11,
            patientId = 1,
            diseaseType = DiseaseType.SPINAL_CORD_INJURY,
            date = "2024-08-05",
            generalCondition = "患者经住院康复治疗，病情稳定。",
            chiefComplaintChange = "四肢活动较入院时好转",
            physicalExam = "双上肢肌力 3 级，双下肢肌力 4 级，感觉平面 T4 以下减退。",
            qualitativeDiagnosis = "颈髓损伤恢复期",
            rehabGoal = "门诊随访，继续家庭康复",
            status = RecordStatus.CONFIRMED,
            createdAt = 1722816000000L
        )
    )

    // ============ 查房记录（按 RoundRecordEntity 真实字段）============
    val roundRecords = listOf(
        RoundRecordEntity(
            id = 8,
            patientId = 1,
            date = "2024-08-09",
            startTime = 1723161600000L,
            endTime = 1723162320000L,
            durationSeconds = 720,
            audioFilePath = "/sdcard/recordings/8.pcm",
            aiSummary = "患者一般情况可，无发热、咳嗽。",
            hasConflict = true,
            status = RecordStatus.EDITED
        ),
        RoundRecordEntity(
            id = 9,
            patientId = 2,
            date = "2024-08-08",
            startTime = 1723075200000L,
            endTime = 1723075740000L,
            durationSeconds = 540,
            audioFilePath = "/sdcard/recordings/9.pcm",
            aiSummary = "右侧肢体无力较前减轻，神清。",
            hasConflict = false,
            status = RecordStatus.CONFIRMED
        ),
        RoundRecordEntity(
            id = 10,
            patientId = 3,
            date = "2024-08-07",
            startTime = 1722988800000L,
            endTime = 1722989400000L,
            durationSeconds = 600,
            audioFilePath = "/sdcard/recordings/10.pcm",
            aiSummary = "术后第 5 天，伤口愈合良好，已开始下地行走训练。",
            hasConflict = false,
            status = RecordStatus.CONFIRMED
        )
    )
}
