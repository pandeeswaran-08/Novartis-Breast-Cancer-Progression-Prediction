package com.example.network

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

    @GET("health")
    suspend fun getHealth(): Response<ApiEnvelope<HealthData>>

    @GET("api/model/info")
    suspend fun getModelInfo(): Response<ApiEnvelope<ModelInfoDataDto>>

    @Multipart
    @POST("api/upload")
    suspend fun uploadDataset(
        @Part file: MultipartBody.Part,
    ): Response<ApiEnvelope<UploadValidationDataDto>>

    @POST("api/predict")
    suspend fun createPrediction(
        @Body request: PredictRequestDto,
    ): Response<ApiEnvelope<PredictionResultDataDto>>

    @GET("api/predictions/{predictionId}")
    suspend fun getPrediction(
        @Path("predictionId") predictionId: String,
    ): Response<ApiEnvelope<PredictionResultDataDto>>

    @DELETE("api/predictions/{predictionId}")
    suspend fun deletePrediction(
        @Path("predictionId") predictionId: String,
    ): Response<ApiEnvelope<Map<String, Any>>>
}
