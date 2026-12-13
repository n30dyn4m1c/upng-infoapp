package app.upnghub.feature.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.HubIcons
import app.upnghub.core.designsystem.MetaText
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.ui.ContactCard
import app.upnghub.core.ui.HubTopBar

/**
 * Get help now (proposal flow E). Designed for stress: big buttons, no search, no animation,
 * and it always works offline.
 */
@Composable
fun GetHelpScreen(
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenContacts: () -> Unit,
    onOpenTroubleshooters: () -> Unit = {},
    onPrepareRequest: () -> Unit = {},
    viewModel: GetHelpViewModel = hiltViewModel(),
) {
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    Scaffold(topBar = { HubTopBar(stringResource(R.string.help_title), onBack = onBack, showGetHelp = false) }) { padding ->
        val list = contacts
        if (list == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            item {
                Text(stringResource(R.string.help_intro), style = MaterialTheme.typography.bodyLarge)
            }
            items(list, key = { it.id }) { contact ->
                ContactCard(contact, onOpenGuide = onOpenGuide, prominent = true)
            }
            item {
                ActionCard(
                    icon = HubIcons.Troubleshoot,
                    title = stringResource(R.string.help_fix_step_by_step),
                    summary = stringResource(R.string.help_fix_step_by_step_summary),
                    onClick = onOpenTroubleshooters,
                )
            }
            item {
                ActionCard(
                    icon = Icons.Outlined.EditNote,
                    title = stringResource(R.string.help_prepare_request),
                    summary = stringResource(R.string.help_prepare_request_summary),
                    onClick = onPrepareRequest,
                )
            }
            item {
                TextButton(onClick = onOpenContacts) { Text(stringResource(R.string.help_all_contacts)) }
            }
        }
    }
}

@Composable
private fun ActionCard(icon: ImageVector, title: String, summary: String, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick) {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = { Text(summary) },
            leadingContent = { Icon(icon, contentDescription = null) },
        )
    }
}

/** Every office and service, with Call and Email buttons. */
@Composable
fun ContactsScreen(
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
    highlightId: String? = null,
    viewModel: ContactsViewModel = hiltViewModel(),
) {
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    Scaffold(topBar = { HubTopBar(stringResource(R.string.contacts_title), onBack = onBack) }) { padding ->
        val list = contacts
        if (list == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LaunchedEffect(highlightId, list) {
            // Opened from search: scroll to that contact (+1 for the intro item).
            val index = list.indexOfFirst { it.id == highlightId }
            if (index >= 0) listState.scrollToItem(index + 1)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(bottom = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            item {
                MetaText(stringResource(R.string.contacts_intro), Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s))
            }
            items(list, key = { it.id }) { contact ->
                ContactCard(contact, onOpenGuide = onOpenGuide, modifier = Modifier.padding(horizontal = Spacing.m))
            }
            if (list.isEmpty()) {
                item { SectionHeader(stringResource(R.string.contacts_empty)) }
            }
        }
    }
}
