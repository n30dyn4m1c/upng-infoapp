package app.upnghub.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.data.HubPreferences
import app.upnghub.core.data.SyncManager
import app.upnghub.core.data.SyncResult
import app.upnghub.core.data.SyncScheduler
import app.upnghub.core.model.ContentStatus
import app.upnghub.core.model.StudentProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MoreUiState(
    val status: ContentStatus? = null,
    val dataSaver: Boolean = false,
    val syncing: Boolean = false,
    val lastResult: SyncResult? = null,
    val profile: StudentProfile = StudentProfile(),
)

@HiltViewModel
class MoreViewModel @Inject constructor(
    repository: ContentRepository,
    private val preferences: HubPreferences,
    private val syncManager: SyncManager,
    private val scheduler: SyncScheduler,
) : ViewModel() {
    private val lastResult = MutableStateFlow<SyncResult?>(null)

    val uiState: StateFlow<MoreUiState> = combine(
        repository.contentStatus(),
        preferences.dataSaver,
        syncManager.state,
        lastResult,
        preferences.profile,
    ) { status, dataSaver, sync, result, profile ->
        MoreUiState(status, dataSaver, sync.isSyncing, result, profile)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MoreUiState())

    fun setDataSaver(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDataSaver(enabled)
            scheduler.schedule()
        }
    }

    fun setProfile(profile: StudentProfile) {
        viewModelScope.launch { preferences.saveProfile(profile) }
    }

    fun checkForUpdates() {
        viewModelScope.launch { lastResult.value = syncManager.sync(force = true) }
    }
}
