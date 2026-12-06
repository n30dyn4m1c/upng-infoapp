package app.upnghub.feature.notices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.NoticeRepository
import app.upnghub.core.data.NotificationSettingsRepository
import app.upnghub.core.data.SyncManager
import app.upnghub.core.data.SyncResult
import app.upnghub.core.model.Notice
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

sealed interface NoticeUiState {
    data object Loading : NoticeUiState

    /** The notice isn't on the phone yet (a push can arrive before the next sync): fetching it. */
    data object Fetching : NoticeUiState

    data class NotFound(val canRetry: Boolean) : NoticeUiState

    data class Ready(
        val notice: Notice,
        val expired: Boolean,
        /** Show the one-time "turn on alerts" card (the plan asks after the first notice view). */
        val offerAlerts: Boolean,
    ) : NoticeUiState
}

@HiltViewModel(assistedFactory = NoticeViewModel.Factory::class)
class NoticeViewModel @AssistedInject constructor(
    @Assisted private val id: String,
    private val notices: NoticeRepository,
    private val notificationSettings: NotificationSettingsRepository,
    private val syncManager: SyncManager,
) : ViewModel() {
    private enum class Fetch { NOT_TRIED, RUNNING, DONE_ONLINE, DONE_OFFLINE }

    private val fetch = MutableStateFlow(Fetch.NOT_TRIED)
    private var markedRead = false

    val uiState: StateFlow<NoticeUiState> = combine(
        notices.notice(id).onEach { notice ->
            if (notice == null) {
                fetchOnce()
            } else if (!markedRead) {
                markedRead = true
                notices.markRead(id)
            }
        },
        notificationSettings.settings,
        fetch,
    ) { notice, settings, fetchState ->
        when {
            notice != null -> NoticeUiState.Ready(
                notice = notice,
                expired = notice.isExpired(Instant.now()),
                offerAlerts = settings.pushAvailable && !settings.promptShown,
            )
            fetchState == Fetch.NOT_TRIED -> NoticeUiState.Loading
            fetchState == Fetch.RUNNING -> NoticeUiState.Fetching
            else -> NoticeUiState.NotFound(canRetry = fetchState == Fetch.DONE_OFFLINE)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NoticeUiState.Loading)

    fun retry() {
        fetch.value = Fetch.NOT_TRIED
        fetchOnce()
    }

    fun onAlertPromptAnswered() {
        viewModelScope.launch { notificationSettings.markPromptShown() }
    }

    private fun fetchOnce() {
        if (fetch.value != Fetch.NOT_TRIED) return
        fetch.value = Fetch.RUNNING
        viewModelScope.launch {
            fetch.value = when (syncManager.sync(force = true)) {
                is SyncResult.Failed -> Fetch.DONE_OFFLINE
                else -> Fetch.DONE_ONLINE
            }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(id: String): NoticeViewModel
    }
}
