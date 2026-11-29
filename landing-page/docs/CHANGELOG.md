# WardRoundApp 更新日志

> 智能耳机「查房留痕与病历助手」Android 客户端

本日志遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/) 格式，版本号采用 `主版本.次版本.修订号`。

---

## [0.3.0] - 2026-11-28

### 修复

- 修复项目结束后耳机无法转写的问题：凭证切换为当前开放平台应用，text-stream 余额恢复后重新联调通过。
- 耳机 SDK 升级到 `VisionHeadsetOpen v1.1.0`；录音配置从 `MockPass` 改为 `Auto`，与官方 Demo 一致。
- 修复离开录音页后再次进入时 `isAppVerified=false`、提示「转写服务不可用」的问题：页面退出不再调用 `VHOManager.release()`。
- 修复停止录音时尾句丢失/重复：停止后等待最终 ASR 回调，再完成片段并落库；整段 final 覆盖而不是追加。
- 修复设备校验状态不刷新：`onConnectReady` 后延迟回查 `isDeviceVerified()`，UI 可正确显示「已校验」。
- 修复回放链路：PCM 落盘到 `files/recordings`，落库前转换为 WAV；新录音可直接被 MediaPlayer 播放。
- 录音期间启动 `RecordingService` 前台服务，降低切后台/锁屏录音被系统回收的风险。
- 「清理临时缓存」改为实际清理 `cache/pcm` 与 `cache/exports`，不再误删已保存录音。

### 新增

- 设置页新增「耳机诊断」：凭证、已开通服务、文本流、设备校验、SPP、设备 MAC/SN、最近错误和手动重连。
- 录音页在耳机已连接时自动默认选择耳机音源。
- 录音中按返回键会先停止并保存，而不是直接丢弃本次录音。

### 优化

- 录音文件从 `cacheDir` 迁移到 `filesDir`，避免系统清理缓存导致证据音频丢失。
- 增加 `deviceSn`、`enabledServices`、`hasTextStream`、`lastConnectError` 等诊断状态。

### 已知问题

- `VHOManager.getSN()` 在当前账号/固件组合下返回 9999，诊断页 SN 可能为空；不影响连接与转写。
- 旧版本保存在 `cache/pcm` 的历史录音没有 WAV，回放仍不可用。

---

## [0.2.0] - 2026-08-10

### 新增

#### 冲突检测模型升级（Phase 2-4）

- **情绪层**：集成 emotion2vec ONNX 模型（INT8 量化，约 86 MB）替代文本情绪模拟，实现基于语音的情感识别。
  - 新增 `Emotion2VecClassifier.kt`。
  - 更新 `EmotionAnalyzer.kt` 为基于类的可注入实现，支持 emotion2vec 推理失败时回退到文本情绪分析。
- **文本层**：集成 ALBERT Chinese Tiny TFLite 模型（约 16 MB）替代纯关键词匹配，实现语义分类（正常/投诉/威胁）。
  - 新增 `TextSemanticAnalyzer.kt`。
  - 更新 `TextConflictAnalyzer.kt`，融合关键词匹配与 ALBERT 语义分类结果。
- **事件层**：集成 PANNs CNN6 TFLite 模型（约 20 MB）替代 YAMNet，实现声学事件检测。
  - 新增 `PannsClassifier.kt`。
  - 更新 `AcousticEventAnalyzer.kt`，采用 PANNs > YAMNet > RMS 的优先级兜底策略。
- 四层融合架构现在支持依赖注入，`AcousticEventAnalyzer`、`ConflictDetector`、`EmotionAnalyzer`、`TextSemanticAnalyzer` 均以类形式实现。
- 新增模型转换脚本：
  - `tools/convert_emotion2vec.py`
  - `tools/convert_albert_tflite.py`
  - `tools/convert_panns_tflite.py`
- 新增 ONNX Runtime Android 1.23.2 依赖以支持 emotion2vec 推理。

