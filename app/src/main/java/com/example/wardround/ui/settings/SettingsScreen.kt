package com.example.wardround.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wardround.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToTemplates: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val headsetState by viewModel.headsetState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "设置",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(8.dp))

            // Section 1: 存储管理
            SettingsSectionHeader(title = "存储管理")
            SettingsCard {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "存储空间",
                                fontSize = 14.sp,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "已使用 ${state.storageUsed}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = state.storageUsed,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Primary
                        )
                    }
                    HorizontalDivider(color = SurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !state.isClearingCache) { viewModel.clearCache() }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = Danger,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "清理临时缓存",
                                fontSize = 14.sp,
                                color = Danger
                            )
                        }
                        if (state.isClearingCache) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Danger
                            )
                        } else {
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = TextHint
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Section 2: 耳机诊断
            SettingsSectionHeader(title = "耳机诊断")
            SettingsCard {
                Column {
                    DiagnosticRow(
                        "凭证校验",
                        if (headsetState.isAppVerified) "已通过" else "未通过 / 未初始化"
                    )
                    DiagnosticRow(
                        "已开通服务",
                        headsetState.enabledServices.ifBlank { "—" }
                    )
                    DiagnosticRow(
                        "文本流",
                        if (headsetState.hasTextStream) "已开通" else "未开通"
                    )
                    DiagnosticRow(
                        "设备校验",
                        if (headsetState.isDeviceVerified) "已校验" else "校验中 / 未校验"
                    )
                    DiagnosticRow(
                        "SPP 连接",
                        if (headsetState.isSppConnected) "已连接" else "未连接"
                    )
                    DiagnosticRow(
                        "设备",
                        listOf(headsetState.deviceName, headsetState.deviceMac)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                            .ifBlank { "—" }
                    )
                    if (headsetState.deviceSn.isNotBlank()) {
                        DiagnosticRow("SN", headsetState.deviceSn)
                    }
                    val lastError = listOfNotNull(
                        headsetState.authError,
                        headsetState.lastConnectError.takeIf { it.isNotBlank() }
                    ).joinToString("；")
                    if (lastError.isNotBlank()) {
                        DiagnosticRow("最近错误", lastError)
                    }
                    HorizontalDivider(color = SurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Default.Info,
                        iconTint = Primary,
                        title = "重新连接耳机",
                        subtitle = "重新扫描并连接已配对的 iFLYBUDS",
                        onClick = { viewModel.reconnectHeadset() }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Section 3: 数据导出
            SettingsSectionHeader(title = "数据导出")
            SettingsCard {
                Column {
                    SettingsRow(
                        icon = Icons.Default.FileDownload,
                        iconTint = Primary,
                        title = "导出全部记录",
                        subtitle = "导出所有查房记录为CSV",
                        isLoading = state.isExportingAll,
                        onClick = { viewModel.exportAllRecords() }
                    )
                    HorizontalDivider(color = SurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Default.FileDownload,
                        iconTint = Danger,
                        title = "导出冲突事件",
                        subtitle = "导出所有冲突事件为CSV",
                        isLoading = state.isExportingConflicts,
                        onClick = { viewModel.exportConflicts() }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Section 3: 病历模板
            SettingsSectionHeader(title = "病历模板")
            SettingsCard {
                SettingsRow(
                    icon = Icons.AutoMirrored.Filled.NoteAdd,
                    iconTint = Primary,
                    title = "病历模板管理",
                    subtitle = "导入或新建病程记录模板",
                    onClick = onNavigateToTemplates
                )
            }

            Spacer(Modifier.height(16.dp))

            // Section 4: 账号凭证
            SettingsSectionHeader(title = "账号凭证")
            SettingsCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "AppKey",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.appKey.ifEmpty { "未配置" },
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Section 5: 隐私与合规
            SettingsSectionHeader(title = "隐私与合规")
            SettingsCard {
                Column {
                    SettingsRow(
                        icon = Icons.Default.Security,
                        iconTint = Primary,
                        title = "录音知情同意",
                        subtitle = "查看录音知情同意书"
                    )
                    HorizontalDivider(color = SurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Default.Info,
                        iconTint = Primary,
                        title = "数据留存政策",
                        subtitle = "了解数据存储和处理方式"
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Section 5: 关于
            SettingsSectionHeader(title = "关于")
            SettingsCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "版本号",
                            fontSize = 14.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = state.versionName.ifEmpty { "v1.0.0" },
                            fontSize = 14.sp,
                            color = TextSecondary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "构建号",
                            fontSize = 14.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = state.versionCode.ifEmpty { "2026.08.06" },
                            fontSize = 14.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = TextSecondary,
            modifier = Modifier.width(80.dp)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            color = TextPrimary,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextSecondary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    isLoading: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(enabled = !isLoading) { onClick() }
                else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = iconTint
            )
        } else {
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextHint
            )
        }
    }
}