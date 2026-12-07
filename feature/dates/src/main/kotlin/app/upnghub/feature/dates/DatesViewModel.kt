package app.upnghub.feature.dates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.model.KeyDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class DatesUiState(
    val upcoming: List<KeyDate>,
    /** Most recent first. */
    val past: List<KeyDate>,
)

@HiltViewModel
class DatesViewModel @Inject constructor(repository: ContentRepository) : ViewModel() {
    val uiState: StateFlow<DatesUiState?> = repository.keyDates()
        .map { dates ->
            val today = LocalDate.now()
            val (past, upcoming) = dates.partition { it.isPast(today) }
            DatesUiState(upcoming = upcoming, past = past.sortedByDescending { it.last })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
