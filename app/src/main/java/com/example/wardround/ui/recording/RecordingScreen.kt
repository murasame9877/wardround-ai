package com.example.wardround.ui.recording

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.wardround.data.local.entity.TensionLevel
import com.example.wardround.sdk.HeadsetState
import com.example.wardround.ui.theme.*

@Composable
fun RecordingScreen(
    onRecordingEnded: (Long) -> Unit,
    onNavigateBack: () -> Unit
) {
    val viewModel: RecordingViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // 录音结束后跳转
    LaunchedEffect(uiState.isRecordingEnded, uiState.roundRecordId) {
        if (uiState.isRecordingEnded && uiState.roundRecordId > 0) {
            onRecordingEnded(uiState.roundRecordId)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (uiState.isRecording) {
            RecordingActiveContent(
                durationSeconds = uiState.durationSeconds,
                segmentCount = uiState.segmentCount,
                transcriptLines = uiState.transcriptLines,
                partialText = uiState.partialText,
                tensionLevel = uiState.tensionLevel,
                tensionScore = uiState.tensionScore,
                asrStatus = uiState.asrStatus,
                onStopRecording = { viewModel.stopRecording() },
                onBack = onNavigateBack
            )
        } else {
            RecordingIdleContent(
                headsetState = uiState.headsetState,
                isHeadsetReady = uiState.isHeadsetReady,
                onStartRecording = { viewModel.startRecording() },
                onConnectHeadset = { viewModel.connectHeadset() },
                onBack = onNavigateBack
            )
        }
    }
}

// ========== 空闲状态：干净居中布局 ==========
@Composable
private fun RecordingIdleContent(
    headsetState: HeadsetState,
    isHeadsetReady: Boolean,
    onStartRecording: () -> Unit,
    onConnectHeadset: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 顶栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, "返回")
            }
            Text("查房录音", style = MaterialTheme.typography.titleLarge)
        }

        // 耳机状态卡片
        HeadsetConnectionCard(
            headsetState = headsetState,
            isHeadsetReady = isHeadsetReady,
            onConnect = onConnectHeadset,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )

        Spacer(modifier = Modifier.weight(1f))

        // 中央麦克风区域
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // 脉冲动画圆环
                PulseCircle(isActive = isHeadsetReady)
                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    if (isHeadsetReady) "准备就绪" else "等待耳机连接",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (isHeadsetReady) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    if (isHeadsetReady) "点击下方按钮开始查房"
                    else "请先连接 iFLYBUDS 耳机",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 开始按钮
        Button(
            onClick = onStartRecording,
            enabled = isHeadsetReady,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("开始查房", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(modifier = Modifier.height(40.dp))
    }
}

