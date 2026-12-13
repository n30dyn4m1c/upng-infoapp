package app.upnghub.feature.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.data.HubPreferences
import app.upnghub.core.model.Contact
import app.upnghub.core.model.Freshness
import app.upnghub.core.model.Guide
import app.upnghub.core.model.Link
import app.upnghub.core.model.freshness
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface GuideUiState {
    data object Loading : GuideUiState
    data object NotFound : GuideUiState
    data class Ready(
        val guide: Guide,
        val related: List<Guide>,
        val links: List<Link>,
        val contacts: List<Contact>,
        val freshness: Freshness,
        val saved: Boolean,
        /** Answered "Yes" to "Did this solve your problem?" on this visit. */
        val answeredHelpful: Boolean = false,
    ) : GuideUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = GuideViewModel.Factory::class)
class GuideViewModel @AssistedInject constructor(
    @Assisted private val slug: String,
    repository: ContentRepository,
    private val preferences: HubPreferences,
) : ViewModel() {
    private val guide = repository.guide(slug)
    private val answeredHelpful = MutableStateFlow(false)

    private val ready: Flow<GuideUiState> = combine(
        guide,
        repository.relatedGuides(slug),
        guide.flatMapLatest { repository.links(it?.links.orEmpty()) },
        guide.flatMapLatest { repository.contacts(it?.contacts.orEmpty()) },
        preferences.savedGuides,
    ) { guide, related, links, contacts, saved ->
        if (guide == null) {
            GuideUiState.NotFound
        } else {
            GuideUiState.Ready(
                guide = guide,
                related = related,
                links = links,
                contacts = contacts,
                freshness = guide.freshness(LocalDate.now()),
                saved = slug in saved,
            )
        }
    }

    val uiState: StateFlow<GuideUiState> = combine(ready, answeredHelpful) { state, answered ->
        if (state is GuideUiState.Ready) state.copy(answeredHelpful = answered) else state
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GuideUiState.Loading)

    /** "Yes, this solved it": a local count only (DataStore), never sent anywhere. */
    fun markHelpful() {
        if (answeredHelpful.value) return
        answeredHelpful.value = true
        viewModelScope.launch { preferences.markHelpful(slug) }
    }

    fun setSaved(saved: Boolean) {
        viewModelScope.launch { preferences.setGuideSaved(slug, saved) }
    }

    @AssistedFactory
    interface Factory {
        fun create(slug: String): GuideViewModel
    }
}

