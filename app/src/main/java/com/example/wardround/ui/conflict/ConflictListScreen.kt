package com.example.wardround.ui.conflict

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wardround.data.local.entity.ConflictEventEntity
import com.example.wardround.data.local.entity.ConflictStatus
import com.example.wardround.data.local.entity.TensionLevel
import com.example.wardround.data.local.entity.color
import com.example.wardround.ui.components.TensionLevelBadge
import com.example.wardround.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConflictListScreen(
    onEventClick: (Long) -> Unit,
    viewModel: ConflictListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "冲突事件",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Filter chips
            ConflictFilterChips(
                selectedStatus = uiState.filterStatus,
                onStatusSelected = { viewModel.setFilter(it) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Primary)
                }
            } else if (uiState.events.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "暂无冲突事件",
                            fontSize = 16.sp,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "当检测到潜在冲突时，将在此处显示",
                            fontSize = 13.sp,
                            color = TextHint
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.events, key = { it.id }) { event ->
                        ConflictEventCard(
                            event = event,
                            onClick = { onEventClick(event.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConflictFilterChips(
    selectedStatus: ConflictStatus?,
    onStatusSelected: (ConflictStatus?) -> Unit,
    modifier: Modifier = Modifier
) {
    data class FilterOption(
        val label: String,
        val status: ConflictStatus?
    )

    val options = listOf(
        FilterOption("全部", null),
        FilterOption("待确认", ConflictStatus.SUSPECTED),
        FilterOption("已确认", ConflictStatus.CONFIRMED),
        FilterOption("已忽略", ConflictStatus.IGNORED)
    )

    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options) { option ->
            val isSelected = selectedStatus == option.status
            FilterChip(
                selected = isSelected,
                onClick = { onStatusSelected(option.status) },
                label = {
                    Text(
                        text = option.label,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Primary,
                    selectedLabelColor = OnPrimary
                )
            )
        }
    }
}

@Composable
private fun ConflictEventCard(
    event: ConflictEventEntity,
    onClick: () -> Unit
) {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    val date = dateFormat.format(Date(event.timestamp))
    val time = timeFormat.format(Date(event.timestamp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top row: date + time + tension level badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = date,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = time,
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                TensionLevelBadge(
                    tensionLevel = event.tensionLevel,
                    modifier = Modifier
                )
            }

            Spacer(Modifier.height(12.dp))

            // Tension score
            Row(verticalAlignment = Alignment.CenterVertically) {
                val tensionColor = event.tensionLevel.color
                Text(
                    text = "紧张度: ",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Text(
                    text = "${event.tensionScore}分",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = tensionColor
                )
            }

            Spacer(Modifier.height(8.dp))

            // Emotion + acoustic
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (event.emotionLabel.isNotEmpty()) {
                    MetricChip(
                        label = event.emotionLabel,
                        confidence = event.emotionConfidence
                    )
                }
                if (event.acousticEvent.isNotEmpty()) {
                    MetricChip(
                        label = event.acousticEvent,
                        confidence = event.acousticConfidence
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricChip(
    label: String,
    confidence: Float
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = SurfaceVariant
    ) {
        Text(
            text = "$label ${(confidence * 100).toInt()}%",
            fontSize = 11.sp,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}