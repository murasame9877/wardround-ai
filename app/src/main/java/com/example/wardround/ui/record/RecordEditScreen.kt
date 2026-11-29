package com.example.wardround.ui.record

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wardround.data.local.entity.RecordStatus
import com.example.wardround.data.local.entity.bgColor
import com.example.wardround.data.local.entity.label
import com.example.wardround.data.local.entity.textColor
import com.example.wardround.ui.components.AudioPlayerBar
import com.example.wardround.ui.theme.Primary
import com.example.wardround.ui.theme.Secondary
import com.example.wardround.ui.theme.Success
import com.example.wardround.ui.theme.Surface
import com.example.wardround.ui.theme.SurfaceVariant
import com.example.wardround.ui.theme.TextHint
import com.example.wardround.ui.theme.TextPrimary
import com.example.wardround.ui.theme.TextSecondary
import com.example.wardround.ui.theme.Warning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordEditScreen(
    medicalRecordId: Long,
    onNavigateBack: () -> Unit,
    viewModel: RecordEditViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // 保存/归档反馈
    LaunchedEffect(uiState.saveMessage) {
        uiState.saveMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSaveMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("病程记录", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    RecordStatusBadge(status = uiState.status)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        },
        bottomBar = {
            if (!uiState.isLoading) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    // 音频播放器
                    AudioPlayerBar(
                        isPlaying = uiState.isAudioPlaying,
                        currentTime = uiState.audioCurrentTime,
                        totalTime = uiState.audioTotalTime,
                        progress = uiState.audioProgress,
                        onPlayPause = { viewModel.toggleAudioPlayback() },
                        onSeek = { viewModel.seekAudio(it) }
                    )

                    Spacer(Modifier.height(8.dp))

                    // 操作按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.saveDraft() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Primary
                            )
                        ) {
                            Text(
                                text = "保存草稿",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = { viewModel.confirmAndArchive() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Success)
                        ) {
                            Text(
                                text = "确认归档",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Primary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(8.dp))

                // 疾病类型芯片
                if (uiState.diseaseType.isNotBlank()) {
                    DiseaseTypeSection(diseaseType = uiState.diseaseType)
                }

                Spacer(Modifier.height(12.dp))

                // 可编辑字段区域
                EditableFieldSection(
                    label = "今日一般情况",
                    value = uiState.generalCondition,
                    onValueChange = { viewModel.onGeneralConditionChange(it) },
                    showPlayButton = true
                )

                EditableFieldSection(
                    label = "主诉变化",
                    value = uiState.chiefComplaintChange,
                    onValueChange = { viewModel.onChiefComplaintChange(it) },
                    showPlayButton = true
                )

                EditableFieldSection(
                    label = "查体",
                    value = uiState.physicalExam,
                    onValueChange = { viewModel.onPhysicalExamChange(it) },
                    showPlayButton = true
                )

                EditableFieldSection(
                    label = "辅助检查",
                    value = uiState.auxiliaryExam,
                    onValueChange = { viewModel.onAuxiliaryExamChange(it) },
                    showPlayButton = true
                )

                EditableFieldSection(
                    label = "定位诊断",
                    value = uiState.locationDiagnosis,
                    onValueChange = { viewModel.onLocationDiagnosisChange(it) },
                    showPlayButton = true
                )

                EditableFieldSection(
                    label = "定性诊断",
                    value = uiState.qualitativeDiagnosis,
                    onValueChange = { viewModel.onQualitativeDiagnosisChange(it) },
                    showPlayButton = true
                )

                EditableFieldSection(
                    label = "鉴别诊断",
                    value = uiState.differentialDiagnosis,
                    onValueChange = { viewModel.onDifferentialDiagnosisChange(it) },
                    showPlayButton = true
                )

                EditableFieldSection(
                    label = "康复目标与措施",
                    value = uiState.rehabGoal,
                    onValueChange = { viewModel.onRehabGoalChange(it) },
                    showPlayButton = true
                )

                EditableFieldSection(
                    label = "上级医师意见",
                    value = uiState.superiorOpinion,
                    onValueChange = { viewModel.onSuperiorOpinionChange(it) },
                    showPlayButton = false
                )

                // 手动补充区域
                Spacer(Modifier.height(12.dp))
                ManualSupplementSection(diseaseType = uiState.diseaseType)

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RecordStatusBadge(status: RecordStatus) {
    val icon = when (status) {
        RecordStatus.DRAFT -> Icons.Filled.SmartToy
        RecordStatus.EDITED -> Icons.Filled.Edit
        RecordStatus.CONFIRMED -> Icons.Filled.CheckCircle
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = status.bgColor,
        modifier = Modifier.padding(end = 12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = status.textColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = status.label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = status.textColor
            )
        }
    }
}

@Composable
private fun DiseaseTypeSection(diseaseType: String) {
    Row(
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Secondary.copy(alpha = 0.12f)
        ) {
            Text(
                text = diseaseType,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Secondary
            )
        }
    }
}

@Composable
private fun EditableFieldSection(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    showPlayButton: Boolean
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            if (showPlayButton) {
                Surface(
                    onClick = { /* TODO: 播放对应片段 */ },
                    shape = RoundedCornerShape(8.dp),
                    color = Primary.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "播放片段",
                            tint = Primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "播放片段",
                            fontSize = 12.sp,
                            color = Primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 5,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                color = TextPrimary
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Primary.copy(alpha = 0.5f),
                unfocusedBorderColor = SurfaceVariant,
                focusedContainerColor = Surface,
                unfocusedContainerColor = Surface
            ),
            shape = RoundedCornerShape(8.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
    }
}

@Composable
private fun ManualSupplementSection(diseaseType: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "手动补充字段",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = when (diseaseType) {
                    "脑梗死" -> "疾病专属字段：NIHSS评分、TOAST分型、梗死部位、血管评估"
                    "关节置换术后" -> "疾病专属字段：关节活动度、伤口愈合情况、假体位置评估"
                    "脊髓损伤" -> "疾病专属字段：ASIA分级、感觉平面、运动平面、神经损伤平面"
                    "需核对" -> "请先核对疾病类型，再展示对应的专属字段"
                    else -> "暂无该疾病类型的专属字段"
                },
                fontSize = 13.sp,
                color = TextSecondary
            )
            Spacer(Modifier.height(8.dp))

            // 手动补充输入框
            OutlinedTextField(
                value = "",
                onValueChange = { /* TODO: 处理手动补充字段 */ },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("补充其他信息...", fontSize = 13.sp, color = TextHint)
                },
                minLines = 3,
                maxLines = 6,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    color = TextPrimary
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Warning.copy(alpha = 0.5f),
                    unfocusedBorderColor = SurfaceVariant,
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface
                ),
                shape = RoundedCornerShape(8.dp)
            )
        }
    }
}