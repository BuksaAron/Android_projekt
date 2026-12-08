package com.example.androidproject.ui.profile

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidproject.network.ProfileRepository
import com.example.androidproject.utils.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// A profilszerkesztő állapota: felhasználónév, e-mail, kép, valamint a betöltés, mentés és feltöltés állapota.
data class EditProfileUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isUploading: Boolean = false,
    val isSaved: Boolean = false,
    val error: String? = null,
    val username: String = "",
    val email: String = "",
    val imageUrl: String? = null
)

// A profil szerkesztésének logikája: adatok betöltése, felhasználónév mentése, kép feltöltése.
class EditProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProfileRepository()
    private val sessionManager = SessionManager.getInstance(application)

    private val _uiState = MutableStateFlow(
        EditProfileUiState(
            username = sessionManager.username.orEmpty(),
            email = sessionManager.email.orEmpty()
        )
    )
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    // Betölti a profilt a szerverről (név, e-mail, kép).
    private fun load() {
        viewModelScope.launch {
            repository.getProfile()
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            username = profile.username ?: it.username,
                            email = profile.email ?: it.email,
                            imageUrl = repository.resolveProfileImage(profile)
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(isLoading = false, error = throwable.message ?: "Failed to load profile")
                    }
                }
        }
    }

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value, error = null) }
    }

    // A felhasználónév mentése; sikeres mentés után a SessionManager-ben is frissül a név.
    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        val username = state.username.trim()
        if (username.isEmpty()) {
            _uiState.update { it.copy(error = "Username is required") }
            return
        }

        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            repository.updateUsername(username)
                .onSuccess { profile ->
                    sessionManager.updateUsername(profile.username ?: username)
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            error = throwable.message ?: "Failed to update profile"
                        )
                    }
                }
        }
    }

    // A kiválasztott képet bájtokra olvassa, feltölti, és a válaszból frissíti a megjelenített képet.
    fun uploadImage(uri: Uri) {
        if (_uiState.value.isUploading) return
        _uiState.update { it.copy(isUploading = true, error = null) }
        viewModelScope.launch {
            val resolver = getApplication<Application>().contentResolver
            val mime = resolver.getType(uri) ?: "image/jpeg"
            val bytes = withContext(Dispatchers.IO) {
                runCatching { resolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            }
            if (bytes == null) {
                _uiState.update { it.copy(isUploading = false, error = "Could not read the selected image") }
                return@launch
            }
            repository.uploadProfileImage(bytes, mime)
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            isUploading = false,
                            imageUrl = repository.resolveProfileImage(profile) ?: it.imageUrl
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isUploading = false,
                            error = throwable.message ?: "Failed to upload image"
                        )
                    }
                }
        }
    }
}