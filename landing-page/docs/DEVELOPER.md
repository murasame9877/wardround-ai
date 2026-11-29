# WardRoundApp 开发者文档

> 智能耳机「查房留痕与病历助手」Android 客户端
> 版本：`0.3.0`（当前迭代）
> 主创：陆思颖（全部工程搭建 · 产品设计 · 落地页）· 项目展示：韦格格（北京航空航天大学 · 仪器科学与工程）
> 课程：清华大学 数智健康医工交叉创新研究 2026 夏季课程

---

## 1. 项目简介

WardRoundApp 面向住院部查房场景，配合 Viaim（iFLYBUDS）智能耳机实现：

- **全程免手录音**：医生佩戴耳机查房，语音指令分割患者片段。
- **实时 ASR 转写**：通过 Viaim SDK 调用讯飞 ASR，实时返回文本流。
- **四层冲突检测**：音量 RMS + 文本语义 + 语音情绪 + 声学事件融合评分。
- **患者匹配与病程生成**：查房结束后自动分段、匹配患者，并调用 DeepSeek 大模型生成结构化病程记录草稿。
- **本地数据管理**：患者、查房记录、转写片段、冲突事件全部落库存储。

---

## 2. 技术栈

| 层级 | 技术 |
|------|------|
| 语言 | Kotlin 2.1.0 |
| UI | Jetpack Compose + Material3 + Navigation Compose |
| 依赖注入 | Hilt 2.53.1 |
| 本地数据库 | Room 2.6.1（KSP 生成） |
| 异步 | Kotlin Coroutines / Flow |
| 蓝牙/录音 SDK | Viaim VisionHeadsetOpen SDK v1.1.0（AAR） |
| 机器学习 | TensorFlow Lite 2.16.1、ONNX Runtime Android 1.23.2 |
| 网络 | OkHttp 4.12.0、Gson 2.10.1 |
| 快照测试 | Paparazzi 1.3.5 |

---

## 3. 环境要求

### 3.1 必须环境

| 项 | 版本/要求 |
|----|----------|
| JDK | 17（项目固定要求，AGP 8.13 与 Gradle 8.9 不兼容 JDK 21 某些行为） |
| Gradle | 8.9（`.gradle/wrapper/gradle-wrapper.properties` 已锁定） |
| Android Gradle Plugin | 8.13.0 |
| compileSdk / targetSdk | 35（36 与当前 AGP 不兼容） |
| minSdk | 24（Android 7.0） |
| IDE | Android Studio Ladybug 或更高 |

### 3.2 真机调试要求

- 目标设备需开启 **USB 安装**。
- 耳机需先通过 **系统蓝牙配对**（iFLYBUDS 系列）。
- App 首次启动需授予：**录音、蓝牙（BLUETOOTH_SCAN / BLUETOOTH_CONNECT）、位置、通知** 权限。

### 3.3 网络要求

- Viaim SDK 需要联网完成设备校验与 ASR 文本流。
- DeepSeek API 需要访问 `https://api.deepseek.com/v1/chat/completions`。
- Manifest 中已声明 `android:usesCleartextTraffic="true"`，仅限调试使用。

---

## 4. 项目结构

