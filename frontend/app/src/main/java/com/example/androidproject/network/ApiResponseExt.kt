package com.example.androidproject.network

import com.example.androidproject.network.models.ApiError
import retrofit2.Response

/**
 * Retrofit válasz feldolgozása: siker esetén visszaadja a törzset, hiba esetén kivételt dob a szerver hibaüzenetével.
 * A repository-k a runCatching-gel ezt Result-tá alakítják.
 */
internal fun <T> Response<T>.bodyOrThrow(fallbackMessage: String): T {
    if (isSuccessful) {
        return body() ?: error("Empty response from server")
    }
    error(parseErrorMessage(this, fallbackMessage))
}
// Ugyanez olyan hívásokhoz, amelyeknek nincs válasz-törzse (pl. törlés, kijelentkezés).
internal fun Response<*>.unitOrThrow(fallbackMessage: String) {
    if (!isSuccessful) {
        error(parseErrorMessage(this, fallbackMessage))
    }
}

// A backend hibájának (ApiError JSON) message mezőjét olvassa ki; ha nem sikerül, az HTTP üzenetet vagy a kódot adja.
private fun parseErrorMessage(response: Response<*>, fallbackMessage: String): String {
    val raw = response.errorBody()?.string()
    if (!raw.isNullOrBlank()) {
        val parsed = try {
            RetrofitClient.json.decodeFromString(ApiError.serializer(), raw)
        } catch (e: Exception) {
            null
        }
        if (parsed?.message != null) return parsed.message
    }
    val message = response.message()
    return if (message.isNullOrBlank()) "$fallbackMessage (${response.code()})" else message
}