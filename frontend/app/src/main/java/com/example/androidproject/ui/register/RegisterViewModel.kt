package com.example.androidproject

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidproject.network.AuthRepository
import com.example.androidproject.utils.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.androidproject.utils.GoogleSignInHelper

// A regisztrációs képernyő állapota. A passwordsMismatch igaz, ha a jelszó és a megerősítés nem egyezik (a mezők ilyenkor pirosak).
data class RegisterUiState(
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isRegistered: Boolean = false
) {
    val passwordsMismatch: Boolean
        get() = confirmPassword.isNotEmpty() && password != confirmPassword
}

// A regisztráció logikája: ellenőrzés, szerverhívás, a munkamenet mentése.
class RegisterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository()
    private val sessionManager = SessionManager.getInstance(application)

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value, error = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, error = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, error = null) }
    }

    // Regisztráció: ellenőrzés után POST /auth/local/signup; siker esetén mentjük a munkamenetet, és a felhasználó rögtön be is van jelentkezve.
    fun register() {
        val state = _uiState.value
        val username = state.username.trim()
        val email = state.email.trim()

        validate(username, email, state.password, state.confirmPassword)?.let { message ->
            _uiState.update { it.copy(error = message) }
            return
        }
        if (state.isLoading) return

        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            repository.register(
                username = username,
                email = email,
                password = state.password
            )
                .onSuccess { response ->
                    // a szerver a regisztrációkor tokeneket is ad, így a felhasználó rögtön be van jelentkezve
                    sessionManager.saveSession(
                        accessToken = response.accessToken,
                        refreshToken = response.refreshToken,
                        userId = response.user?.id,
                        email = response.user?.email,
                        username = response.user?.profile?.username
                    )
                    _uiState.update { it.copy(isLoading = false, isRegistered = true) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Registration failed. Please try again."
                        )
                    }
                }
        }
    }

    /** Google regisztráció: ugyanazt a végpontot használja, mint a Google belépés (POST /auth/google). */
    fun signInWithGoogle(activityContext: Context) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            val idToken = GoogleSignInHelper.getIdToken(activityContext).getOrElse { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = if (throwable is GetCredentialCancellationException) null
                        else throwable.message ?: "Google sign-in failed."
                    )
                }
                return@launch
            }

            repository.googleSignIn(idToken)
                .onSuccess { response ->
                    sessionManager.saveSession(
                        accessToken = response.accessToken,
                        refreshToken = response.refreshToken,
                        userId = response.user?.id,
                        email = response.user?.email,
                        username = response.user?.profile?.username
                    )
                    _uiState.update { it.copy(isLoading = false, isRegistered = true) }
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

    // Helyi ellenőrzés: kötelező név és e-mail, érvényes e-mail, legalább 6 karakteres jelszó, a két jelszó egyezzen.
    private fun validate(
        username: String,
        email: String,
        password: String,
        confirmPassword: String
    ): String? = when {
        username.isEmpty() -> "Username is required"
        email.isEmpty() -> "Email is required"
        !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Enter a valid email address"
        password.length < 6 -> "Password must be at least 6 characters"
        password != confirmPassword -> "Passwords do not match"
        else -> null
    }
}