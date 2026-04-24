package com.example.teh.data.remote.dto

import com.example.teh.data.model.BatchDto
import com.example.teh.data.model.StepDto

data class ScanDataDto(
    val batch: BatchDto,
    val steps: List<StepDto>
)

data class ScanResponseDto(
    val success: Boolean,
    val message: String? = null,
    val data: ScanDataDto? = null
)
