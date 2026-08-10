package com.example.wardround.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wardround.data.local.entity.TensionLevel
import com.example.wardround.data.local.entity.color
import com.example.wardround.data.local.entity.label
import com.example.wardround.ui.theme.*

@Composable
fun TensionIndicator(
    tensionScore: Int,
    tensionLevel: TensionLevel = TensionLevel.NORMAL,
    modifier: Modifier = Modifier
) {
    val color by animateColorAsState(tensionLevel.color, label = "tensionColor")
    val label = tensionLevel.label

    Column(modifier = modifier) {
        // 进度条
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(SurfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(tensionScore / 100f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = color
            )
            Text(
                text = "${tensionScore}分",
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun TensionLevelBadge(
    tensionLevel: TensionLevel,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor, label) = when (tensionLevel) {
        TensionLevel.NORMAL -> Triple(Color.Transparent, Color.Transparent, "")
        TensionLevel.ATTENTION -> Triple(TensionAttention.copy(alpha = 0.12f), TextSecondary, "")
        TensionLevel.SUSPECTED -> Triple(TensionSuspected.copy(alpha = 0.12f), TensionSuspected, "🟡 疑似")
        TensionLevel.SEVERE -> Triple(TensionSevere.copy(alpha = 0.12f), TensionSevere, "🔴 严重")
    }

    if (label.isNotEmpty()) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(4.dp))
                .background(bgColor)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
        }
    }
}