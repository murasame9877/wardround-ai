package com.example.wardround.ui.roundreview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wardround.data.local.entity.PatientEntity
import com.example.wardround.ui.components.TensionLevelBadge
import com.example.wardround.ui.theme.Primary
import com.example.wardround.ui.theme.Success
import com.example.wardround.ui.theme.Surface
import com.example.wardround.ui.theme.SurfaceVariant
import com.example.wardround.ui.theme.TextHint
import com.example.wardround.ui.theme.TextPrimary
import com.example.wardround.ui.theme.TextSecondary
import com.example.wardround.ui.theme.Warning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoundReviewScreen(
    roundRecordId: Long,
    onPatientClick: (Long) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToTemplates: () -> Unit,
    viewModel: RoundReviewViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("查房完成", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        },
        bottomBar = {
            if (uiState.segments.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // 生成完成后显示"查看记录"按钮
                    if (uiState.generationComplete) {
                        Button(
                            onClick = onNavigateToCalendar,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Success),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "查看全部记录",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        return@Column
                    }

                    // 模板选择器
                    TemplateSelector(
                        templates = uiState.templates,
                        selectedTemplateId = uiState.selectedTemplateId,
                        onSelectTemplate = { viewModel.selectTemplate(it) },
                        onNavigateToTemplates = onNavigateToTemplates,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    val hasMatched = uiState.matchedCount > 0
                    Button(
                        onClick = { viewModel.generateAllRecords() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isGenerating && hasMatched,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (uiState.isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = androidx.compose.ui.graphics.Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = if (uiState.isGenerating) "正在生成..." else "一键生成全部病程记录",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (!hasMatched) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "请先为每个分段匹配患者，再生成病程记录",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 头部信息
            RoundHeaderSection(
                roundDate = uiState.roundDate,
                segmentCount = uiState.segmentCount,
                totalDuration = uiState.totalDuration
            )

            // AI 生成进度卡片
            AnimatedVisibility(
                visible = uiState.isGenerating || uiState.generationComplete,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                GenerationProgressCard(
                    isGenerating = uiState.isGenerating,
                    progress = uiState.generationProgress,
                    generatedCount = uiState.generatedCount,
                    totalCount = uiState.totalToGenerate,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            // 分段列表
            val sortedSegments = uiState.segments.sortedByDescending { it.isConflict }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sortedSegments, key = { it.segment.id }) { segmentWithMatch ->
                    SegmentMatchCard(
                        segmentWithMatch = segmentWithMatch,
                        patients = uiState.patients,
                        onMatchPatient = { segmentId, patientId, patientName ->
                            viewModel.matchPatient(segmentId, patientId, patientName)
                        },
                        onUnmatchPatient = { segmentId ->
                            viewModel.unmatchPatient(segmentId)
                        },
                        onPatientClick = onPatientClick
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateSelector(
    templates: List<com.example.wardround.data.local.entity.MedicalTemplateEntity>,
    selectedTemplateId: Long,
    onSelectTemplate: (Long) -> Unit,
    onNavigateToTemplates: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedTemplate = templates.find { it.id == selectedTemplateId }
    val displayText = selectedTemplate?.let { if (it.isPreset) "[预置] ${it.name}" else it.name }
        ?: "默认模板（按疾病类型）"

    Card(
        modifier = modifier.fillMaxWidth().clickable { expanded = true },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    Icons.Filled.Description,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "病程记录模板",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                    Text(
                        text = displayText,
                        fontSize = 13.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(text = "▼", fontSize = 12.sp, color = TextSecondary)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        "默认模板（按疾病类型）",
                        fontWeight = if (selectedTemplateId == 0L) FontWeight.Bold else FontWeight.Normal
                    )
                },
                onClick = {
                    onSelectTemplate(0)
                    expanded = false
                }
            )
            if (templates.isNotEmpty()) {
                HorizontalDivider()
                templates.forEach { template ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (template.isPreset) "[预置] ${template.name}" else template.name,
                                fontWeight = if (template.id == selectedTemplateId) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            onSelectTemplate(template.id)
                            expanded = false
                        }
                    )
                }
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Text(
                        "管理模板...",
                        color = Primary,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                onClick = {
                    expanded = false
                    onNavigateToTemplates()
                }
            )
        }
    }
}

@Composable
private fun GenerationProgressCard(
    isGenerating: Boolean,
    progress: String,
    generatedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isGenerating) Primary.copy(alpha = 0.06f) else Success.copy(alpha = 0.06f)
    val accentColor = if (isGenerating) Primary else Success

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = accentColor,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                } else {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = progress,
                    fontSize = 14.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
            }

            if (isGenerating && totalCount > 0) {
                Spacer(Modifier.height(10.dp))
                val progressFraction = generatedCount.toFloat() / totalCount.toFloat()
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier.fillMaxWidth(),
                    color = accentColor,
                    trackColor = SurfaceVariant,
                    strokeCap = StrokeCap.Round
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${generatedCount}/${totalCount}",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun RoundHeaderSection(
    roundDate: String,
    segmentCount: Int,
    totalDuration: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "查房完成",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                InfoChip(label = "日期", value = roundDate)
                InfoChip(label = "记录段", value = "${segmentCount}段")
                InfoChip(label = "录音时长", value = totalDuration)
            }
        }
    }
}

@Composable
private fun InfoChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = TextSecondary
        )
    }
}

