package com.example.wardround.ui.conflict

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wardround.data.local.entity.ConflictStatus
import com.example.wardround.data.local.entity.TensionLevel
import com.example.wardround.data.local.entity.color
import com.example.wardround.data.local.entity.label
import com.example.wardround.ui.components.AudioPlayerBar
import com.example.wardround.ui.components.TensionIndicator
import com.example.wardround.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConflictDetailScreen(
    eventId: Long,
    onNavigateBack: () -> Unit,
    viewModel: ConflictDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(eventId) {
        viewModel.loadEvent(eventId)
    }

    LaunchedEffect(Unit) {
        viewModel.statusMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "冲突详情",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            AudioPlayerBar(
                isPlaying = uiState.isAudioPlaying,
                currentTime = uiState.audioCurrentTime,
                totalTime = uiState.audioTotalTime,
                progress = uiState.audioProgress,
                onPlayPause = { viewModel.togglePlayPause() },
                onSeek = { viewModel.seekTo(it) },
                modifier = Modifier
                    .background(Surface)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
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
        } else {
            val event = uiState.event
            if (event == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("事件未找到", fontSize = 16.sp, color = TextSecondary)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Warning banner with play button
                    WarningBanner(
                        patientName = uiState.patientName,
                        onPlayClick = { viewModel.togglePlayPause() }
                    )

                    // Tension score large display
                    TensionScoreSection(
                        tensionScore = event.tensionScore,
                        tensionLevel = event.tensionLevel
                    )

                    // Conflict status badge
                    ConflictStatusBadge(conflictStatus = event.conflictStatus)

                    Spacer(Modifier.height(16.dp))

                    // Six metric cards in 2-column grid
                    Text(
                        text = "冲突指标",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(8.dp))

                    // Row 1: Volume + Keywords
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            title = "音量",
                            value = "${(event.volumeScore * 100).toInt()}分",
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            title = "关键词",
                            value = event.keywordsHit.ifEmpty { "无" },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Row 2: Speed + Interruption
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            title = "语速突升",
                            value = "${(event.speedScore * 100).toInt()}分",
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            title = "话语打断",
                            value = "${(event.interruptionScore * 100).toInt()}分",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Row 3: Emotion + Acoustic
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            title = "情感标签",
                            value = if (event.emotionLabel.isNotEmpty()) {
                                "${event.emotionLabel} ${(event.emotionConfidence * 100).toInt()}%"
                            } else {
                                "无"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            title = "声学事件",
                            value = if (event.acousticEvent.isNotEmpty()) {
                                "${event.acousticEvent} ${(event.acousticConfidence * 100).toInt()}%"
                            } else {
                                "无"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Full transcript
                    val segment = uiState.segment
                    if (segment != null && segment.fullTranscript.isNotEmpty()) {
                        Text(
                            text = "完整转写",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
                        ) {
                            Text(
                                text = segment.fullTranscript,
                                fontSize = 14.sp,
                                color = TextPrimary,
                                lineHeight = 22.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                    }

                    // Action buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val isIgnored = event.conflictStatus == ConflictStatus.IGNORED
                        val isConfirmed = event.conflictStatus == ConflictStatus.CONFIRMED

                        OutlinedButton(
                            onClick = { viewModel.ignoreConflict() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (isIgnored) Success else TextSecondary
                            ),
                            enabled = !isIgnored
                        ) {
                            if (isIgnored) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("已忽略", fontSize = 14.sp)
                            } else {
                                Text("误报忽略", fontSize = 14.sp)
                            }
                        }
                        Button(
                            onClick = { viewModel.confirmConflict() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isConfirmed) Success else Danger,
                                contentColor = OnPrimary
                            ),
                            enabled = !isConfirmed && !isIgnored
                        ) {
                            if (isConfirmed) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("已确认", fontSize = 14.sp)
                            } else {
                                Text("确认归档", fontSize = 14.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(80.dp)) // Space for audio player
                }
            }
        }
    }
}

@Composable
private fun WarningBanner(
    patientName: String,
    onPlayClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(12.dp),
        color = Danger.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (patientName.isNotEmpty()) {
                        "检测到 $patientName 存在潜在冲突"
                    } else {
                        "检测到潜在冲突"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Danger
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "请回听片段并确认是否归档",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.width(12.dp))
            FilledIconButton(
                onClick = onPlayClick,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Danger,
                    contentColor = OnPrimary
                )
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = "播放片段",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun TensionScoreSection(
    tensionScore: Int,
    tensionLevel: TensionLevel
) {
    val tensionColor = tensionLevel.color
    val tensionLabel = tensionLevel.label

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${tensionScore}分",
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            color = tensionColor,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tensionLabel,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = tensionColor
        )
        Spacer(Modifier.height(12.dp))
        TensionIndicator(
            tensionScore = tensionScore,
            tensionLevel = tensionLevel,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ConflictStatusBadge(conflictStatus: ConflictStatus) {
    val (bgColor, textColor, label) = when (conflictStatus) {
        ConflictStatus.SUSPECTED -> Triple(
            TensionSuspected.copy(alpha = 0.12f),
            TensionSuspected,
            "疑似冲突"
        )
        ConflictStatus.CONFIRMED -> Triple(
            Danger.copy(alpha = 0.12f),
            Danger,
            "已确认冲突"
        )
        ConflictStatus.IGNORED -> Triple(
            SurfaceVariant,
            TextSecondary,
            "已忽略"
        )
    }

    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = bgColor
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                color = TextSecondary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}