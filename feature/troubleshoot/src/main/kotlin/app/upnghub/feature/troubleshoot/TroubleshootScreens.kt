package app.upnghub.feature.troubleshoot

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.EmptyState
import app.upnghub.core.designsystem.HubIcons
import app.upnghub.core.designsystem.HubThemeTokens
import app.upnghub.core.designsystem.InShortCard
import app.upnghub.core.designsystem.MetaText
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.TroubleshooterNode
import app.upnghub.core.model.TroubleshooterOutcome
import app.upnghub.core.model.TroubleshooterRun
import app.upnghub.core.ui.HubTopBar

/** Every step-by-step fix, opened from Home, Get help now and task group pages. */
@Composable
fun TroubleshootersScreen(
    onBack: () -> Unit,
    onOpenTroubleshooter: (String) -> Unit,
    viewModel: TroubleshootersViewModel = hiltViewModel(),
) {
    val trees by viewModel.troubleshooters.collectAsStateWithLifecycle()
    Scaffold(topBar = { HubTopBar(stringResource(R.string.ts_list_title), onBack = onBack) }) { padding ->
        val list = trees
        if (list == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.l)) {
            item {
                Text(
                    stringResource(R.string.ts_list_intro),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(Spacing.m),
                )
            }
            items(list, key = { it.id }) { tree ->
                ListItem(
                    headlineContent = { Text(tree.title) },
                    supportingContent = { Text(tree.summary) },
                    leadingContent = { Icon(HubIcons.Troubleshoot, contentDescription = null) },
                    modifier = Modifier.clickable { onOpenTroubleshooter(tree.id) }.heightIn(min = 56.dp),
                )
            }
            if (list.isEmpty()) item { SectionHeader(stringResource(R.string.ts_list_empty)) }
        }
    }
}

/**
 * The wizard: one question per screen, a progress bar, Previous question, and two endings:
 * Resolved (the exact guide, then "Did this solve your problem?") and Still stuck (Prepare a
 * help request, with the answers attached).
 */
@Composable
fun TroubleshooterScreen(
    id: String,
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onEscalate: (issueCategory: String, troubleshooterId: String, path: List<String>) -> Unit,
    viewModel: TroubleshooterViewModel = hiltViewModel<TroubleshooterViewModel, TroubleshooterViewModel.Factory> { it.create(id) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ready = state as? TroubleshooterUiState.Ready
    Scaffold(topBar = { HubTopBar(ready?.run?.tree?.title.orEmpty(), onBack = onBack) }) { padding ->
        when (val s = state) {
            TroubleshooterUiState.Loading -> Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            TroubleshooterUiState.NotFound -> EmptyState(
                icon = Icons.Outlined.Construction,
                title = stringResource(R.string.ts_not_found_title),
                message = stringResource(R.string.ts_not_found_message),
                modifier = Modifier.padding(padding),
            )
            is TroubleshooterUiState.Ready -> Column(
                Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                LinearProgressIndicator(
                    progress = { s.run.progress },
                    color = HubThemeTokens.brand.gold,
                    modifier = Modifier.fillMaxWidth(),
                )
                val node = s.run.currentNode
                val outcome = s.run.outcome
                when {
                    node != null -> Question(s.run, node, onChoose = viewModel::choose)
                    outcome is TroubleshooterOutcome.Resolved -> Resolved(
                        guideTitle = s.resolvedGuide?.title,
                        guideInShort = s.resolvedGuide?.inShort,
                        markedSolved = s.markedSolved,
                        onOpenGuide = { onOpenGuide(outcome.guideSlug) },
                        onSolved = viewModel::markSolved,
                        onNotSolved = viewModel::notSolved,
                    )
                    outcome is TroubleshooterOutcome.StillStuck -> StillStuck(
                        run = s.run,
                        onPrepare = { onEscalate(outcome.issueCategory, s.run.tree.id, s.run.pathSummary()) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    if (s.run.canGoBack) {
                        TextButton(onClick = viewModel::back) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                            Text(stringResource(R.string.ts_previous), Modifier.padding(start = Spacing.xs))
                        }
                        TextButton(onClick = viewModel::restart) { Text(stringResource(R.string.ts_restart)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Question(run: TroubleshooterRun, node: TroubleshooterNode, onChoose: (Int) -> Unit) {
    // Announced by screen readers when the question changes, like aria-live="polite" on the web.
    Column(
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        MetaText(stringResource(R.string.ts_step_of, run.history.size + 1))
        Text(node.question, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        if (node.detail.isNotBlank()) {
            Text(node.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        node.options.forEachIndexed { index, option ->
            OutlinedCard(onClick = { onChoose(index) }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    option.label,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(Spacing.m).heightIn(min = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun Resolved(
    guideTitle: String?,
    guideInShort: String?,
    markedSolved: Boolean,
    onOpenGuide: () -> Unit,
    onSolved: () -> Unit,
    onNotSolved: () -> Unit,
) {
    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(stringResource(R.string.ts_resolved_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.ts_resolved_body), style = MaterialTheme.typography.bodyMedium)
    }
    if (guideTitle != null && !guideInShort.isNullOrBlank()) InShortCard(title = guideTitle, text = guideInShort)
    Button(onClick = onOpenGuide, modifier = Modifier.fillMaxWidth()) {
        Text(guideTitle?.let { stringResource(R.string.ts_open_guide) + ": " + it } ?: stringResource(R.string.ts_open_guide))
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (markedSolved) {
                Text(
                    stringResource(R.string.ts_solved_thanks),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            } else {
                Text(stringResource(R.string.ts_solved_question), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    OutlinedButton(onClick = onSolved) { Text(stringResource(R.string.ts_solved_yes)) }
                    OutlinedButton(onClick = onNotSolved) { Text(stringResource(R.string.ts_solved_no)) }
                }
            }
        }
    }
}

@Composable
private fun StillStuck(run: TroubleshooterRun, onPrepare: () -> Unit) {
    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(stringResource(R.string.ts_stuck_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.ts_stuck_body), style = MaterialTheme.typography.bodyMedium)
    }
    Button(onClick = onPrepare, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.ts_prepare_request)) }
    if (run.history.isNotEmpty()) {
        Text(stringResource(R.string.ts_your_answers), style = MaterialTheme.typography.titleSmall)
        run.pathSummary().forEach { MetaText("• $it") }
    }
}
