package com.example.androidproject.ui.schedule

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidproject.network.ProgressRepository
import com.example.androidproject.network.models.CreateProgressRequest
import com.example.androidproject.utils.DateTimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// A Haladás rögzítése képernyő állapota.
data class AddProgressUiState(
    val date: String = DateTimeUtils.todayDate(),
    val loggedMinutes: String = "",
    val notes: String = "",
    val isCompleted: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val error: String? = null
)

// A haladás mentésének logikája (POST /progress).
class AddProgressViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProgressRepository()

    private val _uiState = MutableStateFlow(AddProgressUiState())
    val uiState: StateFlow<AddProgressUiState> = _uiState.asStateFlow()

    fun onDateChange(value: String) {
        _uiState.update { it.copy(date = value, error = null) }
    }

    // Csak számjegy és tizedespont engedett.
    fun onLoggedMinutesChange(value: String) {
        if (!value.all { it.isDigit() || it == '.' }) return
        _uiState.update { it.copy(loggedMinutes = value, error = null) }
    }

    fun onNotesChange(value: String) {
        _uiState.update { it.copy(notes = value, error = null) }
    }

    fun onCompletedChange(value: Boolean) {
        _uiState.update { it.copy(isCompleted = value, error = null) }
    }

    // Ellenőrzi a dátumot és az időt, majd elküldi a haladást a szervernek; siker esetén isSaved lesz igaz.
    fun save(scheduleId: Long) {
        val state = _uiState.value
        if (state.isSaving) return

        val logged = state.loggedMinutes.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val validationError = when {
            state.date.isBlank() -> "Choose a date"
            state.loggedMinutes.isNotBlank() && logged == null -> "Enter a valid time"
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        val request = CreateProgressRequest(
            scheduleId = scheduleId,
            date = state.date,
            loggedTime = logged,
            notes = state.notes.trim().ifBlank { null },
            isCompleted = state.isCompleted
        )

        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            repository.createProgress(request)
                .onSuccess { _uiState.update { it.copy(isSaving = false, isSaved = true) } }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            error = throwable.message ?: "Failed to save progress"
                        )
                    }
                }
        }
    }
}