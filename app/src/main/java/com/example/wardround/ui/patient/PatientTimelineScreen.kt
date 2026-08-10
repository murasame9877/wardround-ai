package com.example.wardround.ui.patient

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wardround.data.local.entity.DiseaseType
import com.example.wardround.data.local.entity.MedicalRecordEntity
import com.example.wardround.data.local.entity.RecordStatus
import com.example.wardround.data.local.entity.bgColor
import com.example.wardround.data.local.entity.label
import com.example.wardround.data.local.entity.textColor
import com.example.wardround.ui.components.AudioPlayerBar
import com.example.wardround.ui.components.SwipeToDismissCard
import com.example.wardround.ui.theme.Primary
import com.example.wardround.ui.theme.Surface
import com.example.wardround.ui.theme.TextHint
import com.example.wardround.ui.theme.TextPrimary
import com.example.wardround.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientTimelineScreen(
    patientId: Long,
    onRecordClick: (Long) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: PatientTimelineViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var patientInfoExpanded by remember { mutableStateOf(true) }
    var recordToDelete by remember { mutableStateOf<Long?>(null) }

    // 保存/删除反馈
    LaunchedEffect(uiState.saveMessage) {
        uiState.saveMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSaveMessage()
        }
    }

    // 删除确认弹窗
    recordToDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            title = { Text("确认删除") },
            text = { Text("删除后无法恢复，确定要删除这条病程记录吗？") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMedicalRecord(id)
                    recordToDelete = null
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { recordToDelete = null }) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.patientName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.bedNumber.isNotBlank()) {
                            Text(
                                text = "${uiState.bedNumber}床 · ${uiState.diseaseType.displayName}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleEditPatient() }) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "编辑患者信息",
                            tint = if (uiState.isEditingPatient) Primary else TextSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (uiState.audioTotalTime != "00:00") {
                AudioPlayerBar(
                    isPlaying = uiState.isAudioPlaying,
                    progress = uiState.audioProgress,
                    currentTime = uiState.audioCurrentTime,
                    totalTime = uiState.audioTotalTime,
                    onPlayPause = { viewModel.toggleAudioPlayback() },
                    onSeek = { viewModel.seekAudio(it) }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 患者基本信息卡片（可折叠）
            PatientInfoCard(
                uiState = uiState,
                expanded = patientInfoExpanded,
                onToggleExpand = { patientInfoExpanded = !patientInfoExpanded },
                onUpdateName = { viewModel.updatePatientName(it) },
                onUpdateGender = { viewModel.updateGender(it) },
                onUpdateBirthDate = { viewModel.updateBirthDate(it) },
                onUpdateMedicalRecordNumber = { viewModel.updateMedicalRecordNumber(it) },
                onUpdateAdmissionDiagnosis = { viewModel.updateAdmissionDiagnosis(it) },
                onUpdateDiseaseType = { viewModel.updateDiseaseType(it) },
                onUpdateBedNumber = { viewModel.updateBedNumber(it) },
                onUpdateAttendingPhysician = { viewModel.updateAttendingPhysician(it) },
                onUpdateAdmissionCondition = { viewModel.updateAdmissionCondition(it) },
                onUpdateMedicalRecordFilePath = { path, name ->
                    viewModel.updateMedicalRecordFilePath(path, name)
                },
                onSave = { viewModel.savePatient() },
                onCancel = { viewModel.toggleEditPatient() }
            )

            // 病程记录标题
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "病程记录",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = "${uiState.records.size}条记录",
                    fontSize = 13.sp,
                    color = TextHint
                )
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Primary)
                }
            } else if (uiState.records.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "暂无病程记录",
                            fontSize = 16.sp,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "查房录音后会自动生成病程记录",
                            fontSize = 13.sp,
                            color = TextHint
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.records, key = { it.id }) { record ->
                        SwipeToDismissCard(
                            onDelete = { recordToDelete = record.id },
                            cornerRadius = 12.dp
                        ) {
                            RecordTimelineCard(
                                record = record,
                                onClick = { onRecordClick(record.id) },
                                onPlayClick = { viewModel.playAudioForRecord(record) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PatientInfoCard(
    uiState: PatientTimelineUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onUpdateName: (String) -> Unit,
    onUpdateGender: (String) -> Unit,
    onUpdateBirthDate: (String) -> Unit,
    onUpdateMedicalRecordNumber: (String) -> Unit,
    onUpdateAdmissionDiagnosis: (String) -> Unit,
    onUpdateDiseaseType: (DiseaseType) -> Unit,
    onUpdateBedNumber: (String) -> Unit,
    onUpdateAttendingPhysician: (String) -> Unit,
    onUpdateAdmissionCondition: (String) -> Unit,
    onUpdateMedicalRecordFilePath: (String, String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            // 折叠标题栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "患者信息",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp
                    else Icons.Filled.KeyboardArrowDown,
                    contentDescription = "展开/收起",
                    tint = TextSecondary
                )
            }

            // 展开内容
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                if (uiState.isEditingPatient) {
                    // 编辑模式
                    PatientInfoEditForm(
                        uiState = uiState,
                        onUpdateName = onUpdateName,
                        onUpdateGender = onUpdateGender,
                        onUpdateBirthDate = onUpdateBirthDate,
                        onUpdateMedicalRecordNumber = onUpdateMedicalRecordNumber,
                        onUpdateAdmissionDiagnosis = onUpdateAdmissionDiagnosis,
                        onUpdateDiseaseType = onUpdateDiseaseType,
                        onUpdateBedNumber = onUpdateBedNumber,
                        onUpdateAttendingPhysician = onUpdateAttendingPhysician,
                        onUpdateAdmissionCondition = onUpdateAdmissionCondition,
                        onUpdateMedicalRecordFilePath = onUpdateMedicalRecordFilePath,
                        onSave = onSave,
                        onCancel = onCancel
                    )
                } else {
                    // 查看模式
                    PatientInfoViewMode(uiState = uiState)
                }
            }
        }
    }
}

