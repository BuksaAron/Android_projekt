package com.example.androidproject.network.models

import kotlinx.serialization.Serializable

// A /auth/google végpont kérés-törzse: a Google ID token.
@Serializable
data class GoogleAuthRequest(
    val idToken: String
)