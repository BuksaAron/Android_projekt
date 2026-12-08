package com.example.androidproject.network.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

// A két JWT token: az access token rövid életű (kérésekhez), a refresh token hosszabb (új access token kéréséhez).
@Serializable
data class TokensDto(
    val accessToken: String? = null,
    val refreshToken: String? = null
)

// A bejelentkezett felhasználó alapadatai.
@Serializable
data class UserDto(
    val id: Long? = null,
    val email: String? = null,
    @SerialName("auth_provider") val authProvider: String? = null,
    val profile: ProfileDto? = null
)

// A profil adatai. A feltöltött kép a szerveren az adatbázisban van, ezért base64 szövegként (profileImageBase64) jön vissza.
@Serializable
data class ProfileDto(
    val id: Long? = null,
    val email: String? = null,
    val username: String? = null,
    val description: String? = null,
    val profileImageUrl: String? = null,
    val profileImageBase64: String? = null,
    val coverImageUrl: String? = null,
    val fcmToken: String? = null,
    val preferences: JsonObject? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

// A szerver hibaválasza (állapotkód, üzenet), ebből olvassuk ki a felhasználónak mutatott hibát.
@Serializable
data class ApiError(
    val statusCode: Int? = null,
    val message: String? = null,
    val error: String? = null
)