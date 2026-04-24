package com.example.teh.data.remote.dto

data class ApiResponseDto<T>(
    val success: Boolean,
    val message: String? = null,
    val data: T?
)