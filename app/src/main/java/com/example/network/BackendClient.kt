package com.example.network

import com.example.config.ApiConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import okio.BufferedSink
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class ProgressRequestBody(
    private val bytes: ByteArray,
    private val contentType: MediaType?,
    private val onProgress: (Float) -> Unit,
) : RequestBody() {

    override fun contentType(): MediaType? = contentType

    override fun contentLength(): Long = bytes.size.toLong()

    override fun writeTo(sink: BufferedSink) {
        val total = bytes.size.coerceAtLeast(1)
        var uploaded = 0
        val chunkSize = 8192
        while (uploaded < bytes.size) {
            val count = minOf(chunkSize, bytes.size - uploaded)
            sink.write(bytes, uploaded, count)
            uploaded += count
            onProgress(uploaded.toFloat() / total.toFloat())
        }
    }
}

object BackendClient {

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val errorAdapter = moshi.adapter(ApiErrorResponse::class.java)

    private val okHttpClient: OkHttpClient by lazy {
        val logger = HttpLoggingInterceptor().apply {
            // Only log request/response lines, never patient dataset payloads
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(ApiConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(ApiConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(ApiConfig.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(logger)
            .build()
    }

    @Volatile
    private var cachedUrl: String? = null

    @Volatile
    private var cachedService: BackendApiService? = null

    fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    fun getService(rawBaseUrl: String = ApiConfig.BASE_URL): BackendApiService {
        val normalized = normalizeBaseUrl(rawBaseUrl)
        val existing = cachedService
        if (existing != null && cachedUrl == normalized) {
            return existing
        }
        synchronized(this) {
            val doubleCheck = cachedService
            if (doubleCheck != null && cachedUrl == normalized) {
                return doubleCheck
            }
            val retrofit = Retrofit.Builder()
                .baseUrl(normalized)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
            val created = retrofit.create(BackendApiService::class.java)
            cachedUrl = normalized
            cachedService = created
            return created
        }
    }

    fun createMultipartFilePart(
        fileName: String,
        rawBytes: ByteArray,
        onProgress: (Float) -> Unit,
    ): MultipartBody.Part {
        val mediaType = when {
            fileName.endsWith(".xlsx", ignoreCase = true) ->
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet".toMediaTypeOrNull()
            fileName.endsWith(".xls", ignoreCase = true) ->
                "application/vnd.ms-excel".toMediaTypeOrNull()
            else -> "text/csv".toMediaTypeOrNull()
        }
        val body = ProgressRequestBody(rawBytes, mediaType, onProgress)
        return MultipartBody.Part.createFormData("file", fileName, body)
    }

    fun parseError(response: Response<*>): ApiErrorResponse {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull()
        if (!raw.isNullOrBlank()) {
            runCatching { errorAdapter.fromJson(raw) }.getOrNull()?.let { return it }
        }
        return ApiErrorResponse(
            success = false,
            message = "Unable to complete request (status ${response.code()})",
            errorCode = "HTTP_${response.code()}",
            details = emptyList(),
        )
    }
}
