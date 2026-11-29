package com.example.mygpmadmin.ui.theme.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mygpmadmin.data.model.ScheduleDayFilter
import com.example.mygpmadmin.data.model.StaffScheduleEntry
import com.example.mygpmadmin.data.repository.ScheduleResult
import com.example.mygpmadmin.data.repository.StaffScheduleRepository
import com.example.mygpmadmin.data.repository.StaffScheduleRepositoryFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * The salutation used when the hour is outside every named bucket, i.e. late night.
 *
 * Shared with the screen because it is the one greeting that is folded into the name
 * line instead of being printed on its own line above it.
 */
internal const val NEUTRAL_GREETING = "Hey"

/**
 * Time-of-day salutation shown above the staff name on the dashboard.
 *
 * The dashboard used to hardcode "Good morning", so a member opening the app at 4pm
 * was still greeted as though it were dawn. The hour buckets deliberately match the
 * student app's so both apps greet at the same times.
 */
internal fun greetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> NEUTRAL_GREETING
}

data class HomeUiState(
    val isLoadingSchedule: Boolean = false,
    val entries: List<StaffScheduleEntry> = emptyList(),
    val selectedDay: ScheduleDayFilter = ScheduleDayFilter.Today,
    val scheduleError: String? = null,
    /** Resolved once per screen creation from the device clock. */
    val greeting: String = greetingForHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
) {
    /** Nothing booked on the chosen day, which is normal and not an error. */
    val isEmpty: Boolean get() = !isLoadingSchedule && scheduleError == null && entries.isEmpty()
}

class HomeViewModel(
    private val repository: StaffScheduleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        // Painted before the first frame so a returning staff member sees their
        // timetable immediately rather than a spinner over an empty card.
        paintCachedSchedule(ScheduleDayFilter.Today)
    }

    /**
     * Reload when the screen is opened.
     *
     * The repository serves this from its cache after the session has revalidated once,
     * so a revisit is a local read. The retry after a failure is still needed because the
     * first load can run before sign-in completes.
     */
    fun onScreenEntered() {
        paintCachedSchedule(ScheduleDayFilter.Today)
        loadSchedule(_uiState.value.selectedDay)
    }

    fun onDaySelected(filter: ScheduleDayFilter) {
        if (filter == _uiState.value.selectedDay && _uiState.value.entries.isNotEmpty()) return
        _uiState.update { it.copy(selectedDay = filter) }
        // Switching day is a cache read, so show it before the repository answers
        // instead of flashing an empty schedule card.
        paintCachedSchedule(filter)
        loadSchedule(filter)
    }

    fun retry() {
        loadSchedule(_uiState.value.selectedDay)
    }

    /**
     * Shows cached lectures for [filter] immediately, with no network involved.
     *
     * Nothing is overwritten when there is no cache: the loading state stays, which is
     * the correct first-run experience.
     */
    private fun paintCachedSchedule(filter: ScheduleDayFilter) {
        val cached = repository.loadCachedSchedule(filter)
        _uiState.update {
            if (cached != null) {
                it.copy(isLoadingSchedule = false, entries = cached, scheduleError = null)
            } else {
                // Nothing cached yet: keep the loading state rather than briefly
                // claiming the member has no lectures.
                it.copy(isLoadingSchedule = true, selectedDay = filter)
            }
        }
    }

    private fun loadSchedule(filter: ScheduleDayFilter) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSchedule = true, scheduleError = null) }
            when (val result = repository.loadSchedule(filter)) {
                is ScheduleResult.Success -> _uiState.update {
                    it.copy(isLoadingSchedule = false, entries = result.value, scheduleError = null)
                }
                is ScheduleResult.Failure -> _uiState.update {
                    // Any cached lectures are deliberately left in place. Losing the
                    // timetable because a refresh failed is worse than showing the last
                    // known copy alongside the error.
                    it.copy(isLoadingSchedule = false, scheduleError = result.message)
                }
            }
        }
    }
}

class HomeViewModelFactory(
    private val repository: StaffScheduleRepository = StaffScheduleRepositoryFactory.create()
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        HomeViewModel(repository) as T
}