#### UI/UX 全面升级

- 按照「ponytail」最小代码规则完成 UI 审计与重构：
  - 新增可复用组件 `SwipeToDismissCard.kt`，统一患者列表与日期浏览的左滑删除交互。
  - 消除 `TensionLevel → 颜色/标签` 映射的 4 处重复代码，统一使用 `TensionLevelExt.kt` 扩展属性。
  - 复用 `formatDuration` 等时间格式化逻辑。
- 录音页重新设计为深色沉浸主题，新增实时波形动画与更清晰的紧张度指示条。
- 首页新增摘要卡片、优化患者卡片视觉层次、改进蓝牙 FAB 图标语义。
- 全局主题升级为医疗青（Teal）+ 暖灰配色，减少 8 处硬编码颜色。
- 为空状态、加载态添加插图与骨架屏动画。
- 新增页面转场动画（淡入 + 水平滑入）。

#### 按日期浏览删除功能

- `CalendarScreen` 支持左滑删除记录，与 `HomeScreen` 患者列表删除逻辑一致。
- `CalendarViewModel` 新增 `deleteRound()` 方法，删除后自动刷新数据。
- 未匹配患者记录显示为「未匹配患者」，并支持打开与删除。

#### 项目官网/落地页

- 新增项目展示落地页，包含 Hero、核心功能、流程、技术架构、界面预览、应用场景、数据安全、下载联系等 8 个区块。
- 使用 Paparazzi 生成 8 张更新后的 UI 截图，放置于 `landing-page/images/`。
- 落地页文案与配色同步 `Color.kt` v2 医疗青主题。

### 优化

- **构建性能**：针对 Build Analyzer 黄色警告，优化 `gradle.properties`：
  - 启用 Gradle 并行构建、构建缓存、配置缓存。
  - JVM 堆从 2 GB 提升至 4 GB，启用 ParallelGC。
  - 启用 Kotlin 增量编译与 KSP 增量处理。
  - 禁用非必要 AGP 任务（resvalues、shaders）。
- **代码清理**：按照 Ponytail 规则清理 `HeadsetManager.kt`：
  - 移除未使用的 `pcmBuffer`、`pcmListener`、`setPcmListener()`、`getPcmBuffer()` 等死代码。
  - 将 `RecordingService` 从 `HeadsetManager.kt` 提取到独立文件 `RecordingService.kt`。
  - 简化 `scanAndConnect` 嵌套 try-catch，减少约 33 行代码。
- **耳机连接稳定性**：
  - 初始化完成后自动检测已配对 iFLYBUDS 并尝试连接。
  - 监听 ACL 连接/断开广播，实现蓝牙连接状态变化时的自动重连。
  - 连接失败自动重试最多 5 次，首次失败后回退到 BLE 扫描。
  - `onTextStreamStartFailed` 时自动重试 configure + startLiveRecord 最多 2 次，每次间隔 1.5 秒。

### 修复

- 修复 `VHOManager.isDeviceVerified()` 在 MockPass 模式下仍返回 `false` 导致无法录音的问题，在 `initialize()` 与 `onConnectReady()` 回调中显式设置 `isDeviceVerified=true`。
- 修复 Room 数据库 schema 版本不匹配导致的崩溃，当前版本为 `3`。
- 修复 `RoundRecordEntity.patientId=0` 的未匹配记录在 `CalendarScreen` 中被跳过的问题，现在显示为「未匹配患者」。
- 修复冲突事件未写入数据库的问题，`stopRecording()` 现在会检查 tensionLevel ≥ ATTENTION 的片段并保存到 `conflict_events` 表。
- 修复 Room 枚举字段缺少类型转换器导致的运行时崩溃，所有枚举通过 `Converters.kt` 显式转换。

### 已知问题

