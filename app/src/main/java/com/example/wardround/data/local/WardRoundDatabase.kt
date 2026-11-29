package com.example.wardround.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.wardround.data.local.dao.*
import com.example.wardround.data.local.entity.*

@Database(
    entities = [
        PatientEntity::class,
        RoundRecordEntity::class,
        TranscriptSegmentEntity::class,
        ConflictEventEntity::class,
        MedicalRecordEntity::class,
        MedicalTemplateEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class WardRoundDatabase : RoomDatabase() {
    abstract fun patientDao(): PatientDao
    abstract fun roundRecordDao(): RoundRecordDao
    abstract fun transcriptSegmentDao(): TranscriptSegmentDao
    abstract fun conflictEventDao(): ConflictEventDao
    abstract fun medicalRecordDao(): MedicalRecordDao
    abstract fun medicalTemplateDao(): MedicalTemplateDao
}