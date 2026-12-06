package app.upnghub.feature.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.model.Guide
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

sealed interface GuideUiState {
    data object Loading : GuideUiState
    data object NotFound : GuideUiState
    data class Ready(val guide: Guide, val related: List<Guide>) : GuideUiState
}

@HiltViewModel(assistedFactory = GuideViewModel.Factory::class)
class GuideViewModel @AssistedInject constructor(
    @Assisted slug: String,
    repository: ContentRepository,
) : ViewModel() {
    val uiState: StateFlow<GuideUiState> = combine(
        repository.guide(slug),
        repository.relatedGuides(slug),
    ) { guide, related ->
        if (guide == null) GuideUiState.NotFound else GuideUiState.Ready(guide, related)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GuideUiState.Loading)

    @AssistedFactory
    interface Factory {
        fun create(slug: String): GuideViewModel
    }
}
