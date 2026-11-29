package com.example.wardround.domain.recording

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

interface FileService {
    fun createPcmFilePath(): String
    fun getPcmDirectory(): File
}

@Singleton
class FileServiceImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : FileService {

    override fun createPcmFilePath(): String {
        val pcmDir = getPcmDirectory()
        if (!pcmDir.exists()) {
            pcmDir.mkdirs()
        }
        val timestamp = System.currentTimeMillis()
        return "${pcmDir.absolutePath}/record_$timestamp.pcm"
    }

    override fun getPcmDirectory(): File {
        return File(context.filesDir, "recordings")
    }
}