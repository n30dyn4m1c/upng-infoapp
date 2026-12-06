package app.upnghub.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.data.SyncManager
import app.upnghub.core.model.ContentStatus
import app.upnghub.core.model.Guide
import app.upnghub.core.model.Link
import app.upnghub.core.model.Survey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val loading: Boolean = true,
    val systems: List<Link> = emptyList(),
    val popularGuides: List<Guide> = emptyList(),
    val openSurveys: List<Survey> = emptyList(),
    val status: ContentStatus? = null,
    val refreshing: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    repository: ContentRepository,
    private val syncManager: SyncManager,
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = combine(
        repository.systems(),
        repository.popularGuides(),
        repository.openSurveys(),
        repository.contentStatus(),
        syncManager.state,
    ) { systems, guides, surveys, status, sync ->
        HomeUiState(
            loading = false,
            systems = systems.take(MAX_SYSTEMS),
            popularGuides = guides,
            openSurveys = surveys,
            status = status,
            refreshing = sync.isSyncing,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun refresh() {
        viewModelScope.launch { syncManager.sync(force = true) }
    }

    private companion object {
        const val MAX_SYSTEMS = 8
    }
}
