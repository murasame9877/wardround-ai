package com.example.wardround.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wardround.data.local.entity.TranscriptSegmentEntity
import com.example.wardround.ui.components.SwipeToDismissCard
import com.example.wardround.ui.theme.*
import com.example.wardround.util.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onPatientClick: (Long) -> Unit,
    onRoundClick: (Long) -> Unit,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var roundToDelete by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "按日期浏览",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface
                )
            )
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
        } else if (uiState.dates.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = TextHint
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "暂无查房记录",
                        fontSize = 16.sp,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(uiState.dates, key = { it }) { date ->
                    DateCard(
                        date = date,
                        isSelected = uiState.selectedDate == date,
                        totalCount = if (uiState.selectedDate == date) {
                            uiState.patientGroups.size + uiState.unmatchedSegments.size
                        } else null,
                        patientGroups = if (uiState.selectedDate == date) {
                            uiState.patientGroups
                        } else {
                            emptyList()
                        },
                        unmatchedSegments = if (uiState.selectedDate == date) {
                            uiState.unmatchedSegments
                        } else {
                            emptyList()
                        },
                        onDateClick = { viewModel.selectDate(date) },
                        onPatientClick = onPatientClick,
                        onRoundClick = onRoundClick,
                        onDeleteRound = { roundToDelete = it }
                    )
                }
            }
        }
    }

    // 删除确认弹窗
    roundToDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { roundToDelete = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = SoftRed) },
            title = { Text("确认删除", fontWeight = FontWeight.Bold) },
            text = { Text("确定要删除这条查房记录吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteRound(id)
                        roundToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = SoftRed)
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { roundToDelete = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun DateCard(
    date: String,
    isSelected: Boolean,
    totalCount: Int?,
    patientGroups: List<PatientDayGroup>,
    unmatchedSegments: List<TranscriptSegmentEntity>,
    onDateClick: () -> Unit,
    onPatientClick: (Long) -> Unit,
    onRoundClick: (Long) -> Unit,
    onDeleteRound: (Long) -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Primary.copy(alpha = 0.05f) else Surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            // Date header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDateClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = date,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (totalCount != null) {
                        Text(
                            text = "${totalCount}位患者",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Icon(
                        imageVector = if (isSelected) {
                            Icons.Default.KeyboardArrowUp
                        } else {
                            Icons.Default.KeyboardArrowDown
                        },
                        contentDescription = if (isSelected) "收起" else "展开",
                        tint = TextHint
                    )
                }
            }

            // Expanded patient list
            AnimatedVisibility(
                visible = isSelected,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    HorizontalDivider(
                        color = SurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    if (patientGroups.isEmpty() && unmatchedSegments.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("该日期暂无记录", fontSize = 13.sp, color = TextHint)
                        }
                    } else {
                        // 已匹配患者的记录
                        patientGroups.forEach { group ->
                            group.roundRecordIds.forEach { roundId ->
                                SwipeToDismissCard(
                                    onDelete = { onDeleteRound(roundId) },
                                    cornerRadius = 0.dp
                                ) {
                                    PatientDayGroupItem(
                                        group = group,
                                        onClick = { onPatientClick(group.patient.id) }
                                    )
                                }
                            }
                        }
                        // 未匹配的片段
                        unmatchedSegments.forEach { segment ->
                            SwipeToDismissCard(
                                onDelete = { onDeleteRound(segment.roundRecordId) },
                                cornerRadius = 0.dp
                            ) {
                                UnmatchedSegmentItem(
                                    segment = segment,
                                    onClick = { onRoundClick(segment.roundRecordId) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun PatientDayGroupItem(
    group: PatientDayGroup,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(18.dp),
            color = when (group.patient.diseaseType) {
                com.example.wardround.data.local.entity.DiseaseType.UNKNOWN -> TextHint.copy(alpha = 0.16f)
                com.example.wardround.data.local.entity.DiseaseType.CEREBRAL_INFARCTION -> Primary.copy(alpha = 0.12f)
                com.example.wardround.data.local.entity.DiseaseType.JOINT_REPLACEMENT -> Secondary.copy(alpha = 0.12f)
                com.example.wardround.data.local.entity.DiseaseType.SPINAL_CORD_INJURY -> Warning.copy(alpha = 0.12f)
            }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = group.patient.name.take(1),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = when (group.patient.diseaseType) {
                        com.example.wardround.data.local.entity.DiseaseType.UNKNOWN -> TextHint
                        com.example.wardround.data.local.entity.DiseaseType.CEREBRAL_INFARCTION -> Primary
                        com.example.wardround.data.local.entity.DiseaseType.JOINT_REPLACEMENT -> Secondary
                        com.example.wardround.data.local.entity.DiseaseType.SPINAL_CORD_INJURY -> Warning
                    }
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.patient.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Spacer(Modifier.height(2.dp))
            Row {
                if (group.patient.bedNumber.isNotBlank()) {
                    Text(
                        text = "${group.patient.bedNumber}床",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = group.patient.diseaseType.displayName,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${group.segments.size}段 · ${formatDuration(group.totalDuration)}",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        if (group.hasConflict) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Danger.copy(alpha = 0.1f)
            ) {
                Text(
                    text = "冲突",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Danger,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun UnmatchedSegmentItem(
    segment: TranscriptSegmentEntity,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(18.dp),
            color = TextSecondary.copy(alpha = 0.12f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "?",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "未匹配患者",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "时长 ${formatDuration((segment.endTimeSeconds - segment.beginTimeSeconds).toInt())} · 点击查看详情",
                fontSize = 12.sp,
                color = TextSecondary
            )
        }

        if (segment.tensionLevel == com.example.wardround.data.local.entity.TensionLevel.SUSPECTED ||
            segment.tensionLevel == com.example.wardround.data.local.entity.TensionLevel.SEVERE
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Danger.copy(alpha = 0.1f)
            ) {
                Text(
                    text = "冲突",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Danger,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}