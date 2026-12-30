package cz.utb.steppy.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cz.utb.steppy.SteppyApplication
import cz.utb.steppy.data.DaySummary
import cz.utb.steppy.data.Quote
import cz.utb.steppy.data.QuoteRepository
import cz.utb.steppy.data.SettingsRepository
import cz.utb.steppy.data.StepsRepository
import cz.utb.steppy.data.currentDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TodayUiState(
    val date: LocalDate,
    val steps: Int,
    val goal: Int,
    val week: List<WeekDay>,
    val quote: QuoteState,
    val isTrackingEnabled: Boolean,
) {
    val isGoalMet: Boolean get() = steps >= goal
    val percent: Int get() = (steps * 100L / goal).toInt()
}

data class WeekDay(val date: LocalDate, val status: DayStatus)

enum class DayStatus { Met, Missed, InProgress }

sealed interface QuoteState {
    data object Loading : QuoteState
    data object Error : QuoteState
    data class Success(val quote: Quote) : QuoteState
}

class TodayViewModel(
    private val stepsRepository: StepsRepository,
    settingsRepository: SettingsRepository,
    private val quoteRepository: QuoteRepository,
) : ViewModel() {

    val isSensorAvailable: Boolean = stepsRepository.isSensorAvailable

    private val quote = MutableStateFlow<QuoteState>(QuoteState.Loading)

    /** Null until the first data is read from the database. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<TodayUiState?> = currentDate()
        .flatMapLatest { date ->
            combine(
                stepsRepository.observeLastWeek(date),
                quote,
                settingsRepository.settings,
            ) { week, quoteState, settings ->
                createUiState(week, quoteState, settings.isTrackingEnabled)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        loadQuote()
    }

    fun loadQuote() {
        viewModelScope.launch {
            quote.value = QuoteState.Loading
            quote.value = quoteRepository.getQuote()
                ?.let { QuoteState.Success(it) }
                ?: QuoteState.Error
        }
    }

    fun resumeTracking() {
        viewModelScope.launch { stepsRepository.resumeTracking() }
    }

    private fun createUiState(
        week: List<DaySummary>,
        quote: QuoteState,
        isTrackingEnabled: Boolean,
    ): TodayUiState {
        val today = week.last()
        return TodayUiState(
            date = today.date,
            steps = today.steps,
            goal = today.goal,
            week = week.map { day ->
                val status = when {
                    day.isGoalMet -> DayStatus.Met
                    day == today -> DayStatus.InProgress
                    else -> DayStatus.Missed
                }
                WeekDay(day.date, status)
            },
            quote = quote,
            isTrackingEnabled = isTrackingEnabled,
        )
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SteppyApplication
                TodayViewModel(
                    app.stepsRepository,
                    app.settingsRepository,
                    app.quoteRepository,
                )
            }
        }
    }
}
