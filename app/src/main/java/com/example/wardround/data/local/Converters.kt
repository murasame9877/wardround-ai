package com.example.wardround.data.local

import androidx.room.TypeConverter
import com.example.wardround.data.local.entity.*

class Converters {
    @TypeConverter
    fun toDiseaseType(value: String): DiseaseType = DiseaseType.valueOf(value)

    @TypeConverter
    fun fromDiseaseType(type: DiseaseType): String = type.name

    @TypeConverter
    fun toTensionLevel(value: String): TensionLevel = TensionLevel.valueOf(value)

    @TypeConverter
    fun fromTensionLevel(level: TensionLevel): String = level.name

    @TypeConverter
    fun toConflictStatus(value: String): ConflictStatus = ConflictStatus.valueOf(value)

    @TypeConverter
    fun fromConflictStatus(status: ConflictStatus): String = status.name

    @TypeConverter
    fun toRecordStatus(value: String): RecordStatus = RecordStatus.valueOf(value)

    @TypeConverter
    fun fromRecordStatus(status: RecordStatus): String = status.name
}