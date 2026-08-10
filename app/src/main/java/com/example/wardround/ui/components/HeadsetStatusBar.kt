package com.example.wardround.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wardround.sdk.HeadsetState
import com.example.wardround.ui.theme.*

@Composable
fun HeadsetStatusBar(
    state: HeadsetState,
    onConnectClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val connected = state.isSppConnected
    val btOff = !state.isBluetoothEnabled
    val isConnecting = state.statusText.contains("连接中") || state.statusText.contains("初始化")
    val statusColor = when {
        connected -> Success
        btOff -> TextSecondary
        isConnecting -> Warning
        else -> TextSecondary
    }
    val statusText = when {
        btOff -> "手机蓝牙未开启"
        connected && state.leftPower >= 0 -> "耳机已连接 · L${state.leftPower}% R${state.rightPower}%"
        connected -> "耳机已连接"
        else -> state.statusText
    }

    val baseModifier = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(if (connected) Success.copy(alpha = 0.08f) else SurfaceVariant)
        .padding(horizontal = 16.dp, vertical = 10.dp)

    val clickModifier = if (!connected && onConnectClick != null) {
        baseModifier.clickable { onConnectClick() }
    } else {
        baseModifier
    }

    Row(
        modifier = clickModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(statusColor)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = statusText,
                color = if (connected) TextPrimary else TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            if (connected) {
                val verifyText = if (state.isDeviceVerified) "设备已校验" else "设备校验中…"
                val verifyColor = if (state.isDeviceVerified) Success else Warning
                Spacer(Modifier.height(2.dp))
                Text(
                    text = verifyText,
                    color = verifyColor,
                    fontSize = 11.sp
                )
            }
        }
        if (!connected && onConnectClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.Bluetooth,
                contentDescription = "连接耳机",
                tint = Primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}