package app.upnghub.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import app.upnghub.core.designsystem.BrandMark
import app.upnghub.core.designsystem.HubIcons
import app.upnghub.core.designsystem.HubThemeTokens
import app.upnghub.core.designsystem.MetaText
import app.upnghub.core.designsystem.OfflineBanner
import app.upnghub.core.designsystem.RightNowCard
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.ContentSource
import app.upnghub.core.model.ContentStatus
import app.upnghub.core.model.KeyDate
import app.upnghub.core.model.Link
import app.upnghub.core.ui.GuideRow
import app.upnghub.core.ui.formattedDate
import app.upnghub.core.ui.openExternalUrl
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun HomeScreen(
    onOpenSearch: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenSystems: () -> Unit,
    onOpenSurveys: () -> Unit,
    onOpenGetHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChecklist: () -> Unit,
    onOpenDates: () -> Unit,
    onOpenStatus: () -> Unit = {},
    onOpenTroubleshooters: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        actions = HomeActions(
            onOpenSearch, onOpenGuide, onOpenSystems, onOpenSurveys, onOpenGetHelp, onOpenSettings,
            onOpenChecklist, onOpenDates, viewModel::refresh, viewModel::hideChecklist,
            onOpenStatus, onOpenTroubleshooters,
        ),
    )
}

private class HomeActions(
    val openSearch: () -> Unit,
    val openGuide: (String) -> Unit,
    val openSystems: () -> Unit,
    val openSurveys: () -> Unit,
    val openGetHelp: () -> Unit,
    val openSettings: () -> Unit,
    val openChecklist: () -> Unit,
    val openDates: () -> Unit,
    val refresh: () -> Unit,
    val hideChecklist: () -> Unit,
    val openStatus: () -> Unit,
    val openTroubleshooters: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeContent(state: HomeUiState, actions: HomeActions) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { BrandMark(crestSize = 32.dp) },
                actions = {
                    IconButton(onClick = actions.openSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.home_settings))
                    }
                },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = actions.refresh,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = Spacing.l),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (!state.online) {
                    fullWidth {
                        OfflineBanner(
                            state.status?.builtAt?.formattedDate()
                                ?.let { stringResource(R.string.home_offline_since, it) }
                                ?: stringResource(R.string.home_offline),
                        )
                    }
                }
                fullWidth { SearchField(actions.openSearch) }
                state.serviceStatus?.let { card ->
                    fullWidth {
                        ServiceStatusStrip(
                            card,
                            onClick = actions.openStatus,
                            modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.xs),
                        )
                    }
                }
                fullWidth { GetHelpButton(actions.openGetHelp) }
                fullWidth { FixStepByStepButton(actions.openTroubleshooters) }

                if (state.rightNow.isNotEmpty()) {
                    fullWidth { SectionHeader(stringResource(R.string.home_right_now)) }
                    state.rightNow.forEach { date ->
                        fullWidth {
                            RightNowCard(
                                title = date.title,
                                detail = date.countdown(),
                                onClick = { date.guide?.let(actions.openGuide) ?: actions.openDates() },
                                modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.xs),
                            )
                        }
                    }
                }

                state.checklist?.let { card ->
                    fullWidth { ChecklistCardView(card, actions.openChecklist, actions.hideChecklist) }
                }

                if (state.systems.isNotEmpty()) {
                    fullWidth { SectionHeader(stringResource(R.string.home_systems)) }
                    items(state.systems, key = { it.id }) { link ->
                        SystemTile(link) { context.openExternalUrl(link.url) }
                    }
                    fullWidth {
                        TextButton(onClick = actions.openSystems, modifier = Modifier.padding(horizontal = Spacing.s)) {
                            Text(stringResource(R.string.home_all_systems))
                        }
                    }
                }

                if (state.openSurveys.isNotEmpty()) {
                    fullWidth { SurveyCard(count = state.openSurveys.size, onClick = actions.openSurveys) }
                }

                if (state.popularGuides.isNotEmpty()) {
                    fullWidth { SectionHeader(stringResource(R.string.home_popular_guides)) }
                    state.popularGuides.forEach { guide ->
                        fullWidth { GuideRow(guide, onClick = { actions.openGuide(guide.slug) }) }
                    }
                }

                state.status?.let { status -> fullWidth { StatusLine(status) } }
            }
        }
    }
}

private fun LazyGridScope.fullWidth(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun SearchField(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = Spacing.s)
            .heightIn(min = 52.dp),
    ) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.home_search_hint)) },
            leadingContent = { Icon(Icons.Outlined.Search, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        )
    }
}

@Composable
private fun GetHelpButton(onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.xs),
    ) {
        Row(
            Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s).heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Icon(Icons.Outlined.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Column {
                Text(stringResource(R.string.home_get_help), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.home_get_help_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FixStepByStepButton(onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.xs),
    ) {
        Row(
            Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s).heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Icon(HubIcons.Troubleshoot, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(stringResource(R.string.home_fix_step_by_step), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.home_fix_step_by_step_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChecklistCardView(card: ChecklistCard, onOpen: () -> Unit, onHide: () -> Unit) {
    Card(
        onClick = onOpen,
        colors = CardDefaults.cardColors(containerColor = HubThemeTokens.brand.highlightContainer),
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s),
    ) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Icon(Icons.Outlined.Checklist, contentDescription = null, tint = HubThemeTokens.brand.formalAccent)
                Text(stringResource(R.string.home_checklist_title), style = MaterialTheme.typography.titleSmall)
            }
            Text(stringResource(R.string.home_checklist_progress, card.done, card.total), style = MaterialTheme.typography.bodyMedium)
            LinearProgressIndicator(
                progress = { card.done / card.total.toFloat() },
                color = HubThemeTokens.brand.gold,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = onHide, contentPadding = PaddingValues(0.dp)) {
                Text(stringResource(R.string.home_checklist_hide))
            }
        }
    }
}

@Composable
private fun StatusLine(status: ContentStatus) {
    val built = status.builtAt?.formattedDate() ?: return
    val text = when (status.source) {
        ContentSource.SEED -> stringResource(R.string.home_status_seed, built)
        else -> stringResource(R.string.home_status_updated, built)
    }
    MetaText(text, Modifier.padding(horizontal = Spacing.m, vertical = Spacing.m))
}

@Composable
private fun SystemTile(link: Link, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = Spacing.m, vertical = Spacing.xs)
            .fillMaxWidth()
            .heightIn(min = 88.dp),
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s),
    ) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.home_surveys_open, count)) },
            supportingContent = { Text(stringResource(R.string.home_surveys_cta)) },
            leadingContent = { Icon(Icons.Outlined.Poll, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        )
    }
}

private val shortDate = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

/** "Today", "Tomorrow", "In 5 days · 14 Feb" or "Until 20 Feb" for something already running. */
@Composable
private fun KeyDate.countdown(): String {
    val today = LocalDate.now()
    val days = ChronoUnit.DAYS.between(today, start)
    return when {
        days < 0 -> stringResource(R.string.home_until, last.format(shortDate))
        days == 0L -> stringResource(R.string.home_today)
        days == 1L -> stringResource(R.string.home_tomorrow)
        else -> stringResource(R.string.home_in_days, days.toInt(), start.format(shortDate))
    }
}
