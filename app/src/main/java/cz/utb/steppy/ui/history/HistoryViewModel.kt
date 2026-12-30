package cz.utb.steppy.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cz.utb.steppy.SteppyApplication
import cz.utb.steppy.data.DaySummary
import cz.utb.steppy.data.StepsRepository
import cz.utb.steppy.data.currentDate
import cz.utb.steppy.data.local.HourlyActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate

data class HistoryUiState(
    val period: HistoryPeriod,
    /** Selected day in the daily view, otherwise today. */
    val day: DaySummary,
    val hasOlderDay: Boolean,
    val hasNewerDay: Boolean,
    val bars: List<ChartBar>,
    val periodStatistics: PeriodStatistics,
    /** Finished days only, suitable for averages. */
    val activity: ActivityStatistics,
    /** The whole period with today, suitable for totals. */
    val activityWithToday: ActivityStatistics,
    val weekdayAverages: List<WeekdayAverage>?,
    val overallStatistics: OverallStatistics,
)

/** @property daysAgo used only in the daily view, 0 is today */
private data class Selection(val period: HistoryPeriod, val daysAgo: Long)

class HistoryViewModel(stepsRepository: StepsRepository) : ViewModel() {

    val hasBarometer: Boolean = stepsRepository.hasBarometer

    private val selection = MutableStateFlow(Selection(HistoryPeriod.Day, daysAgo = 0))

    /** Null until the first data is read from the database. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HistoryUiState?> =
        combine(currentDate(), selection) { today, selection -> today to selection }
            .flatMapLatest { (today, selection) ->
                val (period, daysAgo) = selection
                val date = if (period == HistoryPeriod.Day) today.minusDays(daysAgo) else today
                combine(
                    stepsRepository.observeAllDays(today),
                    stepsRepository.observeHours(from = period.startDate(date), to = date),
                ) { days, hours -> createHistoryUiState(period, date, days, hours) }
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectPeriod(period: HistoryPeriod) {
        selection.value = Selection(period, daysAgo = 0)
    }

    fun showOlderDay() = selection.update { it.copy(daysAgo = it.daysAgo + 1) }

    fun showNewerDay() = selection.update { it.copy(daysAgo = maxOf(it.daysAgo - 1, 0)) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SteppyApplication
                HistoryViewModel(app.stepsRepository)
            }
        }
    }
}

fun createHistoryUiState(
    period: HistoryPeriod,
    date: LocalDate,
    days: List<DaySummary>,
    hours: List<HourlyActivity>,
): HistoryUiState {
    val today = days.last()
    val day = days.find { it.date == date } ?: DaySummary(date, steps = 0, goal = today.goal)

    // Unfinished today would distort the averages, but it is better than nothing on the first day
    val finishedHours = hours.filter { it.date != today.date.toString() }
    val activity = calculateActivityStatistics(
        if (period == HistoryPeriod.Day || finishedHours.isEmpty()) hours else finishedHours,
    )

    return HistoryUiState(
        period = period,
        day = day,
        hasOlderDay = date > days.first().date,
        hasNewerDay = date < today.date,
        bars = if (period == HistoryPeriod.Day) {
            createHourBars(day, activity)
        } else {
            createChartBars(days, period)
        },
        periodStatistics = calculatePeriodStatistics(days, period),
        activity = activity,
        activityWithToday = calculateActivityStatistics(hours),
        weekdayAverages = calculateWeekdayAverages(days, period),
        overallStatistics = calculateOverallStatistics(days),
    )
}
