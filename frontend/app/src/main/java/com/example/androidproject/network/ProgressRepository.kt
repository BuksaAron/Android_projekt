package com.example.androidproject.network

import com.example.androidproject.network.models.CreateProgressRequest
import com.example.androidproject.network.models.ProgressResponseDto

// Haladás (progress) rögzítése egy ütemezéshez.
class ProgressRepository(
    private val api: ApiService = RetrofitClient.apiService
) {
    suspend fun createProgress(request: CreateProgressRequest): Result<ProgressResponseDto> =
        runCatching {
            api.createProgress(request).bodyOrThrow("Failed to save progress")
        }
}