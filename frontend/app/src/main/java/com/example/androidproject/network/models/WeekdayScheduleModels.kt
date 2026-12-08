package com.example.androidproject.network.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Ütemezés a hét kiválasztott napjaira (daysOfWeek: 1 = hétfő ... 7 = vasárnap), numberOfWeeks hétre.
@Serializable
data class CreateWeekdayScheduleRequest(
    val habitId: Long,
    @SerialName("start_time") val startTime: String,
    val daysOfWeek: List<Int>,
    val numberOfWeeks: Int = 4,
    @SerialName("duration_minutes") val durationMinutes: Int? = null,
    @SerialName("end_time") val endTime: String? = null,
    val participantIds: List<Long> = emptyList(),
    val notes: String? = null
)