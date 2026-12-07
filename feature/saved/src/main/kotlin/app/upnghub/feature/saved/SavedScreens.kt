package app.upnghub.feature.saved

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.EmptyState
import app.upnghub.core.designsystem.HubThemeTokens
import app.upnghub.core.designsystem.MetaText
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.ui.GetHelpAction
import app.upnghub.core.ui.HubTopBar

/** Saved guides (stored on the phone, available offline) and checklist progress. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(
    onOpenGuide: (String) -> Unit,
    onOpenChecklist: () -> Unit,
    viewModel: SavedViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.saved_title)) }, actions = { GetHelpAction() }) },
    ) { padding ->
        val s = state ?: return@Scaffold
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            if (s.checklist.total > 0) {
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.checklist_title)) },
                        supportingContent = {
                            Column {
                                Text(stringResource(R.string.checklist_progress, s.checklist.done, s.checklist.total))
                                LinearProgressIndicator(
                                    progress = { s.checklist.done / s.checklist.total.toFloat() },
                                    color = HubThemeTokens.brand.gold,
                                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.s),
                                )
                            }
                        },
                        leadingContent = { Icon(Icons.Outlined.Checklist, contentDescription = null) },
                        trailingContent = { Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null) },
                        modifier = Modifier.clickable(onClick = onOpenChecklist),
                    )
                }
            }
            item { SectionHeader(stringResource(R.string.saved_guides)) }
            if (s.guides.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.BookmarkBorder,
                        title = stringResource(R.string.saved_empty_title),
                        message = stringResource(R.string.saved_empty_message),
                    )
                }
            }
            items(s.guides, key = { it.slug }) { guide ->
                ListItem(
                    headlineContent = { Text(guide.title) },
                    supportingContent = guide.summary.takeIf { it.isNotBlank() }?.let { { Text(it, maxLines = 2) } },
                    trailingContent = {
                        IconButton(onClick = { viewModel.unsave(guide.slug) }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.saved_remove, guide.title))
                        }
                    },
                    modifier = Modifier.clickable { onOpenGuide(guide.slug) },
                )
            }
        }
    }
}

/** The new-student checklist. Ticks are stored on the phone only. */
@Composable
fun ChecklistScreen(
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenGetHelp: () -> Unit,
    viewModel: ChecklistViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(topBar = { HubTopBar(stringResource(R.string.checklist_title), onBack = onBack) }) { padding ->
        val s = state ?: return@Scaffold
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item {
                Column(Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s)) {
                    Text(stringResource(R.string.checklist_intro), style = MaterialTheme.typography.bodyLarge)
                    MetaText(
                        stringResource(R.string.checklist_progress, s.items.count { it.id in s.done }, s.items.size),
                        Modifier.padding(top = Spacing.s),
                    )
                }
            }
            items(s.items, key = { it.id }) { item ->
                val done = item.id in s.done
                val guide = item.guide
                ListItem(
                    leadingContent = {
                        Checkbox(checked = done, onCheckedChange = null)
                    },
                    headlineContent = {
                        Text(item.title, textDecoration = if (done) TextDecoration.LineThrough else null)
                    },
                    supportingContent = {
                        TextButton(
                            onClick = { if (guide != null) onOpenGuide(guide) else onOpenGetHelp() },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(stringResource(if (guide != null) R.string.checklist_how else R.string.checklist_open_help))
                        }
                    },
                    modifier = Modifier.toggleable(
                        value = done,
                        role = Role.Checkbox,
                        onValueChange = { viewModel.setDone(item.id, it) },
                    ),
                )
            }
        }
    }
}


