package app.upnghub.feature.notices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.NoticeRepository
import app.upnghub.core.data.SyncManager
import app.upnghub.core.model.Notice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NoticesUiState(
    val loading: Boolean = true,
    /** Notices in the selected category: pinned first, then newest first. */
    val notices: List<Notice> = emptyList(),
    /** Categories that have at least one notice, in first-seen order. */
    val categories: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val unreadCount: Int = 0,
    val refreshing: Boolean = false,
)

@HiltViewModel
class NoticesViewModel @Inject constructor(
    private val notices: NoticeRepository,
    private val syncManager: SyncManager,
) : ViewModel() {
    private val selectedCategory = MutableStateFlow<String?>(null)

    val uiState: StateFlow<NoticesUiState> = combine(
        notices.activeNotices(),
        selectedCategory,
        syncManager.state,
    ) { all, selected, sync ->
        val categories = all.map { it.category }.distinct()
        val category = selected?.takeIf { it in categories }
        NoticesUiState(
            loading = false,
            notices = if (category == null) all else all.filter { it.category == category },
            categories = categories,
            selectedCategory = category,
            unreadCount = all.count { !it.isRead },
            refreshing = sync.isSyncing,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NoticesUiState())

    fun selectCategory(category: String?) {
        selectedCategory.value = category
    }

    fun refresh() {
        viewModelScope.launch { syncManager.sync(force = true) }
    }

    fun markAllRead() {
        viewModelScope.launch { notices.markAllRead() }
    }
}
