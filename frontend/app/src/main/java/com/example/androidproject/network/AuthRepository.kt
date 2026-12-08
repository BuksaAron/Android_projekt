package com.example.androidproject.network

import com.example.androidproject.network.models.ApiError
import com.example.androidproject.network.models.LoginRequest
import com.example.androidproject.network.models.LoginResponse
import com.example.androidproject.network.models.ResetPasswordRequest
import com.example.androidproject.network.models.TokensDto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.File
import com.example.androidproject.network.models.GoogleAuthRequest

/**
 * A bejelentkezési hívások és a kezelésük egy helyen. Minden függvény Result-ot ad vissza,
 * így a ViewModel egyszerűen kezeli a sikert (onSuccess) és a hibát (onFailure).
 */
class AuthRepository(
    private val api: AuthApi = RetrofitClient.authApi
) {
    // Bejelentkezés e-mail és jelszó alapján.
    suspend fun login(email: String, password: String): Result<LoginResponse> = runCatching {
        val response = api.signIn(LoginRequest(email = email, password = password))
        response.requireBody("Login failed")
    }

    // Regisztráció: a szöveges mezőket text/plain törzsként, a képet fájl-részként küldjük.
    suspend fun register(
        username: String,
        email: String,
        password: String,
        profileImage: File? = null
    ): Result<LoginResponse> = runCatching {
        val textType = "text/plain".toMediaType()
        val imagePart = profileImage?.let {
            MultipartBody.Part.createFormData(
                "profileImage",
                it.name,
                it.asRequestBody("image/*".toMediaTypeOrNull())
            )
        }
        val response = api.signUp(
            username = username.toRequestBody(textType),
            email = email.toRequestBody(textType),
            password = password.toRequestBody(textType),
            profileImage = imagePart
        )
        response.requireBody("Registration failed")
    }

    // Elfelejtett jelszó: a backend új jelszót küld e-mailben.
    suspend fun resetPassword(email: String): Result<Unit> = runCatching {
        api.resetPasswordViaEmail(ResetPasswordRequest(email)).unitOrThrow("Password reset failed")
    }

    // Token megújítása a refresh tokennel (a Bearer fejlécet kézzel adjuk át).
    suspend fun refresh(refreshToken: String): Result<TokensDto> = runCatching {
        api.refresh("Bearer $refreshToken").bodyOrThrow("Session expired")
    }

    // Kijelentkezés a szerveren.
    suspend fun logout(): Result<Unit> = runCatching {
        api.logout().unitOrThrow("Logout failed")
    }

    /** A Google ID tokent a saját access és refresh tokenjeinkre cseréli (belépés és regisztráció). */
    suspend fun googleSignIn(idToken: String): Result<LoginResponse> = runCatching {
        api.googleSignIn(GoogleAuthRequest(idToken)).requireBody("Google sign-in failed")
    }

    // Sikeres válasznál visszaadja a törzset, hibánál kivételt dob a szerver üzenetével.
    private fun Response<LoginResponse>.requireBody(fallbackMessage: String): LoginResponse {
        if (isSuccessful) {
            return body() ?: error("Empty response from server")
        }
        error(parseErrorMessage(this, fallbackMessage))
    }

    // A hibaüzenetet a backend JSON válaszából szedi ki.
    private fun parseErrorMessage(response: Response<*>, fallbackMessage: String): String {
        val raw = response.errorBody()?.string()
        if (!raw.isNullOrBlank()) {
            val parsed = try {
                RetrofitClient.json.decodeFromString(ApiError.serializer(), raw)
            } catch (e: Exception) {
                null
            }
            if (parsed?.message != null) {
                return parsed.message
            }
        }
        val message = response.message()
        if (message.isNullOrBlank()) {
            return "$fallbackMessage (${response.code()})"
        }
        return message
    }
}