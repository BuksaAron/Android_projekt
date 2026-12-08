package com.example.androidproject.network.models

import kotlinx.serialization.Serializable

// Jelszó-visszaállítás kérése: a regisztrált e-mail cím.
@Serializable
data class ResetPasswordRequest(
    val email: String
)