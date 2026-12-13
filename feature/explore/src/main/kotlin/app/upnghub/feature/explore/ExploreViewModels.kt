package app.upnghub.feature.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.model.Link
import app.upnghub.core.model.Topic
import app.upnghub.core.model.TopicDetail
import app.upnghub.core.model.Troubleshooter
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** null while loading. */
@HiltViewModel
class ExploreViewModel @Inject constructor(repository: ContentRepository) : ViewModel() {
    val topics: StateFlow<List<Topic>?> = repository.topics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

sealed interface TopicUiState {
    data object Loading : TopicUiState
    data object NotFound : TopicUiState
    data class Ready(val detail: TopicDetail, val troubleshooters: List<Troubleshooter> = emptyList()) : TopicUiState
}

@HiltViewModel(assistedFactory = TopicViewModel.Factory::class)
class TopicViewModel @AssistedInject constructor(
    @Assisted slug: String,
    repository: ContentRepository,
) : ViewModel() {
    val uiState: StateFlow<TopicUiState> = combine(repository.topicDetail(slug), repository.troubleshooters()) { detail, trees ->
        if (detail == null) TopicUiState.NotFound else TopicUiState.Ready(detail, trees.filter { it.topic == slug })
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TopicUiState.Loading)

    @AssistedFactory
    interface Factory {
        fun create(slug: String): TopicViewModel
    }
}

@HiltViewModel
class SystemsViewModel @Inject constructor(repository: ContentRepository) : ViewModel() {
    val systems: StateFlow<List<Link>?> = repository.systems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
