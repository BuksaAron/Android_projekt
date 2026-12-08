package com.example.androidproject.utils

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidproject.network.HabitRepository
import com.example.androidproject.network.ScheduleRepository
import com.example.androidproject.network.models.HabitResponse
import com.example.androidproject.network.models.ScheduleResponse
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// A Home képernyő állapota: a mai dátum, töltés, a mai ütemezések, a habitek és az esetleges hiba.
data class HomeUiState(
    val today: String = DateTimeUtils.todayDate(),
    val isLoading: Boolean = true,
    val schedules: List<ScheduleResponse> = emptyList(),
    val habits: List<HabitResponse> = emptyList(),
    val error: String? = null
)

// A Home adatainak betöltése.
class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val habitRepository = HabitRepository()
    private val scheduleRepository = ScheduleRepository()

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /**
     * Egyszerre (párhuzamosan) kéri le a habiteket és a mai ütemezéseket.
     * Az ütemezéseket a kezdési idő szerint rendezi, hogy időrendben jelenjenek meg.
     */
    fun loadToday() {
        val today = DateTimeUtils.todayDate()
        _uiState.update { it.copy(today = today, isLoading = true, error = null) }

        viewModelScope.launch {
            // Két párhuzamos hívás: az async miatt nem várnak egymásra.
            val habitsDeferred = async { habitRepository.getHabits() }
            val schedulesDeferred = async { scheduleRepository.getScheduleByDay(today) }

            val habitsResult = habitsDeferred.await()
            val schedulesResult = schedulesDeferred.await()

            val error = schedulesResult.exceptionOrNull()?.message
                ?: habitsResult.exceptionOrNull()?.message

            _uiState.update {
                it.copy(
                    isLoading = false,
                    habits = habitsResult.getOrDefault(it.habits),
                    schedules = schedulesResult.getOrDefault(it.schedules)
                        .sortedBy { schedule -> schedule.startTime.orEmpty() },
                    error = error
                )
            }
        }
    }
}