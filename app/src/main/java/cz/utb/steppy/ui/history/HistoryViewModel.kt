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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class HistoryUiState(
    val week: List<DaySummary>,
    val totalGoalMetCount: Int,
) {
    val weekGoalMetCount: Int get() = week.count { it.isGoalMet }
    val weekSteps: Int get() = week.sumOf { it.steps }

    /** Null when there are no steps in the whole week. */
    val bestDay: DaySummary? get() = week.maxByOrNull { it.steps }?.takeIf { it.steps > 0 }
}

class HistoryViewModel(stepsRepository: StepsRepository) : ViewModel() {

    /** Null until the first data is read from the database. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HistoryUiState?> = currentDate()
        .flatMapLatest { today ->
            combine(
                stepsRepository.observeLastWeek(today),
                stepsRepository.goalMetCount,
            ) { week, totalGoalMetCount -> HistoryUiState(week, totalGoalMetCount) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SteppyApplication
                HistoryViewModel(app.stepsRepository)
            }
        }
    }
}
