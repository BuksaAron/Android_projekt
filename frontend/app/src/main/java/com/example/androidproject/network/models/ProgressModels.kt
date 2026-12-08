package com.example.androidproject.network.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Haladás rögzítésének kérése: melyik ütemezés, melyik nap, opcionális idő, jegyzet és teljesítés.
@Serializable
data class CreateProgressRequest(
    val scheduleId: Long,
    val date: String,
    @SerialName("logged_time") val loggedTime: Double? = null,
    val notes: String? = null,
    @SerialName("is_completed") val isCompleted: Boolean? = null
)