package com.example.wardround.data.local.dao

import androidx.room.*
import com.example.wardround.data.local.entity.DiseaseType
import com.example.wardround.data.local.entity.MedicalTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicalTemplateDao {
    @Query("SELECT * FROM medical_templates ORDER BY isPreset DESC, createdAt DESC")
    fun getAll(): Flow<List<MedicalTemplateEntity>>

    @Query("SELECT * FROM medical_templates ORDER BY isPreset DESC, createdAt DESC")
    suspend fun getAllSync(): List<MedicalTemplateEntity>

    @Query("SELECT * FROM medical_templates WHERE diseaseType = :diseaseType ORDER BY isPreset DESC, createdAt DESC")
    fun getByDiseaseType(diseaseType: DiseaseType): Flow<List<MedicalTemplateEntity>>

    @Query("SELECT * FROM medical_templates WHERE diseaseType = :diseaseType ORDER BY isPreset DESC, createdAt DESC")
    suspend fun getByDiseaseTypeSync(diseaseType: DiseaseType): List<MedicalTemplateEntity>

    @Query("SELECT * FROM medical_templates WHERE id = :id")
    suspend fun getById(id: Long): MedicalTemplateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: MedicalTemplateEntity): Long

    @Update
    suspend fun update(template: MedicalTemplateEntity)

    @Delete
    suspend fun delete(template: MedicalTemplateEntity)

    @Query("DELETE FROM medical_templates WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM medical_templates WHERE diseaseType = :diseaseType AND isPreset = 1")
    suspend fun countPresetsByType(diseaseType: DiseaseType): Int
}