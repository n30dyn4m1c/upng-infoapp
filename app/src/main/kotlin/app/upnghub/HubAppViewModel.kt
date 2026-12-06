package app.upnghub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.NoticeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** State for the app shell: the unread badge on the Notices tab. */
@HiltViewModel
class HubAppViewModel @Inject constructor(notices: NoticeRepository) : ViewModel() {
    val unreadNotices: StateFlow<Int> =
        notices.unreadCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
