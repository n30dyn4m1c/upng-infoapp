package app.upnghub.feature.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.data.HubPreferences
import app.upnghub.core.model.ChecklistItem
import app.upnghub.core.model.Guide
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChecklistProgress(val done: Int, val total: Int)

data class SavedUiState(
    val guides: List<Guide>,
    val checklist: ChecklistProgress,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SavedViewModel @Inject constructor(
    repository: ContentRepository,
    private val preferences: HubPreferences,
) : ViewModel() {
    val uiState: StateFlow<SavedUiState?> = combine(
        preferences.savedGuides.flatMapLatest { repository.guides(it.sorted()) },
        repository.checklist(),
        preferences.checklistDone,
    ) { guides, items, done ->
        SavedUiState(guides, ChecklistProgress(items.count { it.id in done }, items.size))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun unsave(slug: String) {
        viewModelScope.launch { preferences.setGuideSaved(slug, false) }
    }
}

data class ChecklistUiState(
    val items: List<ChecklistItem>,
    val done: Set<String>,
)

@HiltViewModel
class ChecklistViewModel @Inject constructor(
    repository: ContentRepository,
    private val preferences: HubPreferences,
) : ViewModel() {
    val uiState: StateFlow<ChecklistUiState?> = combine(repository.checklist(), preferences.checklistDone, ::ChecklistUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setDone(id: String, done: Boolean) {
        viewModelScope.launch { preferences.setChecklistItemDone(id, done) }
    }
}
