package com.example.wardround.di

import com.example.wardround.domain.recording.*
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RecordingModule {

    @Binds
    @Singleton
    abstract fun bindFileService(impl: FileServiceImpl): FileService

    @Binds
    @Singleton
    abstract fun bindConflictService(impl: ConflictServiceImpl): ConflictService

    @Binds
    @Singleton
    abstract fun bindAsrProcessor(impl: AsrProcessorImpl): AsrProcessor

    @Binds
    @Singleton
    abstract fun bindPersistenceService(impl: PersistenceServiceImpl): PersistenceService

    @Binds
    @Singleton
    abstract fun bindRecordingCoordinator(impl: RecordingCoordinatorImpl): RecordingCoordinator
}