// ========== 录音激活状态：深色沉浸模式 ==========
@Composable
private fun RecordingActiveContent(
    durationSeconds: Int,
    segmentCount: Int,
    transcriptLines: List<String>,
    partialText: String,
    tensionLevel: TensionLevel,
    tensionScore: Int,
    asrStatus: String,
    onStopRecording: () -> Unit,
    onBack: () -> Unit
) {
    val listState = rememberLazyListState()

    // 自动滚动到底部
    LaunchedEffect(transcriptLines.size, partialText) {
        if (transcriptLines.isNotEmpty() || partialText.isNotEmpty()) {
            listState.animateScrollToItem(maxOf(0, transcriptLines.size))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RecDarkBg)
            .systemBarsPadding()
    ) {
        // 顶部状态栏
        RecordingTopBar(
            durationSeconds = durationSeconds,
            segmentCount = segmentCount,
            tensionLevel = tensionLevel,
            tensionScore = tensionScore,
            asrStatus = asrStatus,
            onBack = onBack
        )

        // 波形动画
        AudioWaveform(
            isRecording = true,
            tensionLevel = tensionLevel,
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .padding(horizontal = 20.dp)
        )

        // 分隔线
        Divider(
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )

        // 转写区域
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            // 已完成的转写
            items(transcriptLines.size) { index ->
                TranscriptBubble(
                    text = transcriptLines[index],
                    isAlternate = index % 2 == 1,
                    isFinal = true
                )
            }

            // 实时部分转写
            if (partialText.isNotBlank()) {
                item {
                    TranscriptBubble(
                        text = partialText,
                        isAlternate = transcriptLines.size % 2 == 1,
                        isFinal = false
                    )
                }
            }

            // 空状态提示
            if (transcriptLines.isEmpty() && partialText.isBlank()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "正在聆听…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.4f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "开始说话，语音将实时转写",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.25f)
                            )
                        }
                    }
                }
            }
        }

        // 底部控制栏
        RecordingBottomControls(
            isRecording = true,
            onStop = onStopRecording,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

// ========== 顶部状态栏 ==========
@Composable
private fun RecordingTopBar(
    durationSeconds: Int,
    segmentCount: Int,
    tensionLevel: TensionLevel,
    tensionScore: Int,
    asrStatus: String,
    onBack: () -> Unit
) {
    val minutes = durationSeconds / 60
    val seconds = durationSeconds % 60
    val tensionColor = when (tensionLevel) {
        TensionLevel.NORMAL -> RecNormal
        TensionLevel.ATTENTION -> RecWarning
        TensionLevel.SUSPECTED -> RecWarning
        TensionLevel.SEVERE -> RecDanger
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, "返回", tint = Color.White.copy(alpha = 0.7f))
        }

        // 录音指示灯
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(RecDanger)
        )
        Spacer(modifier = Modifier.width(8.dp))

        // 计时器
        Text(
            text = "%02d:%02d".format(minutes, seconds),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.weight(1f))

        // 分段计数
        Surface(
            color = RecDarkCard,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "第${segmentCount + 1}段",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // 张力指示
        Surface(
            color = tensionColor.copy(alpha = 0.15f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(tensionColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$tensionScore",
                    style = MaterialTheme.typography.labelMedium,
                    color = tensionColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ========== 音频波形动画 ==========
@Composable
private fun AudioWaveform(
    isRecording: Boolean,
    tensionLevel: TensionLevel,
    modifier: Modifier = Modifier
) {
    val barColor = when (tensionLevel) {
        TensionLevel.NORMAL -> RecTeal
        TensionLevel.ATTENTION -> RecWarning
        TensionLevel.SUSPECTED -> RecWarning
        TensionLevel.SEVERE -> RecDanger
    }

    val barCount = 24
    // 每个 bar 有独立的动画偏移
    val animations = remember { List(barCount) { generateRandomAnimSpec() } }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        animations.forEachIndexed { index, spec ->
            val infiniteTransition = rememberInfiniteTransition(label = "wave_$index")
            val height by infiniteTransition.animateFloat(
                initialValue = 0.15f,
                targetValue = spec.targetFraction,
                animationSpec = infiniteRepeatable(
                    animation = tween(spec.durationMs, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_$index"
            )

            val barHeight = with(LocalDensity.current) { (80.dp * if (isRecording) height else 0.1f) }

            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(barHeight.coerceAtLeast(4.dp))
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (isRecording) barColor.copy(alpha = 0.4f + height * 0.6f)
                        else Color.White.copy(alpha = 0.1f)
                    )
            )
        }
    }
}

private data class AnimSpec(val durationMs: Int, val targetFraction: Float)

private fun generateRandomAnimSpec(): AnimSpec {
    val durations = listOf(400, 500, 600, 700, 800, 900)
    val fractions = listOf(0.4f, 0.5f, 0.6f, 0.7f, 0.8f, 0.9f, 1.0f)
    return AnimSpec(
        durationMs = durations.random(),
        targetFraction = fractions.random()
    )
}

// ========== 转写气泡 ==========
@Composable
private fun TranscriptBubble(
    text: String,
    isAlternate: Boolean,
    isFinal: Boolean
) {
    val bubbleColor = if (isAlternate) RecDarkCard else RecTealDim.copy(alpha = 0.3f)
    val textColor = Color.White.copy(alpha = if (isFinal) 0.9f else 0.5f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isAlternate) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isAlternate) 16.dp else 4.dp,
                bottomEnd = if (isAlternate) 4.dp else 16.dp
            ),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = text,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = textColor,
                lineHeight = 20.sp
            )
        }
    }
}

// ========== 底部控制栏 ==========
@Composable
private fun RecordingBottomControls(
    isRecording: Boolean,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 停止按钮
        FloatingActionButton(
            onClick = onStop,
            containerColor = RecDanger,
            contentColor = Color.White,
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(8.dp)
        ) {
            Icon(
                Icons.Outlined.Stop,
                contentDescription = "停止录音",
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

// ========== 脉冲动画圆环 ==========
@Composable
private fun PulseCircle(isActive: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = if (isActive) 0.3f else 0.1f,
        targetValue = if (isActive) 0.05f else 0.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(contentAlignment = Alignment.Center) {
        // 外圈脉冲
        Box(
            modifier = Modifier
                .size(96.dp)
                .scale(if (isActive) scale else 1f)
                .clip(CircleShape)
                .background(
                    if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = alpha)
                    else Color.Transparent
                )
        )
        // 内圈
        Surface(
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
            color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            else MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = if (isActive) 0.dp else 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = if (isActive) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

// ========== 耳机连接卡片 ==========
@Composable
private fun HeadsetConnectionCard(
    headsetState: HeadsetState,
    isHeadsetReady: Boolean,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = { if (!isHeadsetReady) onConnect() },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isHeadsetReady)
                SoftGreenLight else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Bluetooth,
                contentDescription = null,
                tint = if (isHeadsetReady) SoftGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isHeadsetReady) headsetState.deviceName.ifEmpty { "耳机已连接" }
                    else "耳机未连接",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    headsetState.statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isHeadsetReady) {
                Text(
                    "连接",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}