@Composable
private fun SegmentMatchCard(
    segmentWithMatch: SegmentWithMatch,
    patients: List<PatientEntity>,
    onMatchPatient: (Long, Long, String) -> Unit,
    onUnmatchPatient: (Long) -> Unit,
    onPatientClick: (Long) -> Unit
) {
    val segment = segmentWithMatch.segment
    val isMatched = segment.isMatched && segmentWithMatch.matchedPatient != null
    var matchExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            // 顶部：状态图标 + 冲突标记
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isMatched) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                        contentDescription = null,
                        tint = if (isMatched) Success else Warning,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "第${segment.segmentIndex + 1}段",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }

                if (segmentWithMatch.isConflict) {
                    TensionLevelBadge(
                        tensionLevel = segment.tensionLevel,
                        modifier = Modifier
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (isMatched) {
                val patient = segmentWithMatch.matchedPatient!!
                val isNewPatient = segmentWithMatch.isNewPatient

                // 已匹配：显示患者信息，点击可更换
                Box {
                    MatchedPatientInfo(
                        patient = patient,
                        isNewPatient = isNewPatient,
                        onClick = { matchExpanded = true }
                    )

                    DropdownMenu(
                        expanded = matchExpanded,
                        onDismissRequest = { matchExpanded = false }
                    ) {
                        // 当前匹配信息
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        "当前：${patient.name} · ${patient.bedNumber}床",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        if (isNewPatient) "（自动新建）" else "（已有患者）",
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                }
                            },
                            onClick = { matchExpanded = false },
                            enabled = false
                        )
                        HorizontalDivider()
                        // 其他已有患者
                        patients.filter { it.id != patient.id }.forEach { otherPatient ->
                            DropdownMenuItem(
                                text = {
                                    Text("${otherPatient.name} · ${otherPatient.bedNumber}床 · ${otherPatient.diseaseType.displayName}")
                                },
                                onClick = {
                                    matchExpanded = false
                                    onMatchPatient(segment.id, otherPatient.id, otherPatient.name)
                                }
                            )
                        }
                        if (patients.any { it.id != patient.id }) {
                            HorizontalDivider()
                        }
                        // 取消匹配
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "取消匹配",
                                    color = Warning,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            onClick = {
                                matchExpanded = false
                                onUnmatchPatient(segment.id)
                            }
                        )
                    }
                }
            } else {
                // 未匹配：显示转写文本预览 + 匹配下拉
                UnmatchedSegmentContent(
                    transcript = segment.fullTranscript,
                    patients = patients,
                    segmentId = segment.id,
                    onMatchPatient = onMatchPatient
                )
            }
        }
    }
}

@Composable
private fun MatchedPatientInfo(
    patient: PatientEntity,
    isNewPatient: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = patient.name.take(1),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (isNewPatient) Primary else Success
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = patient.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .background(
                            color = if (isNewPatient) Primary.copy(alpha = 0.12f) else Success.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isNewPatient) "新建" else "已有",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isNewPatient) Primary else Success
                    )
                }
            }
            Row {
                Text(
                    text = "${patient.bedNumber}床",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = patient.diseaseType.displayName,
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
        }
        // 点击切换提示
        Text(
            text = "切换 ▼",
            fontSize = 11.sp,
            color = TextHint
        )
    }
}

@Composable
private fun UnmatchedSegmentContent(
    transcript: String,
    patients: List<PatientEntity>,
    segmentId: Long,
    onMatchPatient: (Long, Long, String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedPatient by remember { mutableStateOf<PatientEntity?>(null) }

    Column {
        // 转写文本预览
        if (transcript.isNotBlank()) {
            Text(
                text = transcript.take(80) + if (transcript.length > 80) "..." else "",
                fontSize = 13.sp,
                color = TextHint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        // 匹配下拉
        Box {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true },
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedPatient?.let { "${it.name} · ${it.bedNumber}床" }
                            ?: "选择匹配患者",
                        fontSize = 14.sp,
                        color = if (selectedPatient != null) TextPrimary else TextHint
                    )
                    Text(
                        text = "▼",
                        fontSize = 14.sp,
                        color = TextSecondary
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                patients.forEach { patient ->
                    DropdownMenuItem(
                        text = {
                            Text("${patient.name} · ${patient.bedNumber}床 · ${patient.diseaseType.displayName}")
                        },
                        onClick = {
                            selectedPatient = patient
                            expanded = false
                            onMatchPatient(segmentId, patient.id, patient.name)
                        }
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            "+ 新建患者",
                            color = Primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    onClick = {
                        expanded = false
                        // TODO: 导航到新建患者页面
                    }
                )
            }
        }
    }
}