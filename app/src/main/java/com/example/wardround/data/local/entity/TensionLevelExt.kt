package com.example.wardround.data.local.entity

import androidx.compose.ui.graphics.Color
import com.example.wardround.ui.theme.TensionAttention
import com.example.wardround.ui.theme.TensionNormal
import com.example.wardround.ui.theme.TensionSevere
import com.example.wardround.ui.theme.TensionSuspected

val TensionLevel.color: Color
    get() = when (this) {
        TensionLevel.NORMAL -> TensionNormal
        TensionLevel.ATTENTION -> TensionAttention
        TensionLevel.SUSPECTED -> TensionSuspected
        TensionLevel.SEVERE -> TensionSevere
    }

val TensionLevel.label: String
    get() = when (this) {
        TensionLevel.NORMAL -> "正常"
        TensionLevel.ATTENTION -> "关注"
        TensionLevel.SUSPECTED -> "疑似冲突"
        TensionLevel.SEVERE -> "严重冲突"
    }