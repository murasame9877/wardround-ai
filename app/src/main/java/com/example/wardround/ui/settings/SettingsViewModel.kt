package com.example.wardround.ui.settings

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wardround.BuildConfig
import com.example.wardround.data.local.dao.ConflictEventDao
import com.example.wardround.data.local.dao.MedicalRecordDao
import com.example.wardround.data.local.dao.RoundRecordDao
import com.example.wardround.data.local.dao.TranscriptSegmentDao
import com.example.wardround.sdk.HeadsetManager
import com.example.wardround.sdk.HeadsetState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class SettingsUiState(
    val storageUsed: String = "计算中...",
    val storageUsedBytes: Long = 0,
    val isClearingCache: Boolean = false,
    val isExportingAll: Boolean = false,
    val isExportingConflicts: Boolean = false,
    val appKey: String = "",
    val versionName: String = "",
    val versionCode: String = "",
    val snackbarMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val roundRecordDao: RoundRecordDao,
    private val transcriptSegmentDao: TranscriptSegmentDao,
    private val medicalRecordDao: MedicalRecordDao,
    private val conflictEventDao: ConflictEventDao,
    private val headsetManager: HeadsetManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    val headsetState: StateFlow<HeadsetState> = headsetManager.headsetState

    fun reconnectHeadset() {
        headsetManager.scanAndConnect()
    }

    init {
        calculateStorage()
        loadAppInfo()
    }

    // ---- 存储空间计算 ----

    private fun calculateStorage() {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                computeStorageUsed()
            }
            _uiState.value = _uiState.value.copy(
                storageUsed = formatBytes(bytes),
                storageUsedBytes = bytes
            )
        }
    }

    private fun computeStorageUsed(): Long {
        var total = 0L
        val dirs = listOf(
            context.filesDir,
            context.cacheDir,
            context.externalCacheDir
        )
        for (dir in dirs) {
            dir?.let { total += getDirSize(it) }
        }
        return total
    }

    private fun getDirSize(dir: File): Long {
        var size = 0L
        if (dir.isDirectory) {
            dir.listFiles()?.forEach { file ->
                size += if (file.isDirectory) getDirSize(file) else file.length()
            }
        }
        return size
    }

    private fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
            else -> "${"%.1f".format(bytes.toDouble() / (1024 * 1024 * 1024))} GB"
        }
    }

    // ---- 清理录音缓存 ----

    fun clearCache() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isClearingCache = true)
            withContext(Dispatchers.IO) {
                // 只清理临时 PCM / 导出文件；filesDir/recordings 是已保存的证据音频，不删除
                val pcmDirs = listOf(
                    File(context.cacheDir, "pcm"),
                    File(context.cacheDir, "exports"),
                    context.externalCacheDir?.let { File(it, "pcm") }
                )
                for (dir in pcmDirs) {
                    dir?.let { d ->
                        if (d.exists() && d.isDirectory) {
                            d.listFiles()?.forEach { it.delete() }
                        }
                    }
                }
                // 清理 SparkChain 日志
                context.externalCacheDir?.let {
                    File(it, "SparkChain.log").delete()
                }
            }
            calculateStorage()
            _uiState.value = _uiState.value.copy(
                isClearingCache = false,
                snackbarMessage = "缓存已清理"
            )
        }
    }

    // ---- 导出全部记录 ----

    fun exportAllRecords() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExportingAll = true)
            try {
                val file = withContext(Dispatchers.IO) {
                    generateAllRecordsCsv()
                }
                shareFile(file)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    snackbarMessage = "导出失败: ${e.message}"
                )
            } finally {
                _uiState.value = _uiState.value.copy(isExportingAll = false)
            }
        }
    }

    private suspend fun generateAllRecordsCsv(): File {
        val records = roundRecordDao.getAllSync()
        val csv = buildString {
            appendLine("查房记录ID,日期,开始时间,结束时间,时长(秒),音频路径,AI摘要,有冲突,状态")
            for (r in records) {
                val startTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(r.startTime))
                val endTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(r.endTime))
                appendLine("${r.id},${r.date},$startTime,$endTime,${r.durationSeconds},${r.audioFilePath},${csvEscape(r.aiSummary)},${r.hasConflict},${r.status}")
            }

            appendLine()
            appendLine("转录分段")
            appendLine("分段ID,关联查房记录ID,分段序号,文本内容,开始时间(s),结束时间(s),紧张程度,患者ID,患者名称,已匹配")
            for (r in records) {
                val segments = transcriptSegmentDao.getByRoundRecord(r.id)
                for (s in segments) {
                    appendLine("${s.id},${r.id},${s.segmentIndex},${csvEscape(s.fullTranscript)},${s.beginTimeSeconds},${s.endTimeSeconds},${s.tensionLevel},${s.patientId},${csvEscape(s.patientName ?: "")},${s.isMatched}")
                }
            }

            appendLine()
            appendLine("病程记录")
            appendLine("病程ID,关联查房记录ID,患者ID,日期,疾病类型,一般情况,主诉变化,查体,辅助检查,定位诊断,定性诊断,鉴别诊断,康复目标,上级医师意见,状态")
            val medicalRecords = medicalRecordDao.getAllSync()
            for (m in medicalRecords) {
                appendLine("${m.id},${m.roundRecordId},${m.patientId},${m.date},${m.diseaseType},${csvEscape(m.generalCondition)},${csvEscape(m.chiefComplaintChange)},${csvEscape(m.physicalExam)},${csvEscape(m.auxiliaryExam)},${csvEscape(m.locationDiagnosis)},${csvEscape(m.qualitativeDiagnosis)},${csvEscape(m.differentialDiagnosis)},${csvEscape(m.rehabGoal)},${csvEscape(m.superiorOpinion)},${m.status}")
            }
        }

        val exportDir = File(context.cacheDir, "exports")
        exportDir.mkdirs()
        val dateStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(exportDir, "查房记录导出_$dateStr.csv")
        FileWriter(file).use { it.write(csv) }
        return file
    }

    // ---- 导出冲突事件 ----

    fun exportConflicts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExportingConflicts = true)
            try {
                val file = withContext(Dispatchers.IO) {
                    generateConflictsCsv()
                }
                shareFile(file)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    snackbarMessage = "导出失败: ${e.message}"
                )
            } finally {
                _uiState.value = _uiState.value.copy(isExportingConflicts = false)
            }
        }
    }

    private suspend fun generateConflictsCsv(): File {
        val events = conflictEventDao.getAllSync()
        val csv = buildString {
            appendLine("冲突ID,关联分段ID,关联查房记录ID,患者ID,时间,紧张度评分,紧张程度,音量评分,关键词评分,命中关键词,语速评分,打断评分,情感标签,情感置信度,声学事件,声学置信度,冲突状态")
            for (e in events) {
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(e.timestamp))
                appendLine("${e.id},${e.segmentId},${e.roundRecordId},${e.patientId ?: ""},$time,${e.tensionScore},${e.tensionLevel},${e.volumeScore},${e.keywordScore},${csvEscape(e.keywordsHit)},${e.speedScore},${e.interruptionScore},${e.emotionLabel},${e.emotionConfidence},${e.acousticEvent},${e.acousticConfidence},${e.conflictStatus}")
            }
        }

        val exportDir = File(context.cacheDir, "exports")
        exportDir.mkdirs()
        val dateStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(exportDir, "冲突事件导出_$dateStr.csv")
        FileWriter(file).use { it.write(csv) }
        return file
    }

    // ---- 分享文件 ----

    private fun shareFile(file: File) {
        viewModelScope.launch {
            try {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "导出记录")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
                _uiState.value = _uiState.value.copy(
                    snackbarMessage = "导出成功"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    snackbarMessage = "分享失败: ${e.message}"
                )
            }
        }
    }

    // ---- App 信息 ----

    private fun loadAppInfo() {
        val appKey = maskKey(BuildConfig.VIAIM_APP_KEY)
        val versionName = BuildConfig.VERSION_NAME
        val versionCode = BuildConfig.VERSION_CODE.toString()
        _uiState.value = _uiState.value.copy(
            appKey = appKey,
            versionName = "v$versionName",
            versionCode = versionCode
        )
    }

    private fun maskKey(key: String): String {
        if (key.length <= 8) return "****"
        return key.take(4) + "****" + key.takeLast(4)
    }

    fun clearSnackbar() {
        _uiState.value = _uiState.value.copy(snackbarMessage = null)
    }

    // ---- CSV 转义 ----

    private fun csvEscape(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}