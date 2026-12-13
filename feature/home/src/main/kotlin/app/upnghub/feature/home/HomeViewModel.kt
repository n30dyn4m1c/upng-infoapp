package app.upnghub.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.Connectivity
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.data.HubPreferences
import app.upnghub.core.data.SyncManager
import app.upnghub.core.model.ContentStatus
import app.upnghub.core.model.Guide
import app.upnghub.core.model.KeyDate
import app.upnghub.core.model.Link
import app.upnghub.core.model.ServiceState
import app.upnghub.core.model.ServiceStatus
import app.upnghub.core.model.StatusFreshness
import app.upnghub.core.model.overallState
import app.upnghub.core.model.statusFreshness
import app.upnghub.core.model.StudentType
import app.upnghub.core.model.Survey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

data class ChecklistCard(val done: Int, val total: Int)

/** The service status strip: the student's campus systems and how fresh the information is. */
data class StatusCard(
    val services: List<ServiceStatus>,
    val overall: ServiceState,
    val freshness: StatusFreshness,
    /** The last successful check with the hosted bundle, or when the bundled content was built. */
    val checkedAt: Instant?,
    /** False when the app has no hosted bundle to refresh from (built-in content only). */
    val canRefresh: Boolean,
) {
    val problems: List<ServiceStatus> get() = services.filter { it.state.isProblem }
}

/** Shared by Home and the status screen, so both always agree. */
internal fun statusCard(services: List<ServiceStatus>, content: ContentStatus, online: Boolean, now: Instant = Instant.now()) =
    StatusCard(
        services = services,
        overall = services.overallState(),
        freshness = statusFreshness(content.source, content.lastSyncedAt, now, online),
        checkedAt = content.lastSyncedAt ?: content.builtAt,
        canRefresh = content.syncEnabled,
    )

data class HomeUiState(
    val loading: Boolean = true,
    /** Time-critical dates only (proposal: 0–2 cards, never filler). */
    val rightNow: List<KeyDate> = emptyList(),
    val systems: List<Link> = emptyList(),
    val checklist: ChecklistCard? = null,
    val popularGuides: List<Guide> = emptyList(),
    val openSurveys: List<Survey> = emptyList(),
    val status: ContentStatus? = null,
    val online: Boolean = true,
    val refreshing: Boolean = false,
    val serviceStatus: StatusCard? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    repository: ContentRepository,
    private val preferences: HubPreferences,
    private val syncManager: SyncManager,
    connectivity: Connectivity,
) : ViewModel() {
    private val checklistCard = combine(
        repository.checklist(),
        preferences.checklistDone,
        preferences.checklistHidden,
        preferences.profile,
    ) { items, done, hidden, profile ->
        val total = items.size
        val count = items.count { it.id in done }
        // New students only, until finished or dismissed. Everyone can open it from Browse.
        if (profile.studentType == StudentType.NEW && !hidden && total > 0 && count < total) ChecklistCard(count, total) else null
    }

    private val content = combine(
        repository.keyDates(),
        repository.systemsForProfile(),
        repository.popularGuides(),
        repository.openSurveys(),
        checklistCard,
    ) { dates, systems, guides, surveys, checklist ->
        val today = LocalDate.now()
        HomeUiState(
            loading = false,
            rightNow = dates.filter { it.isRightNow(today) }.take(MAX_RIGHT_NOW),
            systems = systems.take(MAX_SYSTEMS),
            checklist = checklist,
            popularGuides = guides.take(MAX_POPULAR),
            openSurveys = surveys,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        content,
        repository.contentStatus(),
        connectivity.isOnline,
        syncManager.state,
        repository.serviceStatusForProfile(),
    ) { state, status, online, sync, services ->
        state.copy(
            status = status,
            online = online,
            refreshing = sync.isSyncing,
            serviceStatus = if (services.isEmpty()) null else statusCard(services, status, online),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun refresh() {
        viewModelScope.launch { syncManager.sync(force = true) }
    }

    fun hideChecklist() {
        viewModelScope.launch { preferences.setChecklistHidden(true) }
    }

    private companion object {
        const val MAX_SYSTEMS = 4
        const val MAX_RIGHT_NOW = 2
        const val MAX_POPULAR = 6
    }
}

@HiltViewModel
class ServiceStatusViewModel @Inject constructor(
    repository: ContentRepository,
    private val syncManager: SyncManager,
    connectivity: Connectivity,
) : ViewModel() {
    /** Null while loading. */
    val card: StateFlow<StatusCard?> = combine(
        repository.serviceStatusForProfile(),
        repository.contentStatus(),
        connectivity.isOnline,
    ) { services, content, online -> statusCard(services, content, online) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val refreshing: StateFlow<Boolean> = syncManager.state
        .map { it.isSyncing }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun refresh() {
        viewModelScope.launch { syncManager.sync(force = true) }
    }
}
