package com.example

import com.example.data.SampleDatasets
import com.example.network.ApiEnvelope
import com.example.network.BackendClient
import com.example.network.PredictionResultDataDto
import com.example.network.UploadValidationDataDto
import com.squareup.moshi.Types
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackendClientTest {

    @Test
    fun normalizeBaseUrl_addsSchemeAndTrailingSlash() {
        assertEquals("http://10.0.2.2:8000/", BackendClient.normalizeBaseUrl("10.0.2.2:8000"))
        assertEquals("https://api.example.com/", BackendClient.normalizeBaseUrl("https://api.example.com"))
    }

    @Test
    fun moshiParsesUploadAndPredictionEnvelopes() {
        val uploadType = Types.newParameterizedType(ApiEnvelope::class.java, UploadValidationDataDto::class.java)
        val uploadAdapter = BackendClient.moshi.adapter<ApiEnvelope<UploadValidationDataDto>>(uploadType)
        val uploadJson = """
            {
              "success": true,
              "message": "Dataset uploaded and validated successfully",
              "data": {
                "upload_reference_id": "11111111-1111-1111-1111-111111111111",
                "filename": "wdbc_sample_dataset.csv",
                "file_format": "CSV",
                "upload_status": "uploaded",
                "validation_status": "valid",
                "row_count": 5,
                "column_count": 30,
                "validated_feature_names": ["mean_radius", "mean_texture"],
                "missing_value_summary": {"total_missing_values": 0, "columns_with_missing": {}},
                "duplicate_row_count": 0,
                "warnings": [],
                "expires_in_seconds": 900
              }
            }
        """.trimIndent()
        val parsedUpload = uploadAdapter.fromJson(uploadJson)
        assertNotNull(parsedUpload)
        assertTrue(parsedUpload!!.success)
        assertEquals(5, parsedUpload.data!!.rowCount)

        val predType = Types.newParameterizedType(ApiEnvelope::class.java, PredictionResultDataDto::class.java)
        val predAdapter = BackendClient.moshi.adapter<ApiEnvelope<PredictionResultDataDto>>(predType)
        val predJson = """
            {
              "success": true,
              "message": "Prediction completed",
              "data": {
                "prediction_id": "22222222-2222-2222-2222-222222222222",
                "prediction_category": "diagnostic_classification_demo",
                "predicted_class": "malignant",
                "probability": null,
                "row_count": 5,
                "class_distribution": {"malignant": 3, "benign": 2},
                "predictions": [
                  {"row_index": 0, "predicted_class": "malignant", "probability": 0.99}
                ],
                "model_name": "LogisticRegression",
                "model_version": "1.0.0",
                "processing_status": "completed",
                "timestamp": "2026-12-18T09:00:00Z",
                "disclaimer": "Prototype only."
              }
            }
        """.trimIndent()
        val parsedPred = predAdapter.fromJson(predJson)
        assertNotNull(parsedPred)
        assertEquals("malignant", parsedPred!!.data!!.predictedClass)
        assertEquals("LogisticRegression", parsedPred.data!!.modelName)
    }

    @Test
    fun wdbcSampleCsvHas30FeaturesAnd5Rows() {
        val lines = SampleDatasets.WDBC_SAMPLE_CSV.lines().filter { it.isNotBlank() }
        assertEquals(6, lines.size)
        assertEquals(30, lines.first().split(",").size)
    }
}
