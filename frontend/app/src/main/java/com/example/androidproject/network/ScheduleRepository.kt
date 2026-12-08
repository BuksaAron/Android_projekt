package com.example.androidproject.network

import com.example.androidproject.network.models.CreateCustomScheduleRequest
import com.example.androidproject.network.models.CreateRecurringScheduleRequest
import com.example.androidproject.network.models.ScheduleResponse
import com.example.androidproject.network.models.UpdateScheduleRequest
import com.example.androidproject.network.models.CreateWeekdayScheduleRequest

// Az ütemezések összes hívása: lekérés, létrehozás (egyszeri, ismétlődő, hétköznapok), módosítás, törlés.
class ScheduleRepository(
    private val api: ApiService = RetrofitClient.apiService
) {
    // Adott nap ütemezései (a Home képernyő a mai napot kéri).
    suspend fun getScheduleByDay(day: String): Result<List<ScheduleResponse>> = runCatching {
        api.getScheduleByDay(day).bodyOrThrow("Failed to load schedules")
    }

    // Az összes ütemezés haladással együtt (a Profile képernyő összegzéséhez).
    suspend fun getAllSchedules(): Result<List<ScheduleResponse>> = runCatching {
        api.getAllSchedules().bodyOrThrow("Failed to load progress")
    }

    // Egy ütemezés részletei (habit, jegyzet, korábbi haladások).
    suspend fun getScheduleById(id: Long): Result<ScheduleResponse> = runCatching {
        api.getScheduleById(id).bodyOrThrow("Failed to load schedule")
    }

    // Ütemezés módosítása (PATCH): idők, státusz, jegyzet, résztvevők.
    suspend fun updateSchedule(id: Long, request: UpdateScheduleRequest): Result<ScheduleResponse> =
        runCatching {
            api.updateSchedule(id, request).bodyOrThrow("Failed to update schedule")
        }

    // Ütemezés törlése.
    suspend fun deleteSchedule(id: Long): Result<Unit> = runCatching {
        api.deleteSchedule(id).unitOrThrow("Failed to delete schedule")
    }

    // Ismétlődő ütemezés (daily / weekdays / weekends) a megadott napok számára.
    suspend fun createRecurringSchedule(
        habitId: Long,
        startTime: String,
        endTime: String?,
        durationMinutes: Int,
        repeatPattern: String,
        repeatDays: Int,
        notes: String?
    ): Result<List<ScheduleResponse>> = runCatching {
        api.createRecurringSchedule(
            CreateRecurringScheduleRequest(
                habitId = habitId,
                startTime = startTime,
                endTime = endTime,
                durationMinutes = durationMinutes,
                repeatPattern = repeatPattern,
                repeatDays = repeatDays,
                notes = notes
            )
        ).bodyOrThrow("Failed to create schedule")
    }

    // Egyszeri ütemezés egy konkrét napra.
    suspend fun createCustomSchedule(
        habitId: Long,
        date: String,
        startTime: String,
        endTime: String?,
        durationMinutes: Int,
        notes: String?
    ): Result<ScheduleResponse> = runCatching {
        api.createCustomSchedule(
            CreateCustomScheduleRequest(
                habitId = habitId,
                date = date,
                startTime = startTime,
                endTime = endTime,
                durationMinutes = durationMinutes,
                notes = notes
            )
        ).bodyOrThrow("Failed to create schedule")
    }

    // Ütemezés megadott hét napjaira (1 = hétfő ... 7 = vasárnap); a felület még nem használja.
    suspend fun createWeekdaySchedule(
        habitId: Long,
        startTime: String,
        endTime: String?,
        durationMinutes: Int,
        daysOfWeek: List<Int>,
        numberOfWeeks: Int,
        notes: String?
    ): Result<List<ScheduleResponse>> = runCatching {
        api.createWeekdaySchedule(
            CreateWeekdayScheduleRequest(
                habitId = habitId,
                startTime = startTime,
                endTime = endTime,
                durationMinutes = durationMinutes,
                daysOfWeek = daysOfWeek,
                numberOfWeeks = numberOfWeeks,
                notes = notes
            )
        ).bodyOrThrow("Failed to create schedule")
    }
}