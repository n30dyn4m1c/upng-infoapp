package app.upnghub.feature.help

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.upnghub.core.data.ContentRepository
import app.upnghub.core.model.Contact
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class GetHelpViewModel @Inject constructor(repository: ContentRepository) : ViewModel() {
    /** Null while loading. The urgent contacts are part of the bundled seed, so they work offline. */
    val contacts: StateFlow<List<Contact>?> = repository.urgentContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@HiltViewModel
class ContactsViewModel @Inject constructor(repository: ContentRepository) : ViewModel() {
    /** Offices first, then urgent services, each in content order. */
    val contacts: StateFlow<List<Contact>?> = repository.contacts()
        .map { list -> list.sortedWith(compareBy<Contact> { it.urgent }.thenBy { it.order }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