```text
WardRoundApp/
├── app/
│   ├── libs/
│   │   └── VisionHeadsetOpen-v1.1.0.aar      # Viaim SDK
│   ├── src/main/assets/                       # 模型文件（需自行生成/放置）
│   │   ├── panns_cnn6.tflite
│   │   ├── emotion2vec_int8.onnx
│   │   ├── albert_chinese_tiny.tflite
│   │   ├── albert_vocab.txt
│   │   └── yamnet.tflite                      # 旧版兼容兜底
│   ├── src/main/java/com/example/wardround/
│   │   ├── MainActivity.kt
│   │   ├── WardRoundApp.kt                    # HiltApplication
│   │   ├── data/                              # 数据层
│   │   │   ├── local/                         # Room 数据库、Entity、Dao
│   │   │   ├── remote/                        # DeepSeekService
│   │   │   └── repository/                    # Repository 封装
│   │   ├── di/                                # Hilt Module
│   │   ├── domain/                            # 领域层
│   │   │   ├── audio/                         # 音频处理/分类器
│   │   │   │   ├── AudioBufferProcessor.kt
│   │   │   │   ├── PannsClassifier.kt
│   │   │   │   ├── Emotion2VecClassifier.kt
│   │   │   │   ├── YamNetClassifier.kt
│   │   │   │   └── ...
│   │   │   ├── analyzer/                      # 冲突检测分析器
│   │   │   │   ├── VolumeAnalyzer.kt
│   │   │   │   ├── TextConflictAnalyzer.kt
│   │   │   │   ├── TextSemanticAnalyzer.kt
│   │   │   │   ├── EmotionAnalyzer.kt
│   │   │   │   ├── AcousticEventAnalyzer.kt
│   │   │   │   └── ConflictDetector.kt
│   │   │   └── recording/                     # 录音协调与持久化
│   │   │       ├── RecordingCoordinator.kt
│   │   │       ├── AsrProcessor.kt
│   │   │       ├── PersistenceService.kt
│   │   │       ├── FileService.kt
│   │   │       └── ConflictService.kt
│   │   ├── sdk/                               # Viaim SDK 封装
│   │   │   ├── HeadsetManager.kt
│   │   │   ├── RecordingService.kt
│   │   │   └── VHOHeadsetConnectHelper.kt
│   │   ├── ui/                                # UI 层
│   │   │   ├── home/                          # 今日查房首页
│   │   │   ├── recording/                     # 录音页
│   │   │   ├── roundreview/                   # 查房完成确认
│   │   │   ├── patient/                       # 病程时间线
│   │   │   ├── record/                        # 病程编辑
│   │   │   ├── calendar/                      # 按日期浏览
│   │   │   ├── conflict/                      # 冲突列表/详情
│   │   │   ├── settings/                      # 设置
│   │   │   ├── components/                    # 复用组件
│   │   │   ├── navigation/                    # NavGraph / Screen
│   │   │   └── theme/                         # Color / Theme
│   │   └── util/                              # 工具类
│   └── src/test/java/.../snapshots/           # Paparazzi 快照测试
├── tools/                                     # 模型转换脚本
│   ├── convert_emotion2vec.py
│   ├── convert_albert_tflite.py
│   └── convert_panns_tflite.py
├── gradle/libs.versions.toml
├── gradle.properties
└── build.gradle.kts
```

---

## 5. 架构说明

### 5.1 分层架构

采用 MVVM + Repository + Clean Architecture 思想，但不严格划分模块：

```text
UI Layer (Compose + ViewModel)
    ↓
Domain Layer (UseCase / Coordinator / Analyzer)
    ↓
Data Layer (Repository + Room / Remote API / SDK)
```

- **UI 层**：负责页面渲染与状态订阅，ViewModel 通过 `StateFlow` 向 Compose 提供状态。
- **领域层**：包含录音协调、ASR 处理、冲突检测、音频模型推理等核心业务逻辑。
- **数据层**：Room 持久化、DeepSeek 远程调用、Viaim SDK 封装。

### 5.2 数据层

#### 数据库（Room）

数据库名：`ward_round_database`，版本 `3`，schema 不导出。

| 表 | Entity | 说明 |
|----|--------|------|
| `patients` | `PatientEntity` | 患者基本信息 |
| `round_records` | `RoundRecordEntity` | 一轮查房记录（0 = 未匹配患者） |
| `transcript_segments` | `TranscriptSegmentEntity` | 转写片段，含时间戳与音频范围 |
| `conflict_events` | `ConflictEventEntity` | 冲突事件详情（外键关联 segment） |
| `medical_records` | `MedicalRecordEntity` | AI 生成/编辑后的病程记录 |

**重要约束：**

- `RoundRecordEntity.patientId` **没有外键约束**，允许 `0` 表示未匹配患者。
- 所有 `Enum` 字段通过 `Converters.kt` 做显式类型转换。
- 实体结构变更时必须**递增 `version`**，并通常配合 `fallbackToDestructiveMigration()`。

