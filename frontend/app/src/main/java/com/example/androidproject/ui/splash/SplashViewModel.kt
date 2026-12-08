package com.example.androidproject

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidproject.network.AuthRepository
import com.example.androidproject.utils.SessionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Hova lépjen tovább a splash: Home (sikeres automatikus belépés) vagy Login.
enum class SplashDestination { Home, Login }

/**
 * Automatikus bejelentkezés: ha van mentett refresh token, új tokeneket kér vele (POST /auth/local/refresh).
 * Ha ez sikerül, a felhasználó a Home-ra kerül, egyébként a Login-ra.
 */
class SplashViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository()
    private val sessionManager = SessionManager.getInstance(application)

    private val _destination = MutableStateFlow<SplashDestination?>(null)
    val destination: StateFlow<SplashDestination?> = _destination.asStateFlow()

    // Indításkor lefut az ellenőrzés; a splash legalább 1,5 mp-ig látszik, hogy az animáció végigmenjen.
    init {
        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            val target = checkAutoLogin()

            // az animáció mindig megkapja a minimális idejét, akkor is, ha az ellenőrzés azonnali
            val remaining = MIN_SPLASH_MS - (System.currentTimeMillis() - startedAt)
            if (remaining > 0) delay(remaining)

            _destination.value = target
        }
    }

    // Az ellenőrzés: nincs refresh token -> Login; megújítás sikeres -> új tokenek mentése és Home; hiba -> munkamenet törlése és Login.
    private suspend fun checkAutoLogin(): SplashDestination {
        val refreshToken = sessionManager.refreshToken
        if (refreshToken.isNullOrEmpty()) return SplashDestination.Login

        return repository.refresh(refreshToken).fold(
            onSuccess = { tokens ->
                val newAccess = tokens.accessToken
                if (newAccess.isNullOrEmpty()) {
                    sessionManager.clearSession()
                    SplashDestination.Login
                } else {
                    sessionManager.updateTokens(newAccess, tokens.refreshToken ?: refreshToken)
                    SplashDestination.Home
                }
            },
            onFailure = {
                sessionManager.clearSession()
                SplashDestination.Login
            }
        )
    }

    private companion object {
        const val MIN_SPLASH_MS = 1500L
    }
}