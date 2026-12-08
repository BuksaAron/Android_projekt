package com.example.androidproject.network.models

import kotlinx.serialization.Serializable

// Bejelentkezési kérés-törzs (e-mail és jelszó).
@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)