#### DeepSeek 远程服务

`DeepSeekService` 调用 `deepseek-chat` 模型完成：

1. 根据转写文本生成结构化病程记录。
2. 从转写中提取患者基本信息（姓名、床号、诊断等）。

Prompt 中内置了「口语 → 医学术语」对照表与三类疾病（脑梗死/关节置换术后/脊髓损伤）模板。

### 5.3 领域层

#### 5.3.1 录音协调（RecordingCoordinator）

负责管理录音生命周期：

1. 请求耳机连接状态检查。
2. 调用 `HeadsetManager.startRecording(pcmPath)` 启动 Viaim SDK 录音。
3. 通过 `AsrProcessor` 消费 ASR 文本流。
4. 停止录音后触发持久化。

#### 5.3.2 ASR 处理（AsrProcessor）

- 聚合 `HeadsetManager.asrResults` 文本流。
- 识别语音指令：「下一位」「下一个」「换一个」「记录结束」「查房结束」。
- 维护当前片段的转写文本，供后续患者匹配与病程生成使用。

#### 5.3.3 四层冲突检测

```text
输入：PCM 音频流 + ASR 文本流
    │
    ├── 音量层（VolumeAnalyzer）          RMS 滑动窗口突增
    ├── 文本层（TextConflictAnalyzer + TextSemanticAnalyzer） 关键词 + ALBERT 语义分类
    ├── 情绪层（EmotionAnalyzer + Emotion2VecClassifier）  emotion2vec ONNX 语音情感识别
    └── 事件层（AcousticEventAnalyzer + PannsClassifier）   PANNs CNN6 TFLite 声学事件
    │
    ↓
ConflictDetector 加权融合
    │
    ↓
tensionScore (0-100) → TensionLevel (NORMAL / ATTENTION / SUSPECTED / SEVERE)
```

**融合权重：**

- 音量层：30%
- 文本层：25%
- 情绪层：25%
- 事件层：20%

**阈值（可运行时调节）：**

| 等级 | 分数 |
|------|------|
| NORMAL | ≤ 10 |
| ATTENTION | ≤ 22 |
| SUSPECTED | ≤ 40 |
| SEVERE | > 40 |

**优先级与兜底策略：**

- 事件层：PANNs > YAMNet > RMS。
- 情绪层：emotion2vec > 文本情绪分析。
- 文本层：ALBERT 语义分类 + 关键词匹配。

### 5.4 UI 层

#### 页面清单

| 页面 | 文件 | 说明 |
|------|------|------|
| 今日查房 | `HomeScreen.kt` | 患者列表、新增患者、耳机连接状态 |
| 录音中 | `RecordingScreen.kt` | 实时转写、紧张度指示、结束录音 |
| 查房完成确认 | `RoundReviewScreen.kt` | 分段匹配患者、一键生成病程 |
| 病程时间线 | `PatientTimelineScreen.kt` | 按日展示病程记录 |
| 病程编辑 | `RecordEditScreen.kt` | AI 草稿编辑、手动补充字段 |
| 按日期浏览 | `CalendarScreen.kt` | 日历 + 当日查房列表 |
| 冲突事件 | `ConflictListScreen.kt` | 冲突片段汇总 |
| 冲突详情 | `ConflictDetailScreen.kt` | 六项指标详情、原录音回听 |
| 设置 | `SettingsScreen.kt` | 存储、导出、权限 |

#### 导航

`WardRoundNavHost` 使用 Navigation Compose，底部 Tab 包含：

- 今日查房
- 按日期
- 冲突事件
- 设置

录音页与病程编辑页为全屏页面，不带底部 Tab。

#### 主题

主题文件位于 `ui/theme/Color.kt` 与 `Theme.kt`。

- 主色调：医疗青（Teal）+ 暖灰。
- 录音页使用深色沉浸主题（`RecDarkBg`、`RecTeal`）。
- 紧张度颜色：NORMAL 绿色、ATTENTION 琥珀、SUSPECTED 橙黄、SEVERE 红色。

