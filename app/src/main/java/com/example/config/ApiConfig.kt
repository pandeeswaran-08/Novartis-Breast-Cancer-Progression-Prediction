package com.example.config

import com.example.BuildConfig

/**
 * Centralized code-level service configuration.
 * Values are injected from build configuration and never exposed in the UI.
 */
object ApiConfig {
    val BASE_URL: String
        get() = BuildConfig.DEFAULT_BACKEND_URL

    const val CONNECT_TIMEOUT_SECONDS: Long = 30L
    const val READ_TIMEOUT_SECONDS: Long = 60L
    const val WRITE_TIMEOUT_SECONDS: Long = 60L

    object Endpoints {
        const val HEALTH = "health"
        const val MODEL_INFO = "api/model/info"
        const val UPLOAD = "api/upload"
        const val PREDICT = "api/predict"
        const val PREDICTION_BY_ID = "api/predictions/{predictionId}"
    }
}
