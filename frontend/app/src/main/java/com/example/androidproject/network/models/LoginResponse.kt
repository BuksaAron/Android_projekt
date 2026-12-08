package com.example.androidproject.network.models

import kotlinx.serialization.Serializable

// A bejelentkezés / regisztráció / Google belépés válasza: üzenet, felhasználó és tokenek.
// A két getter a tokeneket kényelmesen elérhetővé teszi.
@Serializable
data class LoginResponse(
    val message: String? = null,
    val user: UserDto? = null,
    val tokens: TokensDto? = null
) {
    val accessToken: String? get() = tokens?.accessToken
    val refreshToken: String? get() = tokens?.refreshToken
}