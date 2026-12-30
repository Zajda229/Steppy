package cz.utb.steppy.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cz.utb.steppy.SteppyApplication
import cz.utb.steppy.data.Quote
import cz.utb.steppy.data.QuoteRepository
import cz.utb.steppy.data.SettingsRepository
import cz.utb.steppy.data.StepsRepository
import cz.utb.steppy.data.local.DailySteps
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

data class TodayUiState(
    val date: LocalDate,
    val steps: Int,
    val goal: Int,
    val week: List<WeekDay>,
    val quote: QuoteState,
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
                stepsRepository.observeDays(from = date.minusDays(6), to = date),
                settingsRepository.dailyGoal,
                quote,
            ) { days, goal, quoteState -> createUiState(date, days, goal, quoteState) }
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

    suspend fun trackSteps() = stepsRepository.trackSteps()

    private fun createUiState(
        date: LocalDate,
        days: List<DailySteps>,
        goal: Int,
        quote: QuoteState,
    ): TodayUiState {
        val daysByDate = days.associateBy { it.date }
        val stepsToday = daysByDate[date.toString()]?.steps ?: 0
        val week = (6L downTo 0L).map { daysAgo ->
            val day = date.minusDays(daysAgo)
            val record = daysByDate[day.toString()]
            val status = when {
                day == date -> if (stepsToday >= goal) DayStatus.Met else DayStatus.InProgress
                record != null && record.steps >= record.goal -> DayStatus.Met
                else -> DayStatus.Missed
            }
            WeekDay(day, status)
        }
        return TodayUiState(date, stepsToday, goal, week, quote)
    }

    /** Emits the current date and then a new one after every midnight. */
    private fun currentDate(): Flow<LocalDate> = flow {
        while (true) {
            val now = LocalDateTime.now()
            emit(now.toLocalDate())
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay()
            delay(Duration.between(now, midnight).toMillis() + 1)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SteppyApplication
                TodayViewModel(app.stepsRepository, app.settingsRepository, app.quoteRepository)
            }
        }
    }
}
