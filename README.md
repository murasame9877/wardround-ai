# WardRound AI · 智能查房助手

**戴上耳机查房，AI 自动留痕。** 从实时转写到医患冲突预警，再到一键生成规范病程，让医生把时间还给患者。

[GitHub Pages](https://murasame9877.github.io/wardround-ai/) · [Vercel 镜像](https://wardround-ai.vercel.app) · [开发者文档](DEVELOPER.md) · [更新日志](CHANGELOG.md) · [产品落地页源码](landing-page/)

> 清华大学「数智健康医工交叉创新研究」2026 夏季课程实践项目

<table>
  <tr>
    <td align="center"><img src="landing-page/images/screenshot-home.png" width="230"><br><sub>今日查房</sub></td>
    <td align="center"><img src="landing-page/images/screenshot-recording.png" width="230"><br><sub>实时录音与转写</sub></td>
    <td align="center"><img src="landing-page/images/screenshot-record-edit.png" width="230"><br><sub>AI 生成病程</sub></td>
  </tr>
</table>

## 为什么做这个项目

住院部查房时，医生要同时完成问诊、查体、交代病情；查房结束后，再凭记忆补写病程记录。一份病程往往要花几十分钟，且容易遗漏关键信息。与此同时，医患沟通中的情绪升级、争吵等风险信号，也缺少客观、可回溯的记录。

WardRound AI 把「讯飞 iFLYBuds Nano+ 会议耳麦 + Android + 端侧多模型 + 云端 LLM」组合起来，重构一次查房的完整信息链路：

- **全程免手录音**：语音指令自动切分患者片段，医生不用掏手机
- **实时 ASR 转写**：查房结束即得到完整对话文本
- **四层冲突检测**：音量、文本、情感、声学事件融合，实时识别风险
- **一键生成病程**：DeepSeek 按 9 大字段输出规范化草稿，医生审核即可归档
- **本地优先**：患者、记录、转写、冲突事件全部落库，录音可逐条回听

## 核心功能

| 模块 | 能力 |
|---|---|
| 免手录音 | 语音指令「下一位 / 下一个 / 换一个」切分患者，「记录结束 / 查房结束」停止录音 |
| 实时转写 | 通过 Viaim SDK 接入讯飞 ASR，对话实时上屏 |
| 冲突检测 | 四层信号融合为 0–100 紧张度，四级预警：正常 / 关注 / 疑似 / 严重 |
| 患者匹配 | 按语音中的姓名、床号与预设患者列表模糊匹配，未识别片段标记为「未匹配患者」 |
| 病程生成 | DeepSeek 输出 9 大字段病程草稿，内置口语 → 医学术语归一化 |
| 记录回溯 | 患者时间线、按日期浏览、冲突事件列表与详情、原始录音回听 |
| 数据导出 | 支持 Markdown / TXT 通过系统分享面板导出 |
| 隐私设计 | 模型端侧推理，患者与查房数据本地 Room 存储 |

## 0.3.0 亮点

- **录音不中断**：录音期间启动 `RecordingService` 前台服务，切后台、锁屏继续录；录音中按返回键先停止并保存。
- **尾句不丢失**：停止录音后等待最终 ASR 回调再完成片段并落库，整段 final 覆盖而不是追加。
- **证据音频留存**：PCM 从 `cacheDir` 迁移到 `filesDir` 并转为 WAV，系统清理缓存不影响已保存录音，可逐条回放。
- **耳机诊断**：设置页展示凭证校验、已开通服务、文本流、设备校验、SPP、设备 MAC/SN、最近错误，并支持一键重连。
- **连接与音源**：升级 VisionHeadsetOpen `v1.1.0`，录音配置改为 `Auto`；耳机已连接时自动选择耳机音源。
- **安全清理**：只清理 `cache/pcm` 与 `cache/exports`，不再误删已保存录音。
- **新增能力**：讯飞云端 ASR、SparkChain ASR、手机麦克风录音、TTS 语音播报、病程模板管理。

## 产品流程

1. **选择患者**：首页患者卡片，左滑删除，顶部切换日期。
2. **连接耳机**：系统蓝牙配对 iFLYBuds Nano+，App 自动初始化 SPP 通道，显示电量与 ASR 状态。
3. **开始查房**：进入深色沉浸录音页，实时波形 + 紧张度指示（绿 / 琥珀 / 红）。
4. **冲突回溯**：点击时间轴告警节点，查看触发时刻、情绪曲线、声学事件、关键词与冲突等级。
5. **生成病程**：查房结束自动分段并匹配患者，DeepSeek 生成 9 字段草稿，逐条回听、修改、归档。

## 界面预览

<table>
  <tr>
    <td align="center"><img src="landing-page/images/screenshot-round-review.png" width="200"><br><sub>查房回顾</sub></td>
    <td align="center"><img src="landing-page/images/screenshot-conflict-list.png" width="200"><br><sub>冲突事件列表</sub></td>
    <td align="center"><img src="landing-page/images/screenshot-conflict-detail.png" width="200"><br><sub>冲突事件详情</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="landing-page/images/screenshot-patient-timeline.png" width="200"><br><sub>患者时间轴</sub></td>
    <td align="center"><img src="landing-page/images/screenshot-calendar.png" width="200"><br><sub>按日期浏览</sub></td>
    <td align="center"><img src="landing-page/images/screenshot-settings.png" width="200"><br><sub>系统设置</sub></td>
  </tr>
</table>

## 技术架构

端侧推理保证隐私与实时性，云端 LLM 负责生成质量，二者通过一次查房流程串起来：

```mermaid
flowchart LR
    A["讯飞 iFLYBuds Nano+<br/>三麦克风阵列 + ASR"] --> B["RecordingService<br/>Android 前台录音"]
    B --> C["实时转写<br/>讯飞 ASR"]
    B --> D["音量层<br/>RMS 滑动窗口"]
    C --> E["文本层<br/>ALBERT 语义分类"]
    B --> F["情感层<br/>emotion2vec"]
    B --> G["事件层<br/>PANNs CNN6"]
    D --> H["冲突融合引擎<br/>0-100 紧张度"]
    E --> H
    F --> H
    G --> H
    H --> I["四级预警<br/>正常 / 关注 / 疑似 / 严重"]
    C --> J["自动分段 + 患者匹配"]
    J --> K["DeepSeek<br/>9 字段病程草稿"]
    I --> L[("Room 本地数据库")]
    K --> L
```

## 四层冲突检测

| 层级 | 端侧模型 | 识别能力 | 体积 |
|---|---|---|---|
| 音量层 | RMS 滑动窗口 | 响度突变、持续高声 | 0 |
| 文本层 | ALBERT Chinese Tiny（TFLite） | 正常 / 投诉 / 威胁语义分类 | ~16 MB |
| 情感层 | emotion2vec（ONNX INT8） | 愤怒 / 焦虑 / 平静 / 激动 | ~86 MB |
| 事件层 | PANNs CNN6（TFLite） | 527 类声学事件：摔门、争吵、哭泣等 | ~20 MB |

四层结果加权融合为 0–100 的紧张度评分，四级阈值对应「正常 / 关注 / 疑似 / 严重」，并叠加时间窗口聚合与降噪去抖，避免单帧误报。

三个冲突检测模型均在设备端推理，PANNs 推理周期约 150 ms。推理失败时按「emotion2vec → 文本情绪」「PANNs → YAMNet → RMS」逐级兜底，在模型不可用时仍能降级运行。

## 技术栈

| 层级 | 技术 |
|---|---|
| 语言 | Kotlin 2.1.0 |
| UI | Jetpack Compose · Material3 · Navigation Compose |
| 依赖注入 | Hilt 2.53.1 |
| 本地存储 | Room 2.6.1（KSP） |
| 异步 | Kotlin Coroutines / Flow |
| 硬件接入 | Viaim VisionHeadsetOpen SDK v1.1.0（AAR） |
| 语音能力 | 讯飞云端 ASR · SparkChain（AAR） |
| 端侧推理 | TensorFlow Lite 2.16.1 · ONNX Runtime Android 1.23.2 |
| 网络 | OkHttp 4.12.0 · Gson 2.10.1 |
| UI 快照 | Paparazzi 1.3.5（历史截图生成，当前构建未启用） |
| 构建 | JDK 17 · Gradle 8.9 · AGP 8.13.0 · compileSdk 35 · minSdk 24 |

## 项目结构

```text
app/src/main/java/com/example/wardround/
├── data/          Room 数据库、DeepSeek 服务、Repository
├── domain/
│   ├── audio/     音量 / 情感 / 声学事件分类器
│   ├── analyzer/  四层冲突分析与融合引擎
│   └── recording/ 录音协调、ASR 处理、持久化
├── sdk/           Viaim 耳机连接、讯飞 / SparkChain ASR、TTS
├── di/            Hilt Module
└── ui/            Compose 页面（含病程模板管理）、复用组件与 Navigation

tools/             模型转换脚本（ALBERT / emotion2vec / PANNs → TFLite / ONNX）
landing-page/      产品落地页（HTML / CSS / JS，GitHub Pages / Vercel）
```

## 快速开始

### 环境要求

- JDK 17、Gradle 8.9、Android Gradle Plugin 8.13.0
- Android Studio Ladybug 或更高版本
- compileSdk / targetSdk 35，minSdk 24
- 一台 Android 真机 + 已通过系统蓝牙配对的讯飞 iFLYBuds Nano+

> 建议将项目放在纯 ASCII 路径下；中文路径可能导致 AGP 构建失败。

### 构建

```bash
git clone https://github.com/murasame9877/wardround-ai.git
cd wardround-ai
cp local.properties.example local.properties
```

在 `local.properties` 中填入：

```properties
sdk.dir=/path/to/Android/Sdk
DEEPSEEK_API_KEY=sk-...
VIAIM_APP_KEY=...
VIAIM_API_KEY=...
IFLYTEK_ASR_APP_ID=...
IFLYTEK_ASR_API_KEY=...
IFLYTEK_ASR_API_SECRET=...
```

然后：

```bash
./gradlew assembleDebug
```

`local.properties` 已被 `.gitignore` 排除，请勿提交真实密钥。

### 厂商 SDK AAR

仓库不包含 `app/libs/` 下的厂商二进制依赖（`VisionHeadsetOpen-v1.1.0.aar`、`SparkChain.aar`、`Codec.aar`）。请向 SDK 提供方获取后放入 `app/libs/`，`app/build.gradle.kts` 已按这些文件名引用。

### 模型文件

由于体积较大，`.tflite` / `.onnx` 模型未纳入版本库。首次运行前，需将以下文件放入 `app/src/main/assets/`：

- `panns_cnn6.tflite`
- `emotion2vec_int8.onnx`
- `albert_chinese_tiny.tflite`
- `albert_vocab.txt`
- `yamnet.tflite`（可选，旧版兼容兜底）

`tools/` 下提供了三个转换脚本：

```bash
python tools/convert_panns_tflite.py
python tools/convert_emotion2vec.py
python tools/convert_albert_tflite.py
```

### 权限

首次启动需授予：录音、蓝牙（`BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT`）、位置、通知。

## 版本与路线图

当前版本 **0.3.0**（2026-11-28）：

- **录音可靠性**：前台服务保活、尾句等待最终 ASR、返回键先保存
- **证据音频**：PCM → WAV，`filesDir` 留存，可逐条回放
- **耳机诊断**：凭证 / 服务 / 文本流 / 设备校验 / SPP / MAC / SN / 最近错误 / 一键重连
- **连接升级**：VisionHeadsetOpen v1.1.0，录音配置 `Auto`，自动选择耳机音源
- **新增能力**：讯飞云端 ASR、SparkChain ASR、手机麦克风录音、TTS、病程模板管理
- 0.2.0：四层模型升级（emotion2vec / ALBERT / PANNs）、UI 重构、构建优化

历史版本见 [CHANGELOG.md](CHANGELOG.md)。

后续方向：

- [ ] 耳机 GAIA 握手兼容性排查，覆盖更多 iFLYBuds 固件版本
- [ ] 采集临床场景数据，对 PANNs / emotion2vec / ALBERT 做领域微调
- [ ] 病程记录导出 DOCX / PDF
- [ ] 医患语音分离与说话人识别
- [ ] 云端同步与端到端加密（需单独取得用户同意）
- [ ] 多科室病程模板与个性化冲突阈值自学习

## 已知限制

- 部分 iFLYBuds Nano+ 在 SPP 连接成功后 GAIA 握手 `info` 为空，可能无法进入「耳机已就绪」状态，与固件版本兼容性有关。
- Viaim SDK 暂未开放通用提示音接口，冲突告警通过手机震动 + 听筒提示音实现。
- 线上演示部署于 GitHub Pages / Vercel，部分网络环境可能无法直接访问；可查看 `landing-page/` 目录或联系作者。
- 当前为课程作业原型，**未经医疗器械注册与临床验证，不可用于实际诊疗决策**。

## 团队

| 成员 | 学校 / 院系 | 分工 | 邮箱 |
|---|---|---|---|
| 陆思颖 | 清华大学 | 全部工程搭建 · 产品设计 · 落地页 | lusiying25@mails.tsinghua.edu.cn |
| 韦格格 | 北京航空航天大学 · 仪器科学与工程 | 项目展示 | wgg0638@buaa.edu.cn |

清华大学「数智健康医工交叉创新研究」2026 夏季课程

## 联系

- 陆思颖：lusiying25@mails.tsinghua.edu.cn
- 韦格格：wgg0638@buaa.edu.cn

## 许可

本项目为课程作业，暂未附开源许可证。代码与模型仅供学习交流，转载请注明出处；商用或二次分发请联系作者。
