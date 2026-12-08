package com.example.androidproject

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidproject.network.AuthRepository
import com.example.androidproject.network.models.LoginResponse
import com.example.androidproject.utils.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.androidproject.utils.GoogleSignInHelper

// A Login képernyő teljes állapota: beírt adatok, töltés folyamatban, hibaüzenet, sikeres belépés.
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isLoggedIn: Boolean = false
)

// A bejelentkezés logikája: ellenőrzi a beírt adatokat, meghívja a szervert és elmenti a munkamenetet.
class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository()
    private val sessionManager = SessionManager.getInstance(application)

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, error = null) }
    }

    // Belépés: először helyben ellenőrzünk, aztán kérést küldünk; siker esetén mentjük a munkamenetet és jelezzük a felületnek (isLoggedIn).
    fun login() {
        val state = _uiState.value
        val email = state.email.trim()

        validate(email, state.password)?.let { message ->
            _uiState.update { it.copy(error = message) }
            return
        }
        if (state.isLoading) return

        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            repository.login(email, state.password)
                .onSuccess { response ->
                    persistSession(response)
                    _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Login failed. Please try again."
                        )
                    }
                }
        }
    }

    /**
     * Megnyitja a Google fiókválasztót, majd a Google ID tokent a saját tokenjeinkre cseréli
     * a POST /auth/google hívással. Az [activityContext]-nek Activity kontextusnak kell lennie.
     */
    fun signInWithGoogle(activityContext: Context) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            val idToken = GoogleSignInHelper.getIdToken(activityContext).getOrElse { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        // a fiókválasztó bezárása nem hiba
                        error = if (throwable is GetCredentialCancellationException) null
                        else throwable.message ?: "Google sign-in failed."
                    )
                }
                return@launch
            }

            repository.googleSignIn(idToken)
                .onSuccess { response ->
                    persistSession(response)
                    _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Google sign-in failed."
                        )
                    }
                }
        }
    }

    // A kapott tokeneket és felhasználói adatokat elmenti a SessionManager-be.
    private fun persistSession(response: LoginResponse) {
        sessionManager.saveSession(
            accessToken = response.accessToken,
            refreshToken = response.refreshToken,
            userId = response.user?.id,
            email = response.user?.email,
            username = response.user?.profile?.username
        )
    }

    // Helyi ellenőrzés: kötelező e-mail, érvényes e-mail formátum, legalább 6 karakteres jelszó.
    private fun validate(email: String, password: String): String? = when {
        email.isEmpty() -> "Email is required"
        !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Enter a valid email address"
        password.length < 6 -> "Password must be at least 6 characters"
        else -> null
    }
}