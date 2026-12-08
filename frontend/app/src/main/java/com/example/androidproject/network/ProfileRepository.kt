package com.example.androidproject.network

import com.example.androidproject.network.models.HabitResponse
import com.example.androidproject.network.models.ProfileDto
import com.example.androidproject.network.models.UpdateProfileRequest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody


/**
 * A Coil képbetöltőnek adandó adat: base64 (data URI) esetén nyers bájtok, egyébként az URL.
 */
fun profileImageModel(src: String): Any =
    if (src.startsWith("data:")) {
        android.util.Base64.decode(src.substringAfter("base64,"), android.util.Base64.DEFAULT)
    } else {
        src
    }

// A profillal kapcsolatos hívások: profil lekérése, felhasználónév módosítása, profilkép feltöltése, a felhasználó habitjeinek lekérése.
class ProfileRepository(
    private val api: ApiService = RetrofitClient.apiService
) {
    // A bejelentkezett felhasználó profilja (GET /profile).
    suspend fun getProfile(): Result<ProfileDto> = runCatching {
        api.getProfile().bodyOrThrow("Failed to load profile")
    }

    // Felhasználónév módosítása (PATCH /profile).
    suspend fun updateUsername(username: String): Result<ProfileDto> = runCatching {
        api.updateProfile(UpdateProfileRequest(username = username))
            .bodyOrThrow("Failed to update profile")
    }

    // Profilkép feltöltése multipart kéréssel (POST /profile/upload-profile-image); a mezőnév: profileImage.
    suspend fun uploadProfileImage(bytes: ByteArray, mimeType: String): Result<ProfileDto> =
        runCatching {
            val extension = mimeType.substringAfter('/', "jpeg").substringBefore('+')
            val part = MultipartBody.Part.createFormData(
                "profileImage",
                "profile.$extension",
                bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            )
            api.uploadProfileImage(part).bodyOrThrow("Failed to upload image")
        }

    // Egy felhasználó habitjei.
    suspend fun getHabitsByUser(userId: Long): Result<List<HabitResponse>> = runCatching {
        api.getHabitsByUser(userId).bodyOrThrow("Failed to load habits")
    }

    /**
     * A backend a feltöltött képet az adatbázisban tárolja, és base64 szövegként adja vissza
     * (profileImageBase64); a profileImageUrl csak külső URL esetén van kitöltve.
     * Data URI-t vagy abszolút URL-t ad vissza.
     */
    fun resolveProfileImage(profile: ProfileDto): String? {
        if (!profile.profileImageBase64.isNullOrBlank()) {
            return "data:image/jpeg;base64," + profile.profileImageBase64
        }
        return resolveImageUrl(profile.profileImageUrl)
    }

    /** A szerver relatív képútvonalat is adhat; ezt abszolút URL-lé alakítja. */
    fun resolveImageUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
        return RetrofitClient.BASE_URL.trimEnd('/') + "/" + raw.trimStart('/')
    }
}