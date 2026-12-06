package app.upnghub.feature.notices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.NotificationSettingsRepository
import app.upnghub.core.model.NotificationSettings
import app.upnghub.core.model.PushTopic
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationSettingsViewModel @Inject constructor(
    private val repository: NotificationSettingsRepository,
) : ViewModel() {
    val settings: StateFlow<NotificationSettings?> =
        repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setTopicEnabled(topic: PushTopic, enabled: Boolean) {
        viewModelScope.launch { repository.setTopicEnabled(topic, enabled) }
    }
}
