package com.example.wardround.data.local.entity

import androidx.compose.ui.graphics.Color
import com.example.wardround.ui.theme.Secondary
import com.example.wardround.ui.theme.Success
import com.example.wardround.ui.theme.Warning

val RecordStatus.bgColor: Color
    get() = when (this) {
        RecordStatus.DRAFT -> Warning.copy(alpha = 0.12f)
        RecordStatus.EDITED -> Secondary.copy(alpha = 0.12f)
        RecordStatus.CONFIRMED -> Success.copy(alpha = 0.12f)
    }

val RecordStatus.textColor: Color
    get() = when (this) {
        RecordStatus.DRAFT -> Warning
        RecordStatus.EDITED -> Secondary
        RecordStatus.CONFIRMED -> Success
    }

val RecordStatus.label: String
    get() = when (this) {
        RecordStatus.DRAFT -> "草稿"
        RecordStatus.EDITED -> "已编辑"
        RecordStatus.CONFIRMED -> "已确认"
    }