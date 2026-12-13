package app.upnghub.feature.troubleshoot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.data.HubPreferences
import app.upnghub.core.model.Guide
import app.upnghub.core.model.Troubleshooter
import app.upnghub.core.model.TroubleshooterOutcome
import app.upnghub.core.model.TroubleshooterRun
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TroubleshootersViewModel @Inject constructor(repository: ContentRepository) : ViewModel() {
    /** Null while loading. */
    val troubleshooters: StateFlow<List<Troubleshooter>?> = repository.troubleshooters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

sealed interface TroubleshooterUiState {
    data object Loading : TroubleshooterUiState
    data object NotFound : TroubleshooterUiState
    data class Ready(
        val run: TroubleshooterRun,
        /** The guide a Resolved outcome points to, once loaded. */
        val resolvedGuide: Guide?,
        /** The student answered "Yes" to "Did this solve your problem?". */
        val markedSolved: Boolean,
    ) : TroubleshooterUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = TroubleshooterViewModel.Factory::class)
class TroubleshooterViewModel @AssistedInject constructor(
    @Assisted private val id: String,
    private val repository: ContentRepository,
    private val preferences: HubPreferences,
) : ViewModel() {
    /** The student's walk through the tree. Null until the tree has loaded. */
    private val run = MutableStateFlow<TroubleshooterRun?>(null)
    private val markedSolved = MutableStateFlow(false)
    private val tree = repository.troubleshooter(id)

    init {
        viewModelScope.launch {
            tree.collect { loaded ->
                // Start (or restart after a content update changed the tree) without losing progress otherwise.
                if (loaded != null && run.value?.tree != loaded) run.value = TroubleshooterRun(loaded)
            }
        }
    }

    private val resolvedGuide = run.flatMapLatest { current ->
        val slug = (current?.outcome as? TroubleshooterOutcome.Resolved)?.guideSlug
        if (slug == null) flowOf(null) else repository.guide(slug)
    }

    val uiState: StateFlow<TroubleshooterUiState> = combine(tree, run, resolvedGuide, markedSolved) { loaded, current, guide, solved ->
        when {
            loaded == null && current == null -> TroubleshooterUiState.NotFound
            current == null -> TroubleshooterUiState.Loading
            else -> TroubleshooterUiState.Ready(current, guide, solved)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TroubleshooterUiState.Loading)

    fun choose(index: Int) = run.update { it?.choose(index) }

    fun back() {
        markedSolved.value = false
        run.update { it?.back() }
    }

    fun restart() {
        markedSolved.value = false
        run.update { it?.restart() }
    }

    /** "Yes, it's solved": counted only on this phone (KCS helpfulness, no tracking). */
    fun markSolved() {
        val slug = (run.value?.outcome as? TroubleshooterOutcome.Resolved)?.guideSlug ?: return
        if (markedSolved.value) return
        markedSolved.value = true
        viewModelScope.launch { preferences.markHelpful(slug) }
    }

    fun notSolved() = run.update { it?.notSolved() }

    @AssistedFactory
    interface Factory {
        fun create(id: String): TroubleshooterViewModel
    }
}
