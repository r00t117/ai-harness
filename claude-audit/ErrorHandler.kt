package com.odysseus.mobile.utils

import android.content.Context
import com.odysseus.mobile.R
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed class AppError(
    val message: String,
    val cause: Throwable? = null
) {
    class NetworkError(message: String, cause: Throwable? = null) : AppError(message, cause)
    class ValidationError(message: String) : AppError(message)
    class ConfigurationError(message: String) : AppError(message)
    class VpnError(message: String, cause: Throwable? = null) : AppError(message, cause)
    class UnknownError(message: String, cause: Throwable? = null) : AppError(message, cause)
}

object ErrorHandler {
    
    fun handleException(exception: Throwable): AppError {
        return when (exception) {
            is UnknownHostException -> AppError.NetworkError(
                "Unable to reach server. Please check your network connection and server address.",
                exception
            )
            is SocketTimeoutException -> AppError.NetworkError(
                "Connection timed out. Please check your network and try again.",
                exception
            )
            is IOException -> AppError.NetworkError(
                "Network error: ${exception.message}",
                exception
            )
            is IllegalArgumentException -> AppError.ValidationError(
                exception.message ?: "Invalid input provided"
            )
            is SecurityException -> AppError.ConfigurationError(
                "Security error: ${exception.message}"
            )
            else -> AppError.UnknownError(
                "An unexpected error occurred: ${exception.message}",
                exception
            )
        }
    }
    
    fun getUserFriendlyMessage(error: AppError, context: Context): String {
        return when (error) {
            is AppError.NetworkError -> error.message
            is AppError.ValidationError -> error.message
            is AppError.ConfigurationError -> error.message
            is AppError.VpnError -> error.message
            is AppError.UnknownError -> "An unexpected error occurred. Please try again."
        }
    }
    
    fun shouldRetry(error: AppError): Boolean {
        return when (error) {
            is AppError.NetworkError -> true
            is AppError.VpnError -> true
            else -> false
        }
    }
}
