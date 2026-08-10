package com.example.wardround.data.repository

import com.example.wardround.data.local.dao.PatientDao
import com.example.wardround.data.local.entity.DiseaseType
import com.example.wardround.data.local.entity.PatientEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PatientRepository @Inject constructor(
    private val patientDao: PatientDao
) {
    fun getAllActive(): Flow<List<PatientEntity>> = patientDao.getAllActive()

    suspend fun getAllActiveSync(): List<PatientEntity> = patientDao.getAllActiveSync()

    suspend fun getById(id: Long): PatientEntity? = patientDao.getById(id)

    suspend fun search(query: String): List<PatientEntity> = patientDao.search(query)

    suspend fun addPatient(
        name: String,
        gender: String = "",
        birthDate: String = "",
        medicalRecordNumber: String = "",
        admissionDiagnosis: String = "",
        diseaseType: DiseaseType,
        bedNumber: String = "",
        attendingPhysician: String = "",
        admissionCondition: String = "",
        medicalRecordFilePath: String = ""
    ): Long {
        val patient = PatientEntity(
            name = name,
            gender = gender,
            birthDate = birthDate,
            medicalRecordNumber = medicalRecordNumber,
            admissionDiagnosis = admissionDiagnosis,
            diseaseType = diseaseType,
            bedNumber = bedNumber,
            attendingPhysician = attendingPhysician,
            admissionCondition = admissionCondition,
            medicalRecordFilePath = medicalRecordFilePath
        )
        return patientDao.insert(patient)
    }

    suspend fun updatePatient(patient: PatientEntity) = patientDao.update(patient)

    suspend fun deactivatePatient(id: Long) = patientDao.deactivate(id)
}