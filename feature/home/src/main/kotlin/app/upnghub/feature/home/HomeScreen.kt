package app.upnghub.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.HubIcons
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.ContentSource
import app.upnghub.core.model.ContentStatus
import app.upnghub.core.model.Link
import app.upnghub.core.ui.GuideRow
import app.upnghub.core.ui.NoticeRow
import app.upnghub.core.ui.formattedDate
import app.upnghub.core.ui.openExternalUrl

@Composable
fun HomeScreen(
    onOpenSearch: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenSystems: () -> Unit,
    onOpenSurveys: () -> Unit,
    onOpenNotice: (String) -> Unit,
    onOpenNotices: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onOpenSearch = onOpenSearch,
        onOpenGuide = onOpenGuide,
        onOpenSystems = onOpenSystems,
        onOpenSurveys = onOpenSurveys,
        onOpenNotice = onOpenNotice,
        onOpenNotices = onOpenNotices,
        onRefresh = viewModel::refresh,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeContent(
    state: HomeUiState,
    onOpenSearch: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenSystems: () -> Unit,
    onOpenSurveys: () -> Unit,
    onOpenNotice: (String) -> Unit,
    onOpenNotices: () -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.home_title)) }) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = onRefresh,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                contentPadding = PaddingValues(bottom = Spacing.l),
                modifier = Modifier.fillMaxSize(),
            ) {
                fullWidth { SearchField(onOpenSearch) }
                state.status?.let { status -> fullWidth { StatusLine(status) } }

                if (state.notices.isNotEmpty()) {
                    fullWidth { SectionHeader(stringResource(R.string.home_notices)) }
                    state.notices.forEach { notice ->
                        fullWidth { NoticeRow(notice, onClick = { onOpenNotice(notice.id) }) }
                    }
                    fullWidth {
                        TextButton(onClick = onOpenNotices, modifier = Modifier.padding(horizontal = Spacing.s)) {
                            Text(stringResource(R.string.home_all_notices))
                        }
                    }
                }

                if (state.openSurveys.isNotEmpty()) {
                    fullWidth { SurveyCard(count = state.openSurveys.size, onClick = onOpenSurveys) }
                }

                if (state.systems.isNotEmpty()) {
                    fullWidth { SectionHeader(stringResource(R.string.home_systems)) }
                    items(state.systems, key = { it.id }) { link ->
                        SystemTile(link) { context.openExternalUrl(link.url) }
                    }
                    fullWidth {
                        TextButton(onClick = onOpenSystems, modifier = Modifier.padding(horizontal = Spacing.s)) {
                            Text(stringResource(R.string.home_all_systems))
                        }
                    }
                }

                if (state.popularGuides.isNotEmpty()) {
                    fullWidth { SectionHeader(stringResource(R.string.home_popular_guides)) }
                    state.popularGuides.forEach { guide ->
                        fullWidth { GuideRow(guide, onClick = { onOpenGuide(guide.slug) }) }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.grid.LazyGridScope.fullWidth(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun SearchField(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = Spacing.s)
            .heightIn(min = 56.dp),
    ) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.home_search_hint)) },
            leadingContent = { Icon(Icons.Outlined.Search, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        )
    }
}

@Composable
private fun StatusLine(status: ContentStatus) {
    val built = status.builtAt?.formattedDate()
    val text = when {
        built == null -> return
        status.source == ContentSource.SEED -> stringResource(R.string.home_status_seed, built)
        else -> stringResource(R.string.home_status_updated, built)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.m),
    )
}

@Composable
private fun SystemTile(link: Link, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier
            .padding(Spacing.xs)
            .fillMaxWidth()
            .heightIn(min = 96.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                HubIcons.system(link.id),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = link.title,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun SurveyCard(count: Int, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s),
    ) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.home_surveys_open, count)) },
            supportingContent = { Text(stringResource(R.string.home_surveys_cta)) },
            leadingContent = { Icon(Icons.Outlined.Poll, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        )
    }
}