### 5.5 SDK 层（Viaim 封装）

`HeadsetManager` 封装 `VHOManager` 的完整连接与录音流程：

#### 连接流程

```text
initialize(appKey, appSecret)
    ↓
tryAutoConnect() / scanAndConnect()
    ↓
connectSPP(mac) 或 scanAndConnect(context, listener)
    ↓
onConnectChange(CONNECTED) → onConnectReady()
    ↓
initSBC() → 查询电量 → 状态 "耳机已就绪"
```

#### 录音流程

```text
startRecording(pcmSavePath)
    ↓
initSBC()
    ↓
configure(credentials, Auto, textStreamEnabled=true, pcmSavePath, sampleRate=16000, chunkMs=200)
    ↓
setRecordListener(recordListener)
    ↓
initSBC() → startLiveRecord()
    ↓
onTextStreamResult() 回调 ASR 文本流
```

**关键注意：**

- `textStreamEnabled` 必须设为 `true`，否则无法获得实时转写。
- 录音时 `deviceVerifyPolicy = Auto`，与官方 Demo 一致；1.1.0 会使用 SDK 内置设备校验。
- **不要调用 `setPcmListener`**，否则会干扰 ASR 回调。
- `onTextStreamStartFailed` 时自动重试最多 2 次，每次间隔 1.5 秒。

---

## 6. 关键业务流

### 6.1 耳机连接与自动连接

1. App 启动时 `HeadsetManager.initialize()` 初始化 SDK。
2. 若系统蓝牙已配对 iFLYBUDS 设备，自动触发 `scanAndConnect()`。
3. 蓝牙状态广播监听：蓝牙开启/ACL 连接/ACL 断开时自动重连或更新状态。
4. 连接失败后会自动重试最多 5 次，首次失败后回退到 BLE 扫描。

### 6.2 录音与语音指令

1. 医生进入录音页点击开始（或说「开始记录」）。
2. `RecordingCoordinator` 校验耳机就绪，启动 `RecordingService` 前台服务。
3. Viaim SDK 持续录音并返回 ASR 文本流。
4. `AsrProcessor` 检测语音指令：
   - 「下一位」「下一个」「换一个」→ 插入片段分割标记。
   - 「记录结束」「查房结束」→ 停止录音。
5. 录音停止后，`PersistenceService` 保存整轮记录与片段到数据库。

### 6.3 冲突检测管线

1. `RecordingViewModel` 创建 `PannsClassifier`、`Emotion2VecClassifier`、`AudioBufferProcessor` 实例。
2. PCM 文件被增量读取（每 150ms），送入 `AcousticEventAnalyzer`。
3. ASR 文本流送入 `TextConflictAnalyzer` / `TextSemanticAnalyzer`。
4. 定时或事件触发 `ConflictDetector.detect(...)` 进行四层融合。
5. 当 `tensionLevel ≥ ATTENTION` 时，`stopRecording()` 会创建 `ConflictEventEntity` 并入库。

### 6.4 查房后患者匹配与病程生成

1. `RoundReviewScreen` 展示本次查房的所有片段。
2. 系统从片段文本中提取患者姓名/床号，并与已有患者列表模糊匹配。
3. 未匹配片段显示「未识别」，医生可手动指定或新建患者。
4. 点击「一键生成全部病程记录」→ 调用 `DeepSeekService.generateMedicalRecord(...)`。
5. 返回的 AI 草稿进入 `RecordEditScreen` 供医生编辑、确认归档。

---

## 7. 模型资产

所有模型文件需放置于 `app/src/main/assets/`。

| 模型 | 文件名 | 大小（约） | 用途 | 生成方式 |
|------|--------|-----------|------|----------|
| PANNs CNN6 | `panns_cnn6.tflite` | ~20 MB | 声学事件检测 | `tools/convert_panns_tflite.py` |
| emotion2vec | `emotion2vec_int8.onnx` | ~86 MB | 语音情感识别 | `tools/convert_emotion2vec.py` |
| ALBERT Chinese Tiny | `albert_chinese_tiny.tflite` | ~16 MB | 文本语义分类 | `tools/convert_albert_tflite.py` |
| ALBERT 词表 | `albert_vocab.txt` | ~1 MB | 文本模型输入 | 与 ALBERT 模型配套 |
| YAMNet（兼容兜底） | `yamnet.tflite` | ~30 MB | 旧版声学事件检测 | 原版 Google YAMNet |

