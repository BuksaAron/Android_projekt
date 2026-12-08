package com.example.androidproject.network

import android.content.Context
import com.example.androidproject.utils.SessionManager
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * A hálózati réteg alapja: egyetlen Retrofit/OkHttp példány az egész appnak.
 * Itt van a szerver címe, a JSON beállítás és a tokent beszúró interceptor.
 */
object RetrofitClient {
    // A NestJS backend címe. Valódi telefonon a gép LAN IP-címe kell ide (localhost helyett), vagy adb reverse tcp:8080 tcp:8080.
    const val BASE_URL = "http://localhost:8080/"

    @Volatile
    private var appContext: Context? = null

    // A MainActivity hívja meg indításkor; az appContext-ből olvassuk ki a mentett tokent.
    fun init(context: Context) {
        appContext = context.applicationContext
    }

    // JSON beállítások: ismeretlen mezőket figyelmen kívül hagyunk, a null értékeket nem küldjük, az alapértékeket igen.
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    // Minden kéréshez hozzáteszi az Authorization: Bearer <accessToken> fejlécet, ha van bejelentkezett felhasználó.
    private val authInterceptor = Interceptor { chain ->
        val token = appContext?.let { SessionManager.getInstance(it).accessToken }
        val request = if (token.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        chain.proceed(request)
    }

    // HTTP kliens: tokent beszúró interceptor, naplózás (Logcatben látszik a kérés és a válasz), 10 mp időkorlát.
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    // Retrofit példány: az első használatkor jön létre; a kotlinx.serialization alakítja a JSON-t objektummá.
    private val retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    // Bejelentkezéssel kapcsolatos végpontok.
    val authApi: AuthApi by lazy { retrofit.create(AuthApi::class.java) }
    // Az összes többi végpont (habit, schedule, progress, profile).
    val apiService: ApiService by lazy { retrofit.create(ApiService::class.java) }
}