@Composable
private fun PatientInfoViewMode(uiState: PatientTimelineUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
    ) {
        InfoRow("姓名", uiState.patientName)
        InfoRow("性别", uiState.gender.ifBlank { "未填写" })
        InfoRow("出生日期", uiState.birthDate.ifBlank { "未填写" })
        InfoRow("病历号", uiState.medicalRecordNumber.ifBlank { "未填写" })
        InfoRow("入院诊断", uiState.admissionDiagnosis.ifBlank { "未填写" })
        InfoRow("疾病类型", uiState.diseaseType.displayName)
        InfoRow("床号", uiState.bedNumber.ifBlank { "未填写" })
        InfoRow("负责医师", uiState.attendingPhysician.ifBlank { "未填写" })
        InfoRow("入院病情", uiState.admissionCondition.ifBlank { "未填写" })
        if (uiState.medicalRecordFileName.isNotBlank()) {
            InfoRow("病历文件", uiState.medicalRecordFileName)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = TextHint,
            modifier = Modifier.width(72.dp)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PatientInfoEditForm(
    uiState: PatientTimelineUiState,
    onUpdateName: (String) -> Unit,
    onUpdateGender: (String) -> Unit,
    onUpdateBirthDate: (String) -> Unit,
    onUpdateMedicalRecordNumber: (String) -> Unit,
    onUpdateAdmissionDiagnosis: (String) -> Unit,
    onUpdateDiseaseType: (DiseaseType) -> Unit,
    onUpdateBedNumber: (String) -> Unit,
    onUpdateAttendingPhysician: (String) -> Unit,
    onUpdateAdmissionCondition: (String) -> Unit,
    onUpdateMedicalRecordFilePath: (String, String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var diseaseTypeExpanded by remember { mutableStateOf(false) }
    var genderExpanded by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val fileName = it.lastPathSegment ?: "病历文件"
            onUpdateMedicalRecordFilePath(it.toString(), fileName)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // 姓名 *
        OutlinedTextField(
            value = uiState.patientName,
            onValueChange = onUpdateName,
            label = { Text("姓名 *") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))

        // 性别 + 出生日期
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = genderExpanded,
                onExpandedChange = { genderExpanded = it },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = uiState.gender,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("性别") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
                    modifier = Modifier.menuAnchor(),
                    singleLine = true
                )
                ExposedDropdownMenu(
                    expanded = genderExpanded,
                    onDismissRequest = { genderExpanded = false }
                ) {
                    listOf("男", "女").forEach { g ->
                        DropdownMenuItem(
                            text = { Text(g) },
                            onClick = {
                                onUpdateGender(g)
                                genderExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = uiState.birthDate,
                onValueChange = onUpdateBirthDate,
                label = { Text("出生日期") },
                placeholder = { Text("yyyy-MM-dd") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
        Spacer(Modifier.height(8.dp))

        // 病历号 + 床号
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.medicalRecordNumber,
                onValueChange = onUpdateMedicalRecordNumber,
                label = { Text("病历号") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = uiState.bedNumber,
                onValueChange = onUpdateBedNumber,
                label = { Text("床号") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
        Spacer(Modifier.height(8.dp))

        // 疾病类型
        ExposedDropdownMenuBox(
            expanded = diseaseTypeExpanded,
            onExpandedChange = { diseaseTypeExpanded = it }
        ) {
            OutlinedTextField(
                value = uiState.diseaseType.displayName,
                onValueChange = {},
                readOnly = true,
                label = { Text("疾病类型 *") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = diseaseTypeExpanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor(),
                singleLine = true
            )
            ExposedDropdownMenu(
                expanded = diseaseTypeExpanded,
                onDismissRequest = { diseaseTypeExpanded = false }
            ) {
                DiseaseType.entries.forEach { type ->
                    DropdownMenuItem(
                        text = { Text(type.displayName) },
                        onClick = {
                            onUpdateDiseaseType(type)
                            diseaseTypeExpanded = false
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // 入院诊断
        OutlinedTextField(
            value = uiState.admissionDiagnosis,
            onValueChange = onUpdateAdmissionDiagnosis,
            label = { Text("入院诊断") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))

        // 负责医师
        OutlinedTextField(
            value = uiState.attendingPhysician,
            onValueChange = onUpdateAttendingPhysician,
            label = { Text("负责医师") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))

        // 入院病情
        OutlinedTextField(
            value = uiState.admissionCondition,
            onValueChange = onUpdateAdmissionCondition,
            label = { Text("入院病情") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )
        Spacer(Modifier.height(8.dp))

        // 上传病历文件
        OutlinedButton(
            onClick = { filePicker.launch("*/*") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (uiState.medicalRecordFileName.isNotBlank())
                    "已选: ${uiState.medicalRecordFileName}" else "上传病历文件",
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(12.dp))

        // 保存 / 取消
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("取消")
            }
            Button(
                onClick = onSave,
                modifier = Modifier.weight(1f),
                enabled = uiState.patientName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("保存")
            }
        }
    }
}

@Composable
private fun RecordTimelineCard(
    record: MedicalRecordEntity,
    onClick: () -> Unit,
    onPlayClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = record.date,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(status = record.status)
                }
                Spacer(Modifier.height(4.dp))
                val summary = record.generalCondition.ifBlank {
                    record.chiefComplaintChange.ifBlank {
                        record.rawAiOutput.take(60)
                    }
                }
                Text(
                    text = summary.take(60) + if (summary.length > 60) "..." else "",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = onPlayClick) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "播放录音",
                    tint = Primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(status: RecordStatus) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = status.bgColor
    ) {
        Text(
            text = status.label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = status.textColor
        )
    }
}