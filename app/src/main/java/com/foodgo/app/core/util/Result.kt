package com.foodgo.app.core.util

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data object FirebaseNotConfigured : AppResult<Nothing>
    data class Error(val message: String) : AppResult<Nothing>
}
