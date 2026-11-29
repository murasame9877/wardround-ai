package com.example.wardround.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wardround.data.local.entity.DiseaseType
import com.example.wardround.data.local.entity.PatientEntity
import com.example.wardround.ui.components.SwipeToDismissCard
import com.example.wardround.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onStartRecording: () -> Unit,
    onPatientClick: (Long) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var patientToDelete by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(uiState.navigateToPatientId) {
        uiState.navigateToPatientId?.let { patientId ->
            viewModel.consumePatientNavigation()
            onPatientClick(patientId)
        }
    }

    patientToDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { patientToDelete = null },
            title = { Text("确认删除") },
            text = { Text("删除该患者后，其关联的病程记录也将不再显示。确定删除吗？") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePatient(id)
                    patientToDelete = null
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { patientToDelete = null }) { Text("取消") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            // 底部开始查房大按钮
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Button(
                    onClick = onStartRecording,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Teal500
                    )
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
            // 语音助手入口
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "查房助手",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "点击麦克风，问一句患者病情",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { viewModel.startVoiceQuery() },
                        enabled = !uiState.isVoiceQuerying
                    ) {
                        if (uiState.isVoiceQuerying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.RecordVoiceOver,
                                contentDescription = "语音查病历"
                            )
                        }
                    }
                }
            }

            uiState.voiceStatus?.let { status ->
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = status,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 今日摘要卡片
            item {
                TodaySummaryCard(
                    patientCount = uiState.patients.size,
                    headsetConnected = uiState.headsetState.isSppConnected,
                    onConnectHeadset = { viewModel.connectHeadset() }
                )
            }

            // 患者列表标题
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "患者列表",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = { viewModel.showAddPatientDialog() }) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("添加", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // 加载状态
            if (uiState.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Teal500)
                    }
                }
            }
            // 空状态
            else if (uiState.patients.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            color = Teal50
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.PersonAdd,
                                    contentDescription = null,
                                    tint = Teal500,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "暂无患者",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "添加患者后即可开始查房",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextHint
                        )
                    }
                }
            }
            // 患者列表
            else {
                items(uiState.patients, key = { it.id }) { patient ->
                    SwipeToDismissCard(
                        onDelete = { patientToDelete = patient.id }
                    ) {
                        EnhancedPatientCard(patient = patient, onClick = { onPatientClick(patient.id) })
                    }
                }
            }
        }
    }

    // 添加患者对话框
    if (uiState.showAddPatientDialog) {
        AddPatientDialog(
            onDismiss = { viewModel.dismissAddPatientDialog() },
            onConfirm = { name, gender, birthDate, medicalRecordNumber, admissionDiagnosis,
                          diseaseType, bedNumber, attendingPhysician, admissionCondition, filePath ->
                if (name.isNotBlank()) {
                    viewModel.addPatient(
                        name, gender, birthDate, medicalRecordNumber,
                        admissionDiagnosis, diseaseType, bedNumber,
                        attendingPhysician, admissionCondition, filePath
                    )
                }
            },
            success = uiState.addPatientSuccess,
            onSuccessDismiss = { viewModel.dismissAddPatientDialog() }
        )
    }
}

// ========== 今日摘要卡片 ==========
@Composable
private fun TodaySummaryCard(
    patientCount: Int,
    headsetConnected: Boolean,
    onConnectHeadset: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Teal700)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                "今日查房",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "准备开始新一天的查房工作",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 患者数
                StatItem(label = "在院患者", value = "$patientCount")

                // 耳机状态
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (headsetConnected) SoftGreen else Color.White.copy(alpha = 0.4f))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (headsetConnected) "已连接" else "未连接",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    if (!headsetConnected) {
                        TextButton(
                            onClick = onConnectHeadset,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                "连接耳机",
                                style = MaterialTheme.typography.labelSmall,
                                color = RecTeal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f)
        )
    }
}

