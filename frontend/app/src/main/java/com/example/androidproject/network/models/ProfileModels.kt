package com.example.androidproject.network.models

import kotlinx.serialization.Serializable

// Profil módosítása (PATCH /profile): jelenleg csak a felhasználónév.
@Serializable
data class UpdateProfileRequest(
    val username: String? = null
)