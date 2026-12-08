package com.example.androidproject.network

import com.example.androidproject.network.models.CreateHabitRequest
import com.example.androidproject.network.models.HabitCategory
import com.example.androidproject.network.models.HabitResponse

// A habit-ekkel és kategóriákkal kapcsolatos hívások (Result-ban).
class HabitRepository(
    private val api: ApiService = RetrofitClient.apiService
) {
    // Habit kategóriák listája (az Add Habit képernyő választóihoz).
    suspend fun getCategories(): Result<List<HabitCategory>> = runCatching {
        api.getHabitCategories().bodyOrThrow("Failed to load habit categories")
    }

    // Az összes elérhető habit (az ütemezés létrehozásához).
    suspend fun getHabits(): Result<List<HabitResponse>> = runCatching {
        api.getHabits().bodyOrThrow("Failed to load habits")
    }

    // Új habit létrehozása; az üres leírást null-ként küldjük.
    suspend fun createHabit(
        name: String,
        description: String,
        categoryId: Long,
        goal: String
    ): Result<HabitResponse> = runCatching {
        api.createHabit(
            CreateHabitRequest(
                name = name,
                description = description.ifBlank { null },
                categoryId = categoryId,
                goal = goal
            )
        ).bodyOrThrow("Failed to create habit")
    }
}