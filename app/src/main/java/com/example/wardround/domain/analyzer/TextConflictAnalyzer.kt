package com.example.wardround.domain.analyzer

/**
 * 文本层：冲突关键词分析 + 语速检测
 */
object TextConflictAnalyzer {

    // ========== 轻度质疑：权重 0.3 ==========
    // 累计 ≥2 个命中才生效
    private val mildKeywords = listOf(
        // 疑问/质疑
        "为什么", "怎么还没", "上次不是说", "别人都",
        "到底", "能不能", "行不行", "什么意思", "搞什么",
        "怎么回事", "这不对吧", "你确定吗", "凭什么",
        "说清楚", "解释一下", "这合理吗", "有依据吗",
        "什么叫", "我不明白", "听不懂", "再说一遍",
        // 催促
        "快点", "等多久了", "还要多久", "太慢了",
        "效率太低", "磨蹭什么", "能不能快", "抓紧",
        "别耽误", "拖拖拉拉",
        // 轻度不满
        "不满意", "不好", "不对", "有问题",
        "有意见", "不像话", "说不过去", "无法接受",
        "接受不了", "不太合适", "这算什么", "就这",
        // 质疑专业性
        "会不会", "懂不懂", "你确定", "靠谱吗",
        "有没有看", "检查了吗", "查清楚了吗"
    )

    // ========== 中度不满：权重 0.6 ==========
    private val moderateKeywords = listOf(
        // 投诉相关
        "投诉", "举报", "反映情况", "向上级反映",
        "卫健委", "12345", "市长热线", "媒体", "记者",
        "电视台", "曝光", "曝光你们", "网上发",
        "发微博", "发抖音", "发朋友圈",
        // 质疑权威
        "你们怎么当医生的", "会不会看病", "什么水平",
        "有没有资质", "乱收费", "过度医疗", "误诊",
        "漏诊", "耽误病情", "延误治疗",
        // 找领导
        "找你们领导", "叫你们主任", "叫院长", "找院长",
        "找主任", "找负责人", "找管事的", "让你们院长来",
        // 要说法
        "要说法", "讨说法", "不给说法", "不罢休", "维权",
        "打官司", "起诉", "律师", "法律", "走法律程序",
        // 态度/服务
        "态度差", "服务差", "不负责", "不负责任",
        "敷衍", "推卸责任", "推来推去", "没人管",
        "不管不问", "不闻不问", "态度恶劣", "冷漠",
        "不尊重", "不把病人当人",
        // 其他中度
        "不讲理", "没道理", "不合规", "违规",
        "没有医德", "缺德", "不配当医生"
    )

    // ========== 重度威胁：权重 0.9 ==========
    private val severeKeywords = listOf(
        // 明确投诉/维权：临床场景已经是高风险信号
        "投诉", "举报", "找你们领导", "找院长", "找主任",
        "要说法", "讨说法", "维权", "曝光", "起诉", "报警",
        // 暴力威胁
        "打人", "打死", "打死你", "弄死你", "杀了你",
        "砍死", "捅死", "废了你", "打断你的腿",
        "揍你", "抽你", "扇你", "跟你拼了",
        // 医闹/破坏
        "医闹", "闹事", "砸了", "烧了", "同归于尽",
        "活腻了", "不想活了", "别想走", "堵门",
        "封门", "堵路", "拉横幅", "掀桌子",
        "不让你走", "出不去", "走不了",
        // 法律/报警
        "我告你去", "法院见", "报警", "派出所",
        "公安局", "抓起来", "坐牢", "判刑",
        "等着瞧", "你等着", "饶不了你", "不会放过你",
        // 赔偿/偿命
        "赔钱", "赔偿", "赔我", "赔命", "偿命",
        "一命抵一命", "要你命", "拿命来",
        // 极端
        "去死", "死定了", "活不了", "完了",
        "没有好下场", "不得好死"
    )

