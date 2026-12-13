package app.upnghub.feature.help

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.Connectivity
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.data.HubPreferences
import app.upnghub.core.model.Campus
import app.upnghub.core.model.ServiceStatus
import app.upnghub.core.model.StudentType
import app.upnghub.core.model.Topic
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the screen that opened Prepare help request already knows. All optional. */
data class HelpRequestArgs(
    /** A topic slug, or "other". */
    val category: String? = null,
    val guideSlug: String? = null,
    val troubleshooterId: String? = null,
    /** "Question → Answer" lines from the troubleshooter. */
    val path: List<String> = emptyList(),
)

/** The student's answers. Campus and student type start from the setup answers. */
data class HelpRequestForm(
    val campus: Campus? = null,
    val category: String? = null,
    /** A service status id, or null for "not sure". */
    val systemId: String? = null,
    val studentType: StudentType? = null,
    val description: String = "",
)

data class HelpRequestUiState(
    val form: HelpRequestForm = HelpRequestForm(),
    val topics: List<Topic> = emptyList(),
    val systems: List<ServiceStatus> = emptyList(),
    val triedGuideTitle: String? = null,
    val troubleshooterTitle: String? = null,
    val path: List<String> = emptyList(),
    val online: Boolean = true,
    /** The ICT Division's email from contacts.json, if it has one. */
    val escalationEmail: String? = null,
    val escalationName: String? = null,
)

@HiltViewModel(assistedFactory = HelpRequestViewModel.Factory::class)
class HelpRequestViewModel @AssistedInject constructor(
    @Assisted private val args: HelpRequestArgs,
    repository: ContentRepository,
    preferences: HubPreferences,
    connectivity: Connectivity,
) : ViewModel() {
    private val form = MutableStateFlow(HelpRequestForm(category = args.category))

    init {
        viewModelScope.launch {
            val profile = preferences.profile.first()
            form.update { it.copy(campus = it.campus ?: profile.campus, studentType = it.studentType ?: profile.studentType) }
        }
    }

    private val context = combine(
        args.guideSlug?.let { slug -> repository.guide(slug).map { it?.title } } ?: flowOf(null),
        args.troubleshooterId?.let { id -> repository.troubleshooter(id).map { it?.title } } ?: flowOf(null),
        repository.escalationContact(),
    ) { guide, tree, contact -> Triple(guide, tree, contact) }

    val uiState: StateFlow<HelpRequestUiState> = combine(
        form,
        repository.topics(),
        repository.serviceStatus(),
        context,
        connectivity.isOnline,
    ) { form, topics, systems, (guide, tree, contact), online ->
        HelpRequestUiState(
            form = form,
            topics = topics,
            // Only systems for the chosen campus (or all, if none chosen).
            systems = systems.filter { form.campus == null || it.campusScope.isEmpty() || form.campus in it.campusScope },
            triedGuideTitle = guide,
            troubleshooterTitle = tree,
            path = args.path,
            online = online,
            escalationEmail = contact?.emails?.firstOrNull(),
            escalationName = contact?.name,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HelpRequestUiState(form = form.value, path = args.path))

    fun update(change: (HelpRequestForm) -> HelpRequestForm) = form.update(change)

    @AssistedFactory
    interface Factory {
        fun create(args: HelpRequestArgs): HelpRequestViewModel
    }
}
