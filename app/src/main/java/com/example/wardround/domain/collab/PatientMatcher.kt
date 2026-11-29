package com.example.wardround.domain.collab

import com.example.wardround.data.local.entity.PatientEntity

/**
 * 患者匹配的公共实现。
 *
 * 原先 HomeViewModel 内部有一套姓名/床号匹配，这里抽出来给语音查询和协作原型共用，
 * 避免两个入口对同一句话得到不同患者。
 */
object PatientMatcher {

    fun match(text: String, patients: List<PatientEntity>): PatientEntity? {
        val bedText = Regex("([0-9一二三四五六七八九十两]+)\\s*号?床")
            .find(text)?.groupValues?.get(1)
        val bed = bedText?.let(::chineseNumberToInt)
        if (bed != null) {
            patients.firstOrNull { it.bedNumber.trim() == bed.toString() }?.let { return it }
        }
        return patients.firstOrNull { it.name.isNotBlank() && text.contains(it.name) }
    }

    fun chineseNumberToInt(value: String): Int? {
        value.toIntOrNull()?.let { return it }
        val digits = mapOf(
            '一' to 1, '二' to 2, '三' to 3, '四' to 4, '五' to 5,
            '六' to 6, '七' to 7, '八' to 8, '九' to 9, '两' to 2
        )
        if (value == "十") return 10
        if (value.length == 2 && value[0] == '十') return 10 + (digits[value[1]] ?: return null)
        if (value.length == 2 && value[1] == '十') return (digits[value[0]] ?: return null) * 10
        if (value.length == 3 && value[1] == '十') {
            val tens = digits[value[0]] ?: return null
            val ones = digits[value[2]] ?: return null
            return tens * 10 + ones
        }
        val first = value.firstOrNull() ?: return null
        return digits[first]
    }
}
