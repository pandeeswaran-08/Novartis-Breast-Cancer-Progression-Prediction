package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val salt: String,
    val consentAccepted: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "datasets")
data class DatasetEntity(
    @PrimaryKey val id: String,
    val userId: Long,
    val fileName: String,
    val fileFormat: String,
    val fileSizeBytes: Long,
    val sha256Hash: String,
    val rowCount: Int,
    val columnCount: Int,
    val detectedFeaturesJson: String,
    val previewRowsJson: String,
    val allRowsJson: String,
    val isValid: Boolean,
    val matchedFeaturesCount: Int,
    val requiredFeaturesCount: Int,
    val unsupportedColumnsCount: Int,
    val missingValuesCount: Int,
    val duplicateIdsCount: Int,
    val invalidTypesCount: Int,
    val missingColumnsJson: String,
    val qualityIssuesJson: String,
    val backendReferenceId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "prediction_records")
data class PredictionRecordEntity(
    @PrimaryKey val id: String,
    val userId: Long,
    val datasetId: String,
    val datasetName: String,
    val recordCount: Int,
    val noProgressionCount: Int,
    val progressionCount: Int,
    val overallOutcome: String,
    val primaryPatientId: String,
    val primaryProbabilityPct: Double,
    val modelVersion: String,
    val rocAuc: Double,
    val f1Score: Double,
    val topContributionsSummary: String,
    val displayDate: String,
    val modelName: String = "RF-Calibrated",
    val disclaimer: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "patient_predictions")
data class PatientPredictionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val predictionId: String,
    val patientId: String,
    val age: Int,
    val tumourSizeMm: Double,
    val erStatus: String,
    val prStatus: String,
    val her2Status: String,
    val lymphNodes: Int,
    val histologicGrade: Int,
    val ki67Index: Double,
    val probabilityPct: Double,
    val outcome: String,
    val contributionsJson: String,
)
