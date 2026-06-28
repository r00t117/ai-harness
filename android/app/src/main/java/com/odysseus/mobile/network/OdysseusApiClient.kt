package com.odysseus.mobile.network

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.odysseus.mobile.utils.AppError
import com.odysseus.mobile.utils.ErrorHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

data class OdysseusConfig(
    val host: String = "127.0.0.1",
    val port: Int = 7000,
    val apiKey: String = "",
    val useHttps: Boolean = false,
    val useVpn: Boolean = false
)

data class ChatMessage(
    val role: String,
    val content: String
)

data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val stream: Boolean = false
)

data class ChatResponse(
    val id: String,
    val choices: List<Choice>,
    val usage: Usage? = null
)

data class Choice(
    val index: Int,
    val message: ChatMessage,
    val finish_reason: String
)

data class Usage(
    val prompt_tokens: Int,
    val completion_tokens: Int,
    val total_tokens: Int
)

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val exception: Exception? = null) : ApiResult<Nothing>()
    object Loading : ApiResult<Nothing>()
}

class OdysseusApiClient(private val config: OdysseusConfig) {
    private val client = HttpClient.sharedClient.newBuilder().build()

    private val gson = Gson()
    private val jsonMediaType = "application/json".toMediaType()

    private fun getBaseUrl(): String {
        val protocol = if (config.useHttps) "https" else "http"
        return "$protocol://${config.host}:${config.port}"
    }

    private fun getHeaders(): Headers {
        return Headers.Builder()
            .add("Content-Type", "application/json")
            .apply {
                if (config.apiKey.isNotEmpty()) {
                    add("Authorization", "Bearer ${config.apiKey}")
                }
            }
            .build()
    }

    suspend fun healthCheck(): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("${getBaseUrl()}/health")
                .headers(getHeaders())
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    ApiResult.Success(true)
                } else {
                    val error = when (response.code) {
                        401 -> AppError.ConfigurationError("Authentication failed. Check your API key.")
                        403 -> AppError.ConfigurationError("Access denied. Check your permissions.")
                        404 -> AppError.ConfigurationError("Server endpoint not found. Check your configuration.")
                        500 -> AppError.NetworkError("Server error. Please try again later.")
                        else -> AppError.NetworkError("Health check failed: ${response.code}")
                    }
                    ApiResult.Error(error.message, error.cause)
                }
            }
        } catch (e: Exception) {
            val appError = ErrorHandler.handleException(e)
            ApiResult.Error(appError.message, appError.cause)
        }
    }

    suspend fun getModels(): ApiResult<List<String>> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("${getBaseUrl()}/v1/models")
                .headers(getHeaders())
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string()

                if (response.isSuccessful && responseBody != null) {
                    val json = gson.fromJson(responseBody, JsonObject::class.java)
                    val data = json.getAsJsonArray("data")
                    val models = data?.mapNotNull { el ->
                        el.asJsonObject.get("id")?.takeUnless { it.isJsonNull }?.asString
                    }.orEmpty()
                    ApiResult.Success(models)
                } else {
                    val error = when (response.code) {
                        401 -> AppError.ConfigurationError("Authentication failed. Check your API key.")
                        403 -> AppError.ConfigurationError("Access denied. Check your permissions.")
                        else -> AppError.NetworkError("Failed to get models: ${response.code}")
                    }
                    ApiResult.Error(error.message, error.cause)
                }
            }
        } catch (e: Exception) {
            val appError = ErrorHandler.handleException(e)
            ApiResult.Error(appError.message, appError.cause)
        }
    }

    suspend fun sendMessage(
        model: String,
        messages: List<ChatMessage>
    ): ApiResult<ChatResponse> = withContext(Dispatchers.IO) {
        try {
            if (model.isBlank()) {
                val error = AppError.ValidationError("Model name cannot be empty")
                return@withContext ApiResult.Error(error.message)
            }
            
            val chatRequest = ChatRequest(model = model, messages = messages)
            val requestBody = gson.toJson(chatRequest)
            
            val request = Request.Builder()
                .url("${getBaseUrl()}/v1/chat/completions")
                .headers(getHeaders())
                .post(requestBody.toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string()

                if (response.isSuccessful && responseBody != null) {
                    val chatResponse = gson.fromJson(responseBody, ChatResponse::class.java)
                    ApiResult.Success(chatResponse)
                } else {
                    val error = when (response.code) {
                        400 -> AppError.ValidationError("Invalid request. Check your message format.")
                        401 -> AppError.ConfigurationError("Authentication failed. Check your API key.")
                        429 -> AppError.NetworkError("Rate limit exceeded. Please wait and try again.")
                        500 -> AppError.NetworkError("Server error. Please try again later.")
                        else -> AppError.NetworkError("Failed to send message: ${response.code}")
                    }
                    ApiResult.Error(error.message, error.cause)
                }
            }
        } catch (e: Exception) {
            val appError = ErrorHandler.handleException(e)
            ApiResult.Error(appError.message, appError.cause)
        }
    }

    suspend fun getCapabilities(): ApiResult<JsonObject> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("${getBaseUrl()}/v1/capabilities")
                .headers(getHeaders())
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string()

                if (response.isSuccessful && responseBody != null) {
                    val json = gson.fromJson(responseBody, JsonObject::class.java)
                    ApiResult.Success(json)
                } else {
                    val error = when (response.code) {
                        401 -> AppError.ConfigurationError("Authentication failed. Check your API key.")
                        else -> AppError.NetworkError("Failed to get capabilities: ${response.code}")
                    }
                    ApiResult.Error(error.message, error.cause)
                }
            }
        } catch (e: Exception) {
            val appError = ErrorHandler.handleException(e)
            ApiResult.Error(appError.message, appError.cause)
        }
    }
}
