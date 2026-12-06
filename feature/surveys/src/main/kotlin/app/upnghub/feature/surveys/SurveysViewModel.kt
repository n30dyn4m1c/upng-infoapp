package app.upnghub.feature.surveys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.model.Survey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import javax.inject.Inject

data class SurveysUiState(
    val loading: Boolean = true,
    val open: List<Survey> = emptyList(),
    val closed: List<Survey> = emptyList(),
)

/**
 * Phase 1 surveys are links to external forms. Native surveys with sign-in arrive in phase 3,
 * and only this module will depend on the auth module.
 */
@HiltViewModel
class SurveysViewModel @Inject constructor(repository: ContentRepository) : ViewModel() {
    val uiState: StateFlow<SurveysUiState> = repository.surveys().map { surveys ->
        val now = Instant.now()
        val (open, closed) = surveys.partition { it.isOpen(now) }
        SurveysUiState(loading = false, open = open, closed = closed.filter { it.closesAt?.isBefore(now) == true })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SurveysUiState())
}
