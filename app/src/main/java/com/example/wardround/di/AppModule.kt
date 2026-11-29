package com.example.wardround.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.wardround.data.local.WardRoundDatabase
import com.example.wardround.data.local.dao.*
import com.example.wardround.data.repository.ConflictRepository
import com.example.wardround.data.repository.MedicalTemplateRepository
import com.example.wardround.data.repository.PatientRepository
import com.example.wardround.data.repository.RoundRepository
import com.example.wardround.sdk.HeadsetManager
import com.example.wardround.sdk.SystemSpeechRecognizer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * v3 → v4: 新增 medical_templates 表（病历模板）
     */
    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS medical_templates (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    diseaseType TEXT NOT NULL,
                    fieldNames TEXT NOT NULL DEFAULT '',
                    templateContent TEXT NOT NULL,
                    isPreset INTEGER NOT NULL DEFAULT 0,
                    createdAt INTEGER NOT NULL
                )
            """.trimIndent())
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WardRoundDatabase {
        return Room.databaseBuilder(
            context,
            WardRoundDatabase::class.java,
            "ward_round.db"
        ).addMigrations(MIGRATION_3_4).build()
    }

    @Provides
    fun providePatientDao(db: WardRoundDatabase): PatientDao = db.patientDao()

    @Provides
    fun provideRoundRecordDao(db: WardRoundDatabase): RoundRecordDao = db.roundRecordDao()

    @Provides
    fun provideTranscriptSegmentDao(db: WardRoundDatabase): TranscriptSegmentDao = db.transcriptSegmentDao()

    @Provides
    fun provideConflictEventDao(db: WardRoundDatabase): ConflictEventDao = db.conflictEventDao()

    @Provides
    fun provideMedicalRecordDao(db: WardRoundDatabase): MedicalRecordDao = db.medicalRecordDao()

    @Provides
    fun provideMedicalTemplateDao(db: WardRoundDatabase): MedicalTemplateDao = db.medicalTemplateDao()

    @Provides
    @Singleton
    fun providePatientRepository(dao: PatientDao): PatientRepository = PatientRepository(dao)

    @Provides
    @Singleton
    fun provideRoundRepository(
        roundRecordDao: RoundRecordDao,
        transcriptSegmentDao: TranscriptSegmentDao,
        medicalRecordDao: MedicalRecordDao,
        conflictEventDao: ConflictEventDao
    ): RoundRepository = RoundRepository(
        roundRecordDao,
        transcriptSegmentDao,
        medicalRecordDao,
        conflictEventDao
    )

    @Provides
    @Singleton
    fun provideConflictRepository(dao: ConflictEventDao): ConflictRepository = ConflictRepository(dao)

    @Provides
    @Singleton
    fun provideMedicalTemplateRepository(dao: MedicalTemplateDao): MedicalTemplateRepository = MedicalTemplateRepository(dao)

    @Provides
    @Singleton
    fun provideHeadsetManager(@ApplicationContext context: Context): HeadsetManager = HeadsetManager(context)

    @Provides
    @Singleton
    fun provideSystemSpeechRecognizer(@ApplicationContext context: Context): SystemSpeechRecognizer = SystemSpeechRecognizer(context)
}