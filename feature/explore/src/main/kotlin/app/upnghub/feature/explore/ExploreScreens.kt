package app.upnghub.feature.explore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.EmptyState
import app.upnghub.core.designsystem.HubIcons
import app.upnghub.core.designsystem.HubThemeTokens
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.ui.ContactCard
import app.upnghub.core.ui.FaqItem
import app.upnghub.core.ui.GetHelpAction
import app.upnghub.core.ui.GuideRow
import app.upnghub.core.ui.HubTopBar
import app.upnghub.core.ui.LinkRow
import app.upnghub.core.ui.openExternalUrl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onOpenTopic: (String) -> Unit,
    onOpenSystems: () -> Unit,
    onOpenFaqs: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenChecklist: () -> Unit,
    onOpenSearch: () -> Unit,
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val topics by viewModel.topics.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.explore_title)) },
                actions = {
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.explore_search))
                    }
                    GetHelpAction()
                },
            )
        },
    ) { padding ->
        val list = topics
        if (list == null) {
            Loading(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.explore_all_systems)) },
                    supportingContent = { Text(stringResource(R.string.explore_all_systems_summary)) },
                    leadingContent = { Icon(Icons.Outlined.Apps, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenSystems),
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.explore_contacts)) },
                    supportingContent = { Text(stringResource(R.string.explore_contacts_summary)) },
                    leadingContent = { Icon(Icons.Outlined.ContactPhone, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenContacts),
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.explore_checklist)) },
                    supportingContent = { Text(stringResource(R.string.explore_checklist_summary)) },
                    leadingContent = { Icon(Icons.Outlined.Checklist, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenChecklist),
                )
            }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.explore_all_faqs)) },
                    supportingContent = { Text(stringResource(R.string.explore_all_faqs_summary)) },
                    leadingContent = { Icon(HubIcons.Faq, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenFaqs),
                )
                HorizontalDivider()
            }
            item { SectionHeader(stringResource(R.string.explore_topics)) }
            items(list, key = { it.slug }) { topic ->
                ListItem(
                    headlineContent = { Text(topic.title) },
                    supportingContent = topic.summary.takeIf { it.isNotBlank() }?.let { { Text(it) } },
                    leadingContent = {
                        Icon(HubIcons.topic(topic.icon), contentDescription = null, tint = HubThemeTokens.brand.formalAccent)
                    },
                    trailingContent = { Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null) },
                    modifier = Modifier.clickable { onOpenTopic(topic.slug) },
                )
            }
        }
    }
}

/** The core page of the app: guides, FAQs and links for one topic. */
@Composable
fun TopicScreen(
    slug: String,
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenTroubleshooter: (String) -> Unit = {},
    viewModel: TopicViewModel = hiltViewModel<TopicViewModel, TopicViewModel.Factory> { it.create(slug) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val title = (state as? TopicUiState.Ready)?.detail?.topic?.title.orEmpty()
    Scaffold(topBar = { HubTopBar(title = title, onBack = onBack) }) { padding ->
        when (val s = state) {
            TopicUiState.Loading -> Loading(Modifier.padding(padding))
            TopicUiState.NotFound -> NotFound(Modifier.padding(padding))
            is TopicUiState.Ready -> {
                val detail = s.detail
                LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
                    if (detail.topic.summary.isNotBlank()) {
                        item {
                            Text(
                                detail.topic.summary,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
                            )
                        }
                    }
                    if (detail.guides.isEmpty() && detail.faqs.isEmpty() && detail.links.isEmpty() && detail.contacts.isEmpty()) {
                        item {
                            EmptyState(
                                icon = Icons.Outlined.Construction,
                                title = stringResource(R.string.topic_empty_title),
                                message = stringResource(R.string.topic_empty_message),
                                action = {
                                    TextButton(onClick = { context.openExternalUrl(UPNG_WEBSITE) }) {
                                        Text(stringResource(R.string.topic_empty_action))
                                    }
                                },
                            )
                        }
                    }
                    if (s.troubleshooters.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.topic_troubleshooters)) }
                        items(s.troubleshooters, key = { "t-" + it.id }) { tree ->
                            ListItem(
                                headlineContent = { Text(tree.title) },
                                supportingContent = { Text(tree.summary) },
                                leadingContent = { Icon(HubIcons.Troubleshoot, contentDescription = null) },
                                modifier = Modifier.clickable { onOpenTroubleshooter(tree.id) },
                            )
                        }
                    }
                    if (detail.guides.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.topic_guides)) }
                        items(detail.guides, key = { "g-" + it.slug }) { GuideRow(it, onClick = { onOpenGuide(it.slug) }) }
                    }
                    if (detail.faqs.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.topic_faqs)) }
                        items(detail.faqs, key = { "f-" + it.id }) { FaqItem(it) }
                    }
                    if (detail.contacts.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.topic_contacts)) }
                        items(detail.contacts, key = { "c-" + it.id }) {
                            ContactCard(
                                it,
                                onOpenGuide = onOpenGuide,
                                modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.xs),
                            )
                        }
                    }
                    if (detail.links.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.topic_links)) }
                        items(detail.links, key = { "l-" + it.id }) { LinkRow(it, onLoginHelp = onOpenGuide) }
                    }
                }
            }
        }
    }
}

@Composable
fun SystemsScreen(
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
    viewModel: SystemsViewModel = hiltViewModel(),
) {
    val systems by viewModel.systems.collectAsStateWithLifecycle()
    Scaffold(topBar = { HubTopBar(title = stringResource(R.string.explore_all_systems), onBack = onBack) }) { padding ->
        val list = systems
        if (list == null) {
            Loading(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
            item {
                Text(
                    stringResource(R.string.systems_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
                )
            }
            items(list, key = { it.id }) { LinkRow(it, onLoginHelp = onOpenGuide) }
        }
    }
}

@Composable
private fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun NotFound(modifier: Modifier = Modifier) {
    EmptyState(
        icon = Icons.Outlined.Construction,
        title = stringResource(R.string.not_found_title),
        message = stringResource(R.string.not_found_message),
        modifier = modifier,
    )
}

private const val UPNG_WEBSITE = "https://www.upng.ac.pg/"