**注意：** 若模型缺失，各分析器会静默回退到旧逻辑（RMS、关键词匹配、文本情绪分析），不会导致崩溃。

---

## 8. 构建与运行

### 8.1 首次构建

```bash
# 确认 JDK 17
java -version

# 同步并构建
./gradlew :app:assembleDebug
```

### 8.2 运行测试

```bash
# 快照测试
./gradlew :app:testDebugUnitTest

# 查看快照报告
open app/build/reports/paparazzi/debug/index.html
```

### 8.3 构建优化配置

`gradle.properties` 已启用：

- 并行构建 (`org.gradle.parallel=true`)
- 构建缓存 (`org.gradle.caching=true`)
- 配置缓存 (`org.gradle.configuration-cache=true`)
- JVM 堆 4GB + ParallelGC
- Kotlin 增量编译
- 禁用非必要 AGP 特性（resvalues、shaders）

---

## 9. API 密钥与敏感配置

当前项目中以下密钥硬编码在源码中（开发阶段）：

| 服务 | 文件 | 键名 |
|------|------|------|
| Viaim SDK AppKey / AppSecret | `sdk/HeadsetManager.kt` | `appKey`, `appSecret` |
| DeepSeek API | `data/remote/DeepSeekService.kt` | `apiKey` |

**生产环境建议：** 迁移到 `local.properties` + BuildConfig 或 CI 环境变量注入，避免提交到版本库。

---

## 10. 调试与已知问题

### 10.1 常见构建问题

| 问题 | 原因/解决 |
|------|----------|
| `compileSdk 35` 警告 | targetSdk 36 与当前 AGP 8.13 不兼容，保持 35。 |
| Gradle 9.3 被误用 | 项目固定 Gradle 8.9，不要升级 wrapper。 |
| Room schema 报错 | 实体变更后递增 `WardRoundDatabase.version`。 |
| Smart cast impossible | UI 中 `StateFlow` 委托属性需先提取到局部变量再做 `is` 判断。 |

### 10.2 耳机连接问题

- 耳机必须先在系统蓝牙中配对。
- SPP 连接成功后若 GAIA 握手失败（`info` 为空），可能是固件版本不兼容，需联系 Viaim 技术支持或升级耳机固件。
- `VHOManager.getSN()` 在当前账号/固件组合下可能返回 9999，诊断页 SN 可能为空；不影响连接和转写。
- 离开录音页不再调用 `VHOManager.release()`，否则再次进入时 `isAppVerified=false`，会提示「转写服务不可用」。

### 10.3 录音与 ASR

- `textStreamEnabled = true` 是实时转写的前提。
- 录音启动失败请检查网络：WebSocket/长连接建立失败（code=-1）通常是网络抖动、防火墙或服务端不可用。
- `configure()` 之后不要再调用 `setPcmListener`。

### 10.4 模型推理

- PANNs 需要 16kHz PCM 输入，通过 `AudioBufferProcessor` 提取窗口。
- emotion2vec ONNX 模型需 INT8 量化，使用 ONNX Runtime 1.23.2 加载。
- 模型首次加载可能耗时数秒，建议在后台线程完成。

---

## 11. 代码规范

- 优先使用现有文件和类，避免新建一次性工具类。
- 删除确定未使用的代码（变量、方法、导入、类）。
- 不要在业务代码中额外添加 docstring 或注释，除非逻辑不明显。
- UI 层颜色使用 `ui/theme/Color.kt` 中定义的语义色，减少硬编码。
- 新模型/分析器以类形式实现，便于依赖注入（Hilt）。

---

## 12. API 密钥与本地配置管理

> ⚠️ **本项目所有 API 密钥均不进入任何 git 仓库。** 真实密钥通过 `local.properties` 在构建期注入 `BuildConfig`，源码中只有 `BuildConfig.XXX_API_KEY` 引用。

