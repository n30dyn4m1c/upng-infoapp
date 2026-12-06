package app.upnghub.feature.faq

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.model.Faq
import app.upnghub.core.model.Topic
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class FaqsUiState(
    val loading: Boolean = true,
    /** Topics that have at least one FAQ, in topic order. */
    val topics: List<Topic> = emptyList(),
    val selectedTopic: String? = null,
    val faqs: List<Faq> = emptyList(),
)

@HiltViewModel(assistedFactory = FaqsViewModel.Factory::class)
class FaqsViewModel @AssistedInject constructor(
    @Assisted initialTopic: String?,
    repository: ContentRepository,
) : ViewModel() {
    private val selected = MutableStateFlow(initialTopic)

    val uiState: StateFlow<FaqsUiState> = combine(repository.topics(), repository.faqs(), selected) { topics, faqs, topic ->
        val withFaqs = faqs.map { it.topic }.toSet()
        val topicOrder = topics.withIndex().associate { (i, t) -> t.slug to i }
        FaqsUiState(
            loading = false,
            topics = topics.filter { it.slug in withFaqs },
            selectedTopic = topic,
            faqs = faqs
                .filter { topic == null || it.topic == topic }
                .sortedBy { topicOrder[it.topic] ?: Int.MAX_VALUE },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FaqsUiState(selectedTopic = initialTopic))

    fun select(topic: String?) {
        selected.value = topic
    }

    @AssistedFactory
    interface Factory {
        fun create(initialTopic: String?): FaqsViewModel
    }
}
