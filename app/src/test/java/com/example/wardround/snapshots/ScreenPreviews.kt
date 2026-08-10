package com.example.wardround.snapshots

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wardround.data.local.entity.*
import com.example.wardround.sdk.HeadsetState
import com.example.wardround.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

/**
 * 落地页截图用的测试 composable 集合（v2 - 适配新 UI 配色与设计）
 * 复刻生产 Screen 的视觉布局，但接受 mock 数据，不依赖 ViewModel
 */

// =====================================================================
// 1. 首页 HomeScreen（v2：顶部深绿摘要卡 + 圆形头像患者卡 + 底部大按钮）
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenPreview() {
    WardRoundTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.background
                ) {
                    Button(
                        onClick = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Teal500)
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("开始查房", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                // 顶部深色摘要卡片
                item { TodaySummaryCardPreview(patientCount = 5, headsetConnected = true) }

                // 患者列表标题
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("患者列表", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = {}) {
                            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("添加", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // 患者列表
                items(MockData.patients) { patient ->
                    EnhancedPatientCardPreview(patient = patient, onClick = {})
                }
            }
        }
    }
}

@Composable
private fun TodaySummaryCardPreview(patientCount: Int, headsetConnected: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Teal700)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Text("今日查房", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("准备开始新一天的查房工作", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$patientCount", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("在院患者", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (headsetConnected) SoftGreen else Color.White.copy(alpha = 0.4f)))
                        Spacer(Modifier.width(6.dp))
                        Text(if (headsetConnected) "已连接" else "未连接", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                    }
                    Text("Viaim AirGo", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun EnhancedPatientCardPreview(patient: PatientEntity, onClick: () -> Unit) {
    val diseaseColor = when (patient.diseaseType) {
        DiseaseType.CEREBRAL_INFARCTION -> Teal500
        DiseaseType.JOINT_REPLACEMENT -> WarmGray500
        DiseaseType.SPINAL_CORD_INJURY -> SoftAmber
    }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = diseaseColor.copy(alpha = 0.12f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(patient.name.take(1), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = diseaseColor)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(patient.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Surface(color = diseaseColor.copy(alpha = 0.1f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            patient.diseaseType.displayName,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = diseaseColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row {
                    if (patient.bedNumber.isNotBlank()) {
                        Text("${patient.bedNumber}床", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(patient.gender.ifBlank { "未填" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (patient.birthDate.isNotBlank()) {
                        Spacer(Modifier.width(12.dp))
                        Text(patient.birthDate, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
        }
    }
}

// =====================================================================
// 2. 录音页 RecordingScreen（v2：深色沉浸 + 波形 + 聊天气泡）
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingScreenPreview(
    isRecording: Boolean = true,
    tensionScore: Int = 25,
    tensionLevel: TensionLevel = TensionLevel.NORMAL,
    segmentCount: Int = 1,
    durationSeconds: Int = 154,
    asrStatus: String = "转写已连接"
) {
    val transcriptLines = MockData.recordingTranscriptLines
    val partialText = MockData.recordingPartialText

    val minutes = durationSeconds / 60
    val seconds = durationSeconds % 60
    val tensionColor = when (tensionLevel) {
        TensionLevel.NORMAL -> RecNormal
        TensionLevel.ATTENTION -> RecWarning
        TensionLevel.SUSPECTED -> RecWarning
        TensionLevel.SEVERE -> RecDanger
    }
    val barColor = tensionColor

    Box(modifier = Modifier.fillMaxSize().background(RecDarkBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部状态栏
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {}) {
                    Icon(Icons.Default.ArrowBack, "返回", tint = Color.White.copy(alpha = 0.7f))
                }
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(RecDanger))
                Spacer(Modifier.width(8.dp))
                Text("%02d:%02d".format(minutes, seconds), style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))

                // 分段计数
                Surface(color = RecDarkCard, shape = RoundedCornerShape(8.dp)) {
                    Text("第${segmentCount + 1}段", modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                }
                Spacer(Modifier.width(8.dp))

                // 张力指示
                Surface(color = tensionColor.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(tensionColor))
                        Spacer(Modifier.width(6.dp))
                        Text("$tensionScore", style = MaterialTheme.typography.labelMedium, color = tensionColor, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // ASR 状态
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(RecNormal))
                Spacer(Modifier.width(6.dp))
                Text(asrStatus, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
            }

            // 波形
            Row(
                modifier = Modifier.fillMaxWidth().height(80.dp).padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(24) { i ->
                    val fraction = listOf(0.4f, 0.5f, 0.6f, 0.7f, 0.8f, 0.9f, 1.0f).random()
                    val barHeight = (80 * fraction).toInt().coerceAtLeast(4).dp
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(2.dp))
                            .background(barColor.copy(alpha = 0.4f + fraction * 0.6f))
                    )
                }
            }

            Divider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))

            // 转写气泡
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(transcriptLines.size) { index ->
                    val isAlt = index % 2 == 1
                    val bubbleColor = if (isAlt) RecDarkCard else RecTealDim.copy(alpha = 0.3f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isAlt) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = bubbleColor,
                            shape = RoundedCornerShape(
                                topStart = 16.dp, topEnd = 16.dp,
                                bottomStart = if (isAlt) 16.dp else 4.dp,
                                bottomEnd = if (isAlt) 4.dp else 16.dp
                            ),
                            modifier = Modifier.widthIn(max = 300.dp)
                        ) {
                            Text(
                                text = transcriptLines[index],
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
                if (partialText.isNotBlank()) {
                    item {
                        val isAlt = transcriptLines.size % 2 == 1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isAlt) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                color = if (isAlt) RecDarkCard else RecTealDim.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(
                                    topStart = 16.dp, topEnd = 16.dp,
                                    bottomStart = if (isAlt) 16.dp else 4.dp,
                                    bottomEnd = if (isAlt) 4.dp else 16.dp
                                ),
                                modifier = Modifier.widthIn(max = 300.dp)
                            ) {
                                Text(
                                    partialText,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.5f),
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }

            // 底部停止按钮
            Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                FloatingActionButton(
                    onClick = {},
                    containerColor = RecDanger,
                    contentColor = Color.White,
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape
                ) {
                    Icon(Icons.Outlined.Stop, contentDescription = "停止录音", modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

// =====================================================================
// 3. 患者时间轴 PatientTimelineScreen（v2：可折叠患者信息卡 + 病程记录卡）
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientTimelineScreenPreview() {
    val patient = MockData.patients[0]
    val records = MockData.medicalRecords

    WardRoundTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(patient.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("${patient.bedNumber}床 · ${patient.diseaseType.displayName}", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Normal)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {}) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") }
                    },
                    actions = {
                        IconButton(onClick = {}) { Icon(Icons.Default.Edit, contentDescription = "编辑", tint = TextSecondary) }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // 患者信息卡（可折叠）
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {}.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("患者信息", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = TextSecondary)
                        }
                        // 信息行
                        Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                            InfoRowPreview("姓名", patient.name)
                            InfoRowPreview("性别", patient.gender)
                            InfoRowPreview("出生日期", patient.birthDate)
                            InfoRowPreview("病历号", patient.medicalRecordNumber)
                            InfoRowPreview("入院诊断", patient.admissionDiagnosis)
                            InfoRowPreview("疾病类型", patient.diseaseType.displayName)
                            InfoRowPreview("床号", "${patient.bedNumber}床")
                            InfoRowPreview("负责医师", patient.attendingPhysician)
                            InfoRowPreview("入院病情", patient.admissionCondition)
                        }
                    }
                }

                // 病程记录标题
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("病程记录", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text("${records.size}条记录", fontSize = 13.sp, color = TextHint)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(records, key = { it.id }) { record ->
                        RecordTimelineCardPreview(record = record)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRowPreview(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = TextHint, modifier = Modifier.width(72.dp))
        Text(value, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun RecordTimelineCardPreview(record: MedicalRecordEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(record.date, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.width(8.dp))
                    StatusBadgePreview(status = record.status)
                }
                Spacer(Modifier.height(4.dp))
                val summary = record.generalCondition.ifBlank {
                    record.chiefComplaintChange.ifBlank { "病程记录" }
                }
                Text(summary.take(60) + if (summary.length > 60) "..." else "", fontSize = 13.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = {}) {
                Icon(Icons.Default.PlayArrow, contentDescription = "播放", tint = Primary, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun StatusBadgePreview(status: RecordStatus) {
    val (bg, fg, label) = when (status) {
        RecordStatus.DRAFT -> Triple(TextHint.copy(alpha = 0.1f), TextSecondary, "草稿")
        RecordStatus.EDITED -> Triple(Warning.copy(alpha = 0.1f), Warning, "已编辑")
        RecordStatus.CONFIRMED -> Triple(Success.copy(alpha = 0.1f), Success, "已确认")
    }
    Surface(shape = RoundedCornerShape(4.dp), color = bg) {
        Text(label, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}

// =====================================================================
// 4. 冲突事件列表 ConflictListScreen（结构同前，但配色变化）
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConflictListScreenPreview() {
    val events = MockData.conflictEvents
    WardRoundTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("冲突事件", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
                )
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = true, onClick = {}, label = { Text("全部", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Teal500, selectedLabelColor = OnPrimary))
                    FilterChip(selected = false, onClick = {}, label = { Text("待确认", fontSize = 13.sp) })
                    FilterChip(selected = false, onClick = {}, label = { Text("已确认", fontSize = 13.sp) })
                    FilterChip(selected = false, onClick = {}, label = { Text("已忽略", fontSize = 13.sp) })
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(events, key = { it.id }) { event ->
                        ConflictEventCardPreview(event)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConflictEventCardPreview(event: ConflictEventEntity) {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    val date = dateFormat.format(Date(event.timestamp))
    val time = timeFormat.format(Date(event.timestamp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(date, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(time, fontSize = 12.sp, color = TextSecondary)
                }
                TensionLevelBadgePreview(tensionLevel = event.tensionLevel)
            }
            Spacer(Modifier.height(12.dp))
            val tensionColor = when (event.tensionLevel) {
                TensionLevel.NORMAL -> TensionNormal
                TensionLevel.ATTENTION -> TensionAttention
                TensionLevel.SUSPECTED -> TensionSuspected
                TensionLevel.SEVERE -> TensionSevere
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("紧张度: ", fontSize = 13.sp, color = TextSecondary)
                Text("${event.tensionScore}分", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tensionColor)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (event.emotionLabel.isNotEmpty()) {
                    MetricChipPreview(event.emotionLabel, event.emotionConfidence)
                }
                if (event.acousticEvent.isNotEmpty()) {
                    MetricChipPreview(event.acousticEvent, event.acousticConfidence)
                }
            }
        }
    }
}

@Composable
private fun TensionLevelBadgePreview(tensionLevel: TensionLevel) {
    val (label, bg, fg) = when (tensionLevel) {
        TensionLevel.NORMAL -> Triple("正常", SoftGreenLight, SoftGreen)
        TensionLevel.ATTENTION -> Triple("关注", SoftAmberLight, SoftAmber)
        TensionLevel.SUSPECTED -> Triple("疑似", SoftAmberLight, SoftAmber)
        TensionLevel.SEVERE -> Triple("严重", SoftRedLight, SoftRed)
    }
    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
        Text(label, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}

@Composable
private fun MetricChipPreview(label: String, confidence: Float) {
    Surface(shape = RoundedCornerShape(6.dp), color = SurfaceVariant) {
        Text("$label ${(confidence * 100).toInt()}%", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

// =====================================================================
// 5. 冲突详情 ConflictDetailScreen
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConflictDetailScreenPreview(
    event: ConflictEventEntity = MockData.conflictEvents[1],
    patient: PatientEntity = MockData.patients[0]
) {
    WardRoundTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("冲突详情", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = {}) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
                )
            },
            bottomBar = {
                // 底部音频播放条
                Surface(modifier = Modifier.fillMaxWidth(), color = Surface, shadowElevation = 4.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledIconButton(
                            onClick = {},
                            modifier = Modifier.size(48.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Teal500),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "播放", tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("02:14", fontSize = 12.sp, color = TextSecondary)
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(SurfaceVariant)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth(0.35f).fillMaxHeight().background(Teal500))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("06:12", fontSize = 12.sp, color = TextSecondary)
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
            ) {
                // Warning banner
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Danger.copy(alpha = 0.08f)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("检测到 ${patient.name} 存在潜在冲突", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Danger)
                            Spacer(Modifier.height(2.dp))
                            Text("请回听片段并确认是否归档", fontSize = 12.sp, color = TextSecondary)
                        }
                        Spacer(Modifier.width(12.dp))
                        FilledIconButton(
                            onClick = {},
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Danger, contentColor = OnPrimary)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "播放片段", modifier = Modifier.size(24.dp))
                        }
                    }
                }

                // 紧张度大分数
                val tensionColor = when (event.tensionLevel) {
                    TensionLevel.NORMAL -> TensionNormal
                    TensionLevel.ATTENTION -> TensionAttention
                    TensionLevel.SUSPECTED -> TensionSuspected
                    TensionLevel.SEVERE -> TensionSevere
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("${event.tensionScore}分", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = tensionColor, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(4.dp))
                    val label = when (event.tensionLevel) {
                        TensionLevel.NORMAL -> "正常"
                        TensionLevel.ATTENTION -> "关注"
                        TensionLevel.SUSPECTED -> "疑似冲突"
                        TensionLevel.SEVERE -> "严重冲突"
                    }
                    Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = tensionColor)
                }
                Spacer(Modifier.height(16.dp))

                // 状态徽章
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Surface(shape = RoundedCornerShape(6.dp), color = if (event.conflictStatus == ConflictStatus.CONFIRMED) Danger.copy(alpha = 0.12f) else SoftAmberLight) {
                        Text(
                            if (event.conflictStatus == ConflictStatus.CONFIRMED) "已确认冲突" else "疑似冲突",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (event.conflictStatus == ConflictStatus.CONFIRMED) Danger else SoftAmber,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("冲突指标", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, modifier = Modifier.padding(horizontal = 16.dp))
                Spacer(Modifier.height(8.dp))

                // 2x3 指标网格
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCardPreview("音量", "${(event.volumeScore * 100).toInt()}分", Modifier.weight(1f))
                        MetricCardPreview("关键词", event.keywordsHit.ifEmpty { "无" }, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCardPreview("语速突升", "${(event.speedScore * 100).toInt()}分", Modifier.weight(1f))
                        MetricCardPreview("话语打断", "${(event.interruptionScore * 100).toInt()}分", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCardPreview("情感标签", if (event.emotionLabel.isNotEmpty()) "${event.emotionLabel} ${(event.emotionConfidence * 100).toInt()}%" else "无", Modifier.weight(1f))
                        MetricCardPreview("声学事件", if (event.acousticEvent.isNotEmpty()) "${event.acousticEvent} ${(event.acousticConfidence * 100).toInt()}%" else "无", Modifier.weight(1f))
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 完整转写
                Text("完整转写", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, modifier = Modifier.padding(horizontal = 16.dp))
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
                ) {
                    Text(
                        text = MockData.recordingTranscriptLines.joinToString("\n\n"),
                        fontSize = 14.sp,
                        color = TextPrimary,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                // 操作按钮
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = {}, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                        Text("误报忽略", fontSize = 14.sp)
                    }
                    Button(
                        onClick = {},
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = OnPrimary)
                    ) {
                        Text("确认归档", fontSize = 14.sp)
                    }
                }

                Spacer(Modifier.height(80.dp))
            }
        }
    }
}

@Composable
private fun MetricCardPreview(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, textAlign = TextAlign.Center)
        }
    }
}

// =====================================================================
// 6. 按日期浏览 CalendarScreen（v2：日期分组 + 患者匹配 + 未匹配片段）
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreenPreview() {
    WardRoundTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("按日期浏览", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(listOf("2024-08-09", "2024-08-08", "2024-08-07")) { date ->
                    DateCardPreview(date, isSelected = date == "2024-08-09")
                }
            }
        }
    }
}

@Composable
private fun DateCardPreview(date: String, isSelected: Boolean) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = if (isSelected) Teal500.copy(alpha = 0.05f) else Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable {}.padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = Teal500, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(date, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSelected) {
                        Text("3位患者", fontSize = 13.sp, color = TextSecondary)
                        Spacer(Modifier.width(4.dp))
                    }
                    Icon(
                        imageVector = if (isSelected) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null, tint = TextHint
                    )
                }
            }
            AnimatedVisibility(visible = isSelected, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column {
                    HorizontalDivider(color = SurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    listOf(
                        Triple(MockData.patients[0], false, "1段 · 12分4秒"),
                        Triple(MockData.patients[1], false, "3段 · 9分0秒"),
                        Triple(MockData.patients[2], true, "4段 · 10分0秒")
                    ).forEach { (patient, hasConflict, info) ->
                        CalendarPatientItemPreview(patient = patient, hasConflict = hasConflict, info = info)
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarPatientItemPreview(patient: PatientEntity, hasConflict: Boolean, info: String) {
    val diseaseColor = when (patient.diseaseType) {
        DiseaseType.CEREBRAL_INFARCTION -> Teal500
        DiseaseType.JOINT_REPLACEMENT -> WarmGray500
        DiseaseType.SPINAL_CORD_INJURY -> SoftAmber
    }
    Row(
        modifier = Modifier.fillMaxWidth().clickable {}.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(18.dp),
            color = diseaseColor.copy(alpha = 0.12f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(patient.name.take(1), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = diseaseColor)
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(patient.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            Spacer(Modifier.height(2.dp))
            Row {
                if (patient.bedNumber.isNotBlank()) {
                    Text("${patient.bedNumber}床", fontSize = 12.sp, color = TextSecondary)
                    Spacer(Modifier.width(10.dp))
                }
                Text(patient.diseaseType.displayName, fontSize = 12.sp, color = TextSecondary)
                Spacer(Modifier.width(10.dp))
                Text(info, fontSize = 12.sp, color = TextSecondary)
            }
        }
        if (hasConflict) {
            Surface(shape = RoundedCornerShape(4.dp), color = Danger.copy(alpha = 0.1f)) {
                Text("冲突", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Danger, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
    }
}

// =====================================================================
// 7. 查房回顾 RoundReviewScreen（v2：分段匹配患者页）
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoundReviewScreenPreview() {
    val segments = MockData.recordingTranscriptLines.take(3)
    val patients = MockData.patients

    WardRoundTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("查房完成", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = {}) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
                )
            },
            bottomBar = {
                Surface(color = Surface, shadowElevation = 4.dp) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Button(
                            onClick = {},
                            modifier = Modifier.fillMaxWidth(),
                            enabled = true,
                            colors = ButtonDefaults.buttonColors(containerColor = Teal500),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("一键生成全部病程记录", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                // 顶部信息
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("查房完成", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            InfoChipPreview("日期", "2024-08-09")
                            InfoChipPreview("记录段", "3段")
                            InfoChipPreview("录音时长", "12分4秒")
                        }
                    }
                }

                // 分段匹配卡
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(segments) { index, transcript ->
                        SegmentMatchCardPreview(
                            index = index,
                            transcript = transcript,
                            isMatched = index != 1,
                            matchedPatient = if (index == 0) patients[0] else if (index == 2) patients[2] else null,
                            hasConflict = index == 2,
                            patients = patients
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoChipPreview(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Text(label, fontSize = 12.sp, color = TextSecondary)
    }
}

@Composable
private fun SegmentMatchCardPreview(
    index: Int,
    transcript: String,
    isMatched: Boolean,
    matchedPatient: PatientEntity?,
    hasConflict: Boolean,
    patients: List<PatientEntity>
) {
    val tensionLevel = if (hasConflict) TensionLevel.SUSPECTED else TensionLevel.NORMAL
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isMatched) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isMatched) Success else Warning,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("第${index + 1}段", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                }
                if (hasConflict) {
                    TensionLevelBadgePreview(tensionLevel = tensionLevel)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (isMatched && matchedPatient != null) {
                Row(modifier = Modifier.fillMaxWidth().clickable {}.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(36.dp).padding(4.dp), contentAlignment = Alignment.Center) {
                        Text(matchedPatient.name.take(1), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Success)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(matchedPatient.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Row {
                            Text("${matchedPatient.bedNumber}床", fontSize = 13.sp, color = TextSecondary)
                            Spacer(Modifier.width(8.dp))
                            Text(matchedPatient.diseaseType.displayName, fontSize = 13.sp, color = TextSecondary)
                        }
                    }
                }
            } else {
                // 未匹配
                Text(transcript.take(80) + if (transcript.length > 80) "..." else "", fontSize = 13.sp, color = TextHint, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 4.dp))
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().clickable {},
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("选择匹配患者", fontSize = 14.sp, color = TextHint)
                        Text("▼", fontSize = 14.sp, color = TextSecondary)
                    }
                }
            }
        }
    }
}

// =====================================================================
// 8. 设置 SettingsScreen（v2：存储/数据导出/账号凭证等分区）
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenPreview() {
    WardRoundTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("设置", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
            ) {
                Spacer(Modifier.height(8.dp))

                // Section 1: 存储管理
                SettingsSectionHeader("存储管理")
                SettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("存储空间", fontSize = 14.sp, color = TextPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text("已使用 128 MB", fontSize = 12.sp, color = TextSecondary)
                        }
                        Text("128 MB", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Teal500)
                    }
                    HorizontalDivider(color = SurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Danger, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("清理录音缓存", fontSize = 14.sp, color = Danger)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextHint)
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Section 2: 数据导出
                SettingsSectionHeader("数据导出")
                SettingsCard {
                    SettingsRowPreview(Icons.Default.FileDownload, Teal500, "导出全部记录", "导出所有查房记录为CSV")
                    HorizontalDivider(color = SurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRowPreview(Icons.Default.FileDownload, Danger, "导出冲突事件", "导出所有冲突事件为CSV")
                }

                Spacer(Modifier.height(16.dp))

                // Section 3: 账号凭证
                SettingsSectionHeader("账号凭证")
                SettingsCard {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("AppKey", fontSize = 12.sp, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text("sk-***********f16cb94fac665652f73", fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(12.dp))
                        Text("DeepSeek API Key", fontSize = 12.sp, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text("sk-***********e74298a6d538af9", fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Section 4: AI 模型
                SettingsSectionHeader("AI 模型")
                SettingsCard {
                    SettingsModelRowPreview("PANNs 声学事件", "TFLite · 20 MB", "已加载", true)
                    HorizontalDivider(color = SurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsModelRowPreview("emotion2vec 情感识别", "ONNX INT8 · 86 MB", "已加载", true)
                    HorizontalDivider(color = SurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsModelRowPreview("ALBERT 语义分类", "TFLite · 16 MB", "已加载", true)
                }

                Spacer(Modifier.height(16.dp))

                // Section 5: 关于
                SettingsSectionHeader("关于")
                SettingsCard {
                    SettingsRowPreview(Icons.Default.Info, TextSecondary, "版本信息", "v0.2.0 · 2026.08")
                    HorizontalDivider(color = SurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRowPreview(Icons.Default.Security, Success, "数据安全", "端侧 AI 推理 · 数据本地化")
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsRowPreview(icon: androidx.compose.ui.graphics.vector.ImageVector, iconTint: Color, title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = TextPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 12.sp, color = TextSecondary)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextHint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsModelRowPreview(title: String, subtitle: String, value: String, highlight: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = TextPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 12.sp, color = TextSecondary)
        }
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (highlight) Success else TextSecondary)
    }
}

// ===== itemsIndexed helper for LazyColumn =====
private inline fun <T> androidx.compose.foundation.lazy.LazyListScope.itemsIndexed(
    items: List<T>,
    crossinline contentType: (T) -> Any? = { null },
    crossinline itemContent: @androidx.compose.runtime.Composable (Int, T) -> Unit
) {
    items(items.size, contentType = { contentType(items[it]) }) { index ->
        itemContent(index, items[index])
    }
}

// =====================================================================
// 9. AI 一键生成病程 RecordEditScreen（v2：王继文 病程详情）
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordEditScreenPreview(
    patient: PatientEntity = MockData.patients[0],         // 王继文
    record: MedicalRecordEntity = MockData.medicalRecords[1] // 2024-08-09 的病程
) {
    WardRoundTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("病程记录", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("${patient.name} · ${patient.bedNumber}床", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Normal)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {}) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") }
                    },
                    actions = {
                        // 状态徽章：AI 已编辑
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Warning.copy(alpha = 0.12f),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.SmartToy, contentDescription = null, tint = Warning, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("AI 已生成", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Warning)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
                )
            },
            bottomBar = {
                Surface(modifier = Modifier.fillMaxWidth(), color = Surface, shadowElevation = 4.dp) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        // 底部音频播放条
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledIconButton(
                                onClick = {},
                                modifier = Modifier.size(48.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Teal500),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "播放录音", tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text("00:42", fontSize = 12.sp, color = TextSecondary)
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(SurfaceVariant)) {
                                Box(modifier = Modifier.fillMaxWidth(0.22f).fillMaxHeight().background(Teal500))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("03:18", fontSize = 12.sp, color = TextSecondary)
                        }
                        Spacer(Modifier.height(12.dp))
                        // 操作按钮
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = {},
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("继续编辑", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {},
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Success)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("确认归档", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(8.dp))

                // AI 生成来源卡
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Teal500.copy(alpha = 0.06f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Teal500.copy(alpha = 0.15f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Teal500, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DeepSeek · 1.5s 生成", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Teal700)
                            Spacer(Modifier.height(2.dp))
                            Text("基于 3 分 18 秒录音自动提取", fontSize = 11.sp, color = TextSecondary)
                        }
                        Text(record.date, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 疾病类型芯片
                Row(modifier = Modifier.fillMaxWidth()) {
                    Surface(shape = RoundedCornerShape(16.dp), color = SoftAmber.copy(alpha = 0.12f)) {
                        Text(
                            text = patient.diseaseType.displayName,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontSize = 13.sp, fontWeight = FontWeight.Medium, color = SoftAmber
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 字段列表（可编辑字段，所有字段用真实内容填满）
                EditableFieldPreview(
                    label = "今日一般情况",
                    value = record.generalCondition,
                    hasAudio = true
                )
                EditableFieldPreview(
                    label = "主诉变化",
                    value = record.chiefComplaintChange,
                    hasAudio = true
                )
                EditableFieldPreview(
                    label = "查体",
                    value = record.physicalExam,
                    hasAudio = true
                )
                EditableFieldPreview(
                    label = "辅助检查",
                    value = record.auxiliaryExam.ifBlank { "本期无新增辅助检查" },
                    hasAudio = true
                )
                EditableFieldPreview(
                    label = "定位诊断",
                    value = record.locationDiagnosis.ifBlank { "颈髓 C4-C5（同前）" },
                    hasAudio = true
                )
                EditableFieldPreview(
                    label = "定性诊断",
                    value = record.qualitativeDiagnosis.ifBlank { "外伤性颈髓损伤恢复期" },
                    hasAudio = true
                )
                EditableFieldPreview(
                    label = "鉴别诊断",
                    value = record.differentialDiagnosis.ifBlank { "颈椎病、脊髓炎（已排除）" },
                    hasAudio = true
                )
                EditableFieldPreview(
                    label = "康复目标与措施",
                    value = record.rehabGoal,
                    hasAudio = true
                )
                EditableFieldPreview(
                    label = "上级医师意见",
                    value = record.superiorOpinion.ifBlank { "同意目前康复方案，继续观察" },
                    hasAudio = false
                )

                // 脊髓损伤专属字段
                Spacer(Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftAmber.copy(alpha = 0.06f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MedicalServices, contentDescription = null, tint = SoftAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("脊髓损伤专属字段", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        }
                        Spacer(Modifier.height(10.dp))
                        SpinalFieldRow("ASIA 分级", "C 级（运动不完全损伤）")
                        SpinalFieldRow("感觉平面", "T4 以下感觉减退")
                        SpinalFieldRow("运动平面", "C5 关键肌肌力 3 级")
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun EditableFieldPreview(label: String, value: String, hasAudio: Boolean) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            if (hasAudio) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Primary.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "播放片段", tint = Primary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("播放片段", fontSize = 11.sp, color = Primary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = SurfaceVariant.copy(alpha = 0.5f),
            border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceVariant)
        ) {
            Text(
                text = value,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                fontSize = 14.sp,
                color = TextPrimary,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun SpinalFieldRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, color = TextSecondary, modifier = Modifier.weight(0.4f))
        Text(value, fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.6f))
    }
}