### 12.1 注入链路

```
local.properties  (受 .gitignore 保护，**不**进 git)
       │  构建期读取
       ▼
app/build.gradle.kts  →  buildConfigField(...)
       │  生成 Java 源码
       ▼
BuildConfig.java
       │  编译期固化
       ▼
HeadsetManager.kt / DeepSeekService.kt
       引用  BuildConfig.VIAIM_API_KEY
              BuildConfig.VIAIM_APP_KEY
              BuildConfig.DEEPSEEK_API_KEY
```

### 12.2 首次配置步骤

1. 复制模板文件：

   ```bash
   cp local.properties.example local.properties
   ```

2. 填入真实密钥（联系商务或登录对应平台获取）：

   ```properties
   sdk.dir=D\:\\AndroidSdk
   DEEPSEEK_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
   VIAIM_APP_KEY=app_xxxxxxxxxxxx
   VIAIM_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
   ```

3. 在 Android Studio 中 **Build → Rebuild Project**，IDE 会自动写入 `sdk.dir` 并生成 `BuildConfig.java`。

4. 重新 Run 即可生效。

### 12.3 在哪里找到这些密钥

| 密钥 | 获取地址 | 用途 |
|------|---------|------|
| `DEEPSEEK_API_KEY` | https://platform.deepseek.com/api_keys | 调用 DeepSeek Chat API 生成结构化病程 |
| `VIAIM_APP_KEY` + `VIAIM_API_KEY` | https://www.viaim.cn（商务对接 xukang@viaim.ai） | 讯飞 iFLYBuds 蓝牙连接、ASR 转写 |

### 12.4 防御性规则

- ✅ `local.properties` 已在 `.gitignore` 顶级匹配 + 多重匹配，**任何路径下都不会被 git 跟踪**
- ✅ `local.properties.example` 是占位符模板，**提交到 git** 给同事参考
- ❌ **永远不要**将含真实 key 的 `local.properties` 上传到任何地方（包括：GitHub / 微信 / 邮件 / U 盘截图）
- ❌ **永远不要**将密钥写死在 `.kt` / `.java` 源码里再 `git add`
- ❌ **永远不要**在 README / 文档中贴出真实密钥

### 12.5 如果密钥已经泄露到 git 历史

立刻执行以下步骤（**仅在已推送到公开/共享仓库时必要**）：

```bash
# 1. 立即废弃当前 key
#    登录 DeepSeek / Viaim 平台 → 删除旧 key → 生成新 key
# 2. 更新到 local.properties
# 3. 从 git 历史彻底清除旧 key
git filter-repo --invert-paths --path HeadsetManager.kt
#    或
bfg-repo --replace-text passwords.txt
git reflog expire --expire=now --all && git gc --prune=now --aggressive
git push --force
# 4. 通知所有协作者 reset 本地分支
```

---

## 14. 相关文档

| 文档 | 路径 |
|------|------|
| 需求文档 | `../需求文档_v2.md` |
| 病程记录生成 Prompt | `../prompt_病程记录生成.md` |
| Viaim SDK Demo README | `../VisionHeadsetOpen_Android_Delivery_v1.0.0/demo/README.md` |
| Viaim SDK README | `../VisionHeadsetOpen_Android_Delivery_v1.0.0/sdk/README.md` |
| 更新日志 | `CHANGELOG.md` |

---

## 15. 联系方式

- **项目主创**：陆思颖（全部工程搭建 · 产品设计 · 落地页）
  - 邮箱：lusiying25@mails.tsinghua.edu.cn
- **项目展示**：韦格格（北京航空航天大学 · 仪器科学与工程）
  - 邮箱：wgg0638@buaa.edu.cn
- **课程背景**：清华大学 数智健康医工交叉创新研究 2026 夏季课程
- **硬件 / ASR 技术支持**：讯飞 iFLYBuds Nano+（viaim 未来智能）
- **课程作业声明**：本项目为课程作业，欢迎邮件交流反馈。
