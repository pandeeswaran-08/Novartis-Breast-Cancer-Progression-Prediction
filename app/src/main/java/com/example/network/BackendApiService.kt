package com.example.network

import com.example.config.ApiConfig
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface BackendApiService {

    @GET(ApiConfig.Endpoints.HEALTH)
    suspend fun getHealth(): Response<ApiEnvelope<HealthData>>

    @GET(ApiConfig.Endpoints.MODEL_INFO)
    suspend fun getModelInfo(): Response<ApiEnvelope<ModelInfoDataDto>>

    @Multipart
    @POST(ApiConfig.Endpoints.UPLOAD)
    suspend fun uploadDataset(
        @Part file: MultipartBody.Part,
    ): Response<ApiEnvelope<UploadValidationDataDto>>

    @POST(ApiConfig.Endpoints.PREDICT)
    suspend fun createPrediction(
        @Body request: PredictRequestDto,
    ): Response<ApiEnvelope<PredictionResultDataDto>>

    @GET(ApiConfig.Endpoints.PREDICTION_BY_ID)
    suspend fun getPrediction(
        @Path("predictionId") predictionId: String,
    ): Response<ApiEnvelope<PredictionResultDataDto>>

    @DELETE(ApiConfig.Endpoints.PREDICTION_BY_ID)
    suspend fun deletePrediction(
        @Path("predictionId") predictionId: String,
    ): Response<ApiEnvelope<Map<String, Any>>>
}