- 部分 iFLYBUDS Nano+ 在 SPP 连接成功后 GAIA 握手 `info` 为空，导致无法进入「耳机已就绪」状态。可能原因：固件版本不兼容、GAIA 服务无响应。建议联系 Viaim 技术支持或升级耳机固件。
- 当前 Viaim SDK 不暴露通用耳机提示音播放接口，冲突告警通过手机端震动 + 听筒提示音实现。

---

## [0.1.0] - 2026-08（初始版本）

### 新增

- 基于 Jetpack Compose + Hilt + Room + Navigation Compose 的 Android 应用骨架。
- Viaim VisionHeadsetOpen SDK v1.0.0 接入：
  - 蓝牙扫描/连接/断开。
  - 耳机电量、连接状态、设备信息展示。
  - 实时 ASR 文本流回调。
- 录音前台服务 `RecordingService`，满足 Android 14+ `foregroundServiceType="microphone"` 要求。
- 全程免手录音流程：
  - 语音指令「下一位/下一个/换一个」自动插入患者分割标记。
  - 语音指令「记录结束/查房结束」自动停止录音。
- 四层冲突检测 MVP：
  - 音量层：RMS 滑动窗口。
  - 文本层：关键词匹配 + 语速/打断计算。
  - 情绪层：文本情绪模拟（SenseVoice 替代前的占位实现）。
  - 事件层：YAMNet TFLite 声学事件检测。
  - 加权融合为 0-100 紧张度评分，四级阈值：NORMAL / ATTENTION / SUSPECTED / SEVERE。
- 患者管理：
  - 新增患者表单（患者姓名、入院诊断为必填项）。
  - 患者列表左滑删除。
  - 按疾病类型（脑梗死、关节置换术后、脊髓损伤）匹配病程模板。
- 查房后处理：
  - 自动分段与患者匹配（语音姓名/床号 → 预设列表模糊匹配 → 未识别）。
  - 一键生成全部病程记录（要求所有片段先完成患者匹配）。
  - DeepSeek 大模型生成结构化病程记录草稿，内置口语→医学术语对照表。
- 数据浏览：
  - 按患者病程时间线查看历史记录。
  - 按日期浏览查房记录。
  - 冲突事件列表与详情页。
- 音频回放：支持在病程编辑、冲突详情、时间线卡片上回听原始录音片段。
- 数据导出：支持 Markdown / TXT 格式通过系统分享面板导出。
- 权限管理：录音、蓝牙、位置、通知运行时权限请求。

### 技术细节

- `compileSdk` / `targetSdk` 35，`minSdk` 24。
- JDK 17，Gradle 8.9，AGP 8.13.0。
- Room 数据库版本 1，含 `patients`、`round_records`、`transcript_segments`、`conflict_events`、`medical_records` 五张表。

---

## 版本规划（Roadmap）

### 近期

- [ ] 完成耳机 GAIA 握手兼容性排查，支持更多 iFLYBUDS 固件版本。
- [ ] 收集临床场景数据，对 PANNs / emotion2vec / ALBERT 进行领域微调。
- [ ] 将硬编码 API 密钥迁移到 `local.properties` + BuildConfig。
- [ ] 支持病程记录导出为 DOCX / PDF。

### 中期

- [ ] 接入 Viaim 平台原生韵律分析（语速/音量）与说话人识别能力（上线后）。
- [ ] 实现医患语音分离，提升冲突检测与病程生成的准确性。
- [ ] 云端同步与端到端加密（需单独取得用户同意）。

### 长期

- [ ] 多科室病程模板扩展。
- [ ] 基于历史数据的个性化冲突阈值自学习。
- [ ] 适配平板/折叠屏设备。

---

## 附录：版本号说明

| 版本 | 说明 |
|------|------|
| 0.1.0 | MVP：基础录音、ASR、四层检测 MVP、病程生成。 |
| 0.2.0 | 模型升级 + UI 重构 + 代码清理 + 构建优化。 |
