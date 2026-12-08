package com.example.androidproject.network

import com.example.androidproject.network.models.LoginRequest
import com.example.androidproject.network.models.LoginResponse
import com.example.androidproject.network.models.ResetPasswordRequest
import com.example.androidproject.network.models.TokensDto

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import com.example.androidproject.network.models.GoogleAuthRequest

// Retrofit interfész a hitelesítési végpontokhoz (a megvalósítást a Retrofit generálja).
interface AuthApi {
    // Bejelentkezés e-mail + jelszóval.
    @POST("auth/local/signin")
    suspend fun signIn(@Body body: LoginRequest): Response<LoginResponse>

    // Regisztráció multipart kéréssel (szöveges mezők + opcionális profilkép).
    @Multipart
    @POST("auth/local/signup")
    suspend fun signUp(
        @Part("username") username: RequestBody,
        @Part("email") email: RequestBody,
        @Part("password") password: RequestBody,
        @Part profileImage: MultipartBody.Part?
    ): Response<LoginResponse>

    // Jelszó-visszaállítás e-mailben (a backend Mailjet beállítását igényli).
    @POST("auth/reset-password-via-email")
    suspend fun resetPasswordViaEmail(@Body body: ResetPasswordRequest): Response<Unit>

    // Új access és refresh token kérése a refresh tokennel (automatikus bejelentkezéshez).
    @POST("auth/local/refresh")
    suspend fun refresh(@Header("Authorization") bearer: String): Response<TokensDto>

    // Kijelentkezés a szerveren (a refresh token érvénytelenítése).
    @POST("auth/local/logout")
    suspend fun logout(): Response<Unit>

    // Google bejelentkezés: a Google ID tokent küldjük, a backend ellenőrzi, és saját tokeneket ad.
    @POST("auth/google")
    suspend fun googleSignIn(@Body body: GoogleAuthRequest): Response<LoginResponse>
}