// ========== 新增患者对话框（分步） ==========
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPatientDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, DiseaseType, String, String, String, String) -> Unit,
    success: Boolean,
    onSuccessDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) } // 0=基本信息, 1=医疗信息
    var name by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("") }
    var medicalRecordNumber by remember { mutableStateOf("") }
    var admissionDiagnosis by remember { mutableStateOf("") }
    var selectedDiseaseType by remember { mutableStateOf(DiseaseType.UNKNOWN) }
    var bedNumber by remember { mutableStateOf("") }
    var attendingPhysician by remember { mutableStateOf("") }
    var admissionCondition by remember { mutableStateOf("") }
    var selectedFilePath by remember { mutableStateOf("") }
    var selectedFileName by remember { mutableStateOf("") }
    var diseaseTypeExpanded by remember { mutableStateOf(false) }
    var genderExpanded by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedFileName = it.lastPathSegment ?: "病历文件"
            selectedFilePath = uri.toString()
        }
    }

    Dialog(
        onDismissRequest = if (success) onSuccessDismiss else onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        if (success) {
            AlertDialog(
                onDismissRequest = onSuccessDismiss,
                title = { Text("添加成功", fontWeight = FontWeight.Bold) },
                text = { Text("新患者已成功添加到列表。") },
                confirmButton = {
                    TextButton(onClick = onSuccessDismiss) { Text("确定") }
                }
            )
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    // 步骤指示器
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StepIndicator(step = 0, currentStep = step, label = "基本信息")
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(2.dp)
                                .background(
                                    if (step > 0) Teal500 else MaterialTheme.colorScheme.outline
                                )
                        )
                        StepIndicator(step = 1, currentStep = step, label = "医疗信息")
                    }

                    Spacer(Modifier.height(20.dp))

                    if (step == 0) {
                        // 基本信息
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("患者姓名 *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(10.dp))

                        ExposedDropdownMenuBox(
                            expanded = genderExpanded,
                            onExpandedChange = { genderExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = gender,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("性别") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = genderExpanded,
                                onDismissRequest = { genderExpanded = false }
                            ) {
                                listOf("男", "女").forEach { g ->
                                    DropdownMenuItem(
                                        text = { Text(g) },
                                        onClick = { gender = g; genderExpanded = false }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = birthDate,
                            onValueChange = { birthDate = it },
                            label = { Text("出生日期 (如 1990-01-15)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = medicalRecordNumber,
                            onValueChange = { medicalRecordNumber = it },
                            label = { Text("病历号") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else {
                        // 医疗信息
                        OutlinedTextField(
                            value = admissionDiagnosis,
                            onValueChange = { admissionDiagnosis = it },
                            label = { Text("入院诊断 *") },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(10.dp))

                        ExposedDropdownMenuBox(
                            expanded = diseaseTypeExpanded,
                            onExpandedChange = { diseaseTypeExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedDiseaseType.displayName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("疾病类型 *") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = diseaseTypeExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = diseaseTypeExpanded,
                                onDismissRequest = { diseaseTypeExpanded = false }
                            ) {
                                DiseaseType.entries.forEach { type ->
                                    DropdownMenuItem(
                                        text = { Text(type.displayName) },
                                        onClick = { selectedDiseaseType = type; diseaseTypeExpanded = false }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = bedNumber,
                            onValueChange = { bedNumber = it },
                            label = { Text("床号") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = attendingPhysician,
                            onValueChange = { attendingPhysician = it },
                            label = { Text("负责主治医师") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = admissionCondition,
                            onValueChange = { admissionCondition = it },
                            label = { Text("入院病情") },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(10.dp))

                        // 病历上传
                        OutlinedButton(
                            onClick = { filePicker.launch("application/*") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (selectedFileName.isNotEmpty()) selectedFileName else "上传病历文件（可选）")
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // 底部按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = onDismiss) { Text("取消") }
                        Row {
                            if (step > 0) {
                                OutlinedButton(onClick = { step = 0 }) {
                                    Text("上一步")
                                }
                                Spacer(Modifier.width(8.dp))
                            }
                            if (step == 0) {
                                Button(
                                    onClick = { step = 1 },
                                    enabled = name.isNotBlank()
                                ) {
                                    Text("下一步")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        onConfirm(
                                            name, gender, birthDate, medicalRecordNumber,
                                            admissionDiagnosis, selectedDiseaseType,
                                            bedNumber, attendingPhysician, admissionCondition,
                                            selectedFilePath
                                        )
                                    },
                                    enabled = name.isNotBlank()
                                ) {
                                    Text("添加")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepIndicator(step: Int, currentStep: Int, label: String) {
    val isActive = step <= currentStep
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            modifier = Modifier.size(28.dp),
            shape = CircleShape,
            color = if (isActive) Teal500 else MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    "${step + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) Teal500 else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ========== 增强版患者卡片 ==========
@Composable
private fun EnhancedPatientCard(
    patient: PatientEntity,
    onClick: () -> Unit
) {
    val diseaseColor = when (patient.diseaseType) {
        DiseaseType.UNKNOWN -> WarmGray500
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 头像
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = diseaseColor.copy(alpha = 0.12f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        patient.name.take(1),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = diseaseColor
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        patient.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = diseaseColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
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
                        Text(
                            "${patient.bedNumber}床",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(
                        patient.gender.ifBlank { "未填" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (patient.birthDate.isNotBlank()) {
                        Spacer(Modifier.width(12.dp))
                        Text(
                            patient.birthDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}