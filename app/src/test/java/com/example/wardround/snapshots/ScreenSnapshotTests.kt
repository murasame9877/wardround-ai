package com.example.wardround.snapshots

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.NightMode
import org.junit.Rule
import org.junit.Test

/**
 * 落地页 8 张界面截图生成器
 * 运行：./gradlew :app:recordPaparazziDebug
 * 产物：app/src/test/snapshots/images/<test_name>_<timestamp>.png
 *
 * 每张截图 1080x2400 像素（Pixel 6 配置），与 Android Studio Preview 一致
 */
class ScreenSnapshotTests {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(
            screenHeight = 2400,
            softButtons = false
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
        showSystemUi = false
    )

    // ==================================================================
    // 1. 首页：今日查房
    // ==================================================================
    @Test
    fun `01_home_today_rounds`() {
        paparazzi.snapshot {
            HomeScreenPreview()
        }
    }

    // ==================================================================
    // 2. 录音页：使用对话.docx 的真实转写文本
    // ==================================================================
    @Test
    fun `02_recording_in_progress`() {
        paparazzi.snapshot {
            RecordingScreenPreview(
                isRecording = true,
                tensionScore = 25,
                tensionLevel = com.example.wardround.data.local.entity.TensionLevel.NORMAL,
                segmentCount = 1,
                durationSeconds = 154,
                asrStatus = "转写已连接"
            )
        }
    }

    // ==================================================================
    // 3. 患者时间轴
    // ==================================================================
    @Test
    fun `03_patient_timeline`() {
        paparazzi.snapshot {
            PatientTimelineScreenPreview()
        }
    }

    // ==================================================================
    // 4. 冲突事件列表
    // ==================================================================
    @Test
    fun `04_conflict_list`() {
        paparazzi.snapshot {
            ConflictListScreenPreview()
        }
    }

    // ==================================================================
    // 5. 冲突详情
    // ==================================================================
    @Test
    fun `05_conflict_detail`() {
        paparazzi.snapshot {
            ConflictDetailScreenPreview(
                event = MockData.conflictEvents[1],  // 严重冲突那条更震撼
                patient = MockData.patients[0]
            )
        }
    }

    // ==================================================================
    // 6. 按日期浏览
    // ==================================================================
    @Test
    fun `06_calendar_browse`() {
        paparazzi.snapshot {
            CalendarScreenPreview()
        }
    }

    // ==================================================================
    // 7. 查房回顾
    // ==================================================================
    @Test
    fun `07_round_review`() {
        paparazzi.snapshot {
            RoundReviewScreenPreview()
        }
    }

    // ==================================================================
    // 8. 设置
    // ==================================================================
    @Test
    fun `08_settings`() {
        paparazzi.snapshot {
            SettingsScreenPreview()
        }
    }

    // ==================================================================
    // 9. AI 一键生成病程（王继文）
    // ==================================================================
    @Test
    fun `09_record_edit_wangjiwen`() {
        paparazzi.snapshot {
            RecordEditScreenPreview(
                patient = MockData.patients[0],         // 王继文
                record = MockData.medicalRecords[1]     // 2024-08-09 的病程
            )
        }
    }
}
