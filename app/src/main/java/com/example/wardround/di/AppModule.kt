package com.example.wardround.di

import android.content.Context
import androidx.room.Room
import com.example.wardround.data.local.WardRoundDatabase
import com.example.wardround.data.local.dao.*
import com.example.wardround.data.repository.ConflictRepository
import com.example.wardround.data.repository.PatientRepository
import com.example.wardround.data.repository.RoundRepository
import com.example.wardround.sdk.HeadsetManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WardRoundDatabase {
        return Room.databaseBuilder(
            context,
            WardRoundDatabase::class.java,
            "ward_round.db"
        ).fallbackToDestructiveMigration().build()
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
    @Singleton
    fun providePatientRepository(dao: PatientDao): PatientRepository = PatientRepository(dao)

    @Provides
    @Singleton
    fun provideRoundRepository(
        roundRecordDao: RoundRecordDao,
        transcriptSegmentDao: TranscriptSegmentDao,
        medicalRecordDao: MedicalRecordDao
    ): RoundRepository = RoundRepository(roundRecordDao, transcriptSegmentDao, medicalRecordDao)

    @Provides
    @Singleton
    fun provideConflictRepository(dao: ConflictEventDao): ConflictRepository = ConflictRepository(dao)

    @Provides
    @Singleton
    fun provideHeadsetManager(@ApplicationContext context: Context): HeadsetManager = HeadsetManager(context)
}