    // ========== 情绪锚点：权重 0.2（配合已有文本层分数）==========
    private val emotionKeywords = listOf(
        // 愤怒
        "气死", "气炸了", "火大", "忍无可忍", "受够了",
        "够了", "别说了", "闭嘴", "滚", "滚蛋",
        "放屁", "胡说", "胡说八道", "扯淡", "瞎说",
        "乱说", "满嘴", "屁话", "废话",
        // 绝望
        "完了", "没救了", "活不了", "死了算了",
        "没办法", "无助", "绝望", "没希望",
        // 委屈
        "冤枉", "委屈", "欺负人", "欺负", "不公平",
        "天理难容", "没天理", "欺人太甚",
        // 失望/不满
        "烦死了", "受不了", "白花钱", "骗人", "害人",
        "太差", "垃圾", "什么玩意", "坑人", "打水漂",
        "白来", "白跑一趟", "真后悔", "早知道",
        "太坑了", "太黑了", "黑心", "无良"
    )

    data class TextAnalysisResult(
        val score: Float,           // 0-1
        val keywordsHit: List<String>,
        val speedScore: Float,      // 语速突升 0-1
        val interruptionScore: Float // 打断频率 0-1
    )

    private var lastTextTimestamp = 0L
    private var charCount = 0
    private var normalSpeed = 3.0f  // 正常语速 字/秒 基线

    fun analyze(text: String, isFinal: Boolean, timestamp: Long): TextAnalysisResult {
        val keywordsHit = mutableListOf<String>()
        var keywordScore = 0f

        // 检测关键词
        for (kw in severeKeywords) {
            if (text.contains(kw)) {
                keywordsHit.add(kw)
                keywordScore = maxOf(keywordScore, 0.9f)
            }
        }
        var moderateCount = 0
        for (kw in moderateKeywords) {
            if (text.contains(kw)) {
                keywordsHit.add(kw)
                moderateCount++
            }
        }
        if (moderateCount > 0) {
            // 多个中度词累计，避免“投诉+找院长+要说法”仍只有 0.6
            val moderateScore = (0.6f + 0.1f * (moderateCount - 1)).coerceAtMost(0.85f)
            keywordScore = maxOf(keywordScore, moderateScore)
        }
        var mildCount = 0
        for (kw in mildKeywords) {
            if (text.contains(kw)) {
                keywordsHit.add(kw)
                mildCount++
            }
        }
        if (mildCount >= 2) keywordScore = maxOf(keywordScore, 0.3f)

        for (kw in emotionKeywords) {
            if (text.contains(kw)) {
                keywordsHit.add(kw)
                keywordScore = (keywordScore + 0.08f).coerceAtMost(1f)
            }
        }

        // 语速检测
        val speedScore = if (isFinal && lastTextTimestamp > 0) {
            val duration = (timestamp - lastTextTimestamp) / 1000f
            val speed = text.length.toFloat() / duration.coerceAtLeast(0.1f)
            if (normalSpeed < 1.0f) normalSpeed = speed
            val ratio = (speed / normalSpeed).coerceAtMost(3f)
            normalSpeed = normalSpeed * 0.9f + speed * 0.1f
            when {
                ratio < 1.5f -> 0f
                ratio < 2.5f -> (ratio - 1.5f) * 0.5f
                else -> 1f
            }
        } else 0f

        charCount += text.length
        lastTextTimestamp = timestamp

        return TextAnalysisResult(
            score = keywordScore,
            keywordsHit = keywordsHit,
            speedScore = speedScore,
            interruptionScore = 0f  // MVP阶段暂不实现打断检测
        )
    }

    fun mergeWithSemantic(keywordResult: TextAnalysisResult, semanticResult: TextSemanticAnalyzer.SemanticResult?): TextAnalysisResult {
        if (semanticResult == null) return keywordResult
        // 语义分数与关键词分数取最大值，互补增强
        val mergedScore = maxOf(keywordResult.score, semanticResult.conflictScore)
        return keywordResult.copy(score = mergedScore)
    }

    fun reset() {
        lastTextTimestamp = 0L
        charCount = 0
        normalSpeed = 3.0f
    }
}