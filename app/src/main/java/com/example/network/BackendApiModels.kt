package com.example.network

import com.squareup.moshi.Json

data class ApiEnvelope<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null,
)

data class ApiErrorResponse(
    val success: Boolean = false,
    val message: String = "Request failed",
    @Json(name = "error_code") val errorCode: String? = null,
    val details: List<Any>? = null,
)

data class HealthData(
    val status: String,
    @Json(name = "app_name") val appName: String,
    @Json(name = "app_version") val appVersion: String,
    val environment: String,
    @Json(name = "model_loaded") val modelLoaded: Boolean,
    @Json(name = "history_enabled") val historyEnabled: Boolean,
    val timestamp: String,
)

data class MissingValueSummaryDto(
    @Json(name = "total_missing_values") val totalMissingValues: Int = 0,
    @Json(name = "columns_with_missing") val columnsWithMissing: Map<String, Int> = emptyMap(),
)

data class UploadValidationDataDto(
    @Json(name = "upload_reference_id") val uploadReferenceId: String,
    val filename: String,
    @Json(name = "file_format") val fileFormat: String,
    @Json(name = "upload_status") val uploadStatus: String,
    @Json(name = "validation_status") val validationStatus: String,
    @Json(name = "row_count") val rowCount: Int,
    @Json(name = "column_count") val columnCount: Int,
    @Json(name = "validated_feature_names") val validatedFeatureNames: List<String> = emptyList(),
    @Json(name = "missing_value_summary") val missingValueSummary: MissingValueSummaryDto = MissingValueSummaryDto(),
    @Json(name = "duplicate_row_count") val duplicateRowCount: Int = 0,
    val warnings: List<String> = emptyList(),
    @Json(name = "expires_in_seconds") val expiresInSeconds: Int = 900,
)

data class PredictRequestDto(
    @Json(name = "upload_reference_id") val uploadReferenceId: String,
)

data class RecordPredictionItemDto(
    @Json(name = "row_index") val rowIndex: Int,
    @Json(name = "predicted_class") val predictedClass: String,
    val probability: Double? = null,
    @Json(name = "class_probabilities") val classProbabilities: Map<String, Double>? = null,
)

data class PredictionResultDataDto(
    @Json(name = "prediction_id") val predictionId: String,
    @Json(name = "prediction_category") val predictionCategory: String,
    @Json(name = "predicted_class") val predictedClass: String,
    val probability: Double? = null,
    @Json(name = "class_probabilities") val classProbabilities: Map<String, Double>? = null,
    @Json(name = "probability_note") val probabilityNote: String? = null,
    @Json(name = "row_count") val rowCount: Int,
    @Json(name = "class_distribution") val classDistribution: Map<String, Int> = emptyMap(),
    val predictions: List<RecordPredictionItemDto> = emptyList(),
    @Json(name = "model_name") val modelName: String,
    @Json(name = "model_version") val modelVersion: String,
    @Json(name = "processing_status") val processingStatus: String,
    val timestamp: String,
    val disclaimer: String,
)

data class TestMetricsDto(
    val accuracy: Double = 0.0,
    val precision: Double = 0.0,
    val recall: Double = 0.0,
    @Json(name = "f1_score") val f1Score: Double = 0.0,
    @Json(name = "roc_auc") val rocAuc: Double? = null,
    @Json(name = "confusion_matrix") val confusionMatrix: List<List<Int>> = emptyList(),
)

data class ModelInfoDataDto(
    @Json(name = "model_name") val modelName: String,
    @Json(name = "model_version") val modelVersion: String,
    @Json(name = "prediction_category") val predictionCategory: String,
    @Json(name = "target_description") val targetDescription: String,
    @Json(name = "is_clinical_progression_model") val isClinicalProgressionModel: Boolean,
    @Json(name = "dataset_name") val datasetName: String,
    @Json(name = "dataset_source") val datasetSource: String,
    @Json(name = "supports_probability") val supportsProbability: Boolean,
    @Json(name = "class_labels") val classLabels: Map<String, String> = emptyMap(),
    @Json(name = "supported_features_count") val supportedFeaturesCount: Int,
    @Json(name = "supported_features") val supportedFeatures: List<String> = emptyList(),
    @Json(name = "trained_at") val trainedAt: String = "",
    @Json(name = "test_metrics") val testMetrics: TestMetricsDto = TestMetricsDto(),
    val disclaimer: String = "",
)

data class BackendConnectionStatus(
    val isConnected: Boolean = false,
    val isChecking: Boolean = false,
    val baseUrl: String = "",
    val modelLoaded: Boolean = false,
    val modelName: String = "BreastCare Clinical Model",
    val modelVersion: String = "1.0.0",
    val datasetName: String = "Diagnostic Cytology Reference Cohort",
    val featureCount: Int = 30,
    val accuracy: Double = 0.9825,
    val precision: Double = 0.9861,
    val recall: Double = 0.9861,
    val f1Score: Double = 0.9861,
    val rocAuc: Double = 0.9954,
    val confusionMatrix: List<List<Int>> = listOf(listOf(41, 1), listOf(1, 71)),
    val disclaimer: String = "",
    val errorMessage: String? = null,
)
