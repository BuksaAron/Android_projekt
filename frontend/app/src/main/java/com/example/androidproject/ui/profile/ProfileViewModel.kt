package com.example.androidproject.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidproject.network.AuthRepository
import com.example.androidproject.network.ProfileRepository
import com.example.androidproject.network.ScheduleRepository
import com.example.androidproject.network.models.HabitResponse
import com.example.androidproject.utils.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Egy habit haladása: összes és kész ütemezések száma.
data class HabitProgress(val total: Int = 0, val completed: Int = 0)

// A Profile képernyő állapota: felhasználó adatai, kép, habitek, haladás-összegzés.
data class ProfileUiState(
    val userId: Long = -1,
    val username: String? = null,
    val email: String? = null,
    val imageUrl: String? = null,
    val habits: List<HabitResponse> = emptyList(),
    val isLoadingHabits: Boolean = false,
    val totalSchedules: Int = 0,
    val completedSchedules: Int = 0,
    val habitProgress: Map<Long, HabitProgress> = emptyMap(),
    val error: String? = null
)

// A profil képernyő logikája: adatok betöltése, haladás számolása, kijelentkezés.
class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionManager = SessionManager.getInstance(application)
    private val authRepository = AuthRepository()
    private val profileRepository = ProfileRepository()
    private val scheduleRepository = ScheduleRepository()
    private var isLoggingOut = false

    private val _uiState = MutableStateFlow(loadSession())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    /**
     * Először a mentett adatokat mutatja (gyors megjelenés), aztán a szerverről betölti a profilt,
     * a felhasználó habitjeit és az összes ütemezést a haladás-összegzéshez.
     */
    fun refresh() {
        _uiState.update {
            it.copy(
                userId = sessionManager.userId,
                username = sessionManager.username,
                email = sessionManager.email,
                error = null
            )
        }

        viewModelScope.launch {
            profileRepository.getProfile().onSuccess { profile ->
                _uiState.update {
                    it.copy(
                        username = profile.username ?: it.username,
                        email = profile.email ?: it.email,
                        imageUrl = profileRepository.resolveProfileImage(profile)
                    )
                }
            }

            val userId = _uiState.value.userId
            if (userId > 0) {
                _uiState.update { it.copy(isLoadingHabits = true) }
                profileRepository.getHabitsByUser(userId)
                    .onSuccess { habits ->
                        _uiState.update { it.copy(habits = habits, isLoadingHabits = false) }
                    }
                    .onFailure { throwable ->
                        _uiState.update {
                            it.copy(
                                isLoadingHabits = false,
                                error = throwable.message ?: "Failed to load habits"
                            )
                        }
                    }
            }

            // Haladás: összesen és habitenként hány ütemezés van, és ebből hány Completed státuszú.
            scheduleRepository.getAllSchedules().onSuccess { schedules ->
                val isDone = { status: String? -> status.equals("completed", ignoreCase = true) }
                val byHabit = schedules
                    .filter { it.habit != null }
                    .groupBy { it.habit!!.id }
                    .mapValues { (_, list) ->
                        HabitProgress(total = list.size, completed = list.count { isDone(it.status) })
                    }
                _uiState.update {
                    it.copy(
                        totalSchedules = schedules.size,
                        completedSchedules = schedules.count { s -> isDone(s.status) },
                        habitProgress = byHabit
                    )
                }
            }
        }
    }

    /**
     * Szól a szervernek a kijelentkezésről, majd törli a helyi munkamenetet.
     * A helyi munkamenet akkor is törlődik, ha a szerverhívás hibázik (pl. lejárt token).
     */
    // Kijelentkezés: szólunk a szervernek, majd mindenképp töröljük a helyi munkamenetet (akkor is, ha a szerverhívás hibázik).
    fun logout(onDone: () -> Unit) {
        if (isLoggingOut) return
        isLoggingOut = true
        viewModelScope.launch {
            authRepository.logout()
            sessionManager.clearSession()
            onDone()
        }
    }

    // A SessionManager-ben mentett adatokból készít kezdő állapotot.
    private fun loadSession() = ProfileUiState(
        userId = sessionManager.userId,
        username = sessionManager.username,
        email = sessionManager.email
    )
}