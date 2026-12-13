package app.upnghub.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.HubIcons
import app.upnghub.core.designsystem.HubThemeTokens
import app.upnghub.core.designsystem.MetaText
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.designsystem.WarningBanner
import app.upnghub.core.model.ServiceState
import app.upnghub.core.model.ServiceStatus
import app.upnghub.core.model.StatusFreshness
import app.upnghub.core.ui.HubTopBar
import app.upnghub.core.ui.formattedDate
import app.upnghub.core.ui.formattedDateTime
import app.upnghub.core.ui.openExternalUrl
import java.time.Instant

/** Compact, scannable status strip near the top of Home. Tapping opens [ServiceStatusScreen]. */
@Composable
internal fun ServiceStatusStrip(card: StatusCard, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val problem = card.overall.isProblem
    val colors = CardDefaults.cardColors(
        containerColor = if (problem) HubThemeTokens.brand.warningContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (problem) HubThemeTokens.brand.onWarningContainer else MaterialTheme.colorScheme.onSurface,
    )
    if (onClick != null) {
        Card(onClick = onClick, colors = colors, modifier = modifier.fillMaxWidth()) { StripContent(card, problem) }
    } else {
        Card(colors = colors, modifier = modifier.fillMaxWidth()) { StripContent(card, problem) }
    }
}

@Composable
private fun StripContent(card: StatusCard, problem: Boolean) {
    Row(
        Modifier.padding(Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(HubIcons.serviceState(card.overall.id), contentDescription = null, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(card.headline(), style = MaterialTheme.typography.titleSmall)
            Text(card.detail(), style = MaterialTheme.typography.bodySmall)
            Text(card.freshnessText(), style = MaterialTheme.typography.labelSmall, color = mutedColor(problem))
        }
    }
}

@Composable
private fun mutedColor(onWarning: Boolean): Color =
    if (onWarning) HubThemeTokens.brand.onWarningContainer else HubThemeTokens.brand.muted

/** Every system for the student's campus, with what's affected and the guide that helps. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceStatusScreen(
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenTroubleshooters: () -> Unit,
    viewModel: ServiceStatusViewModel = hiltViewModel(),
) {
    val card by viewModel.card.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Scaffold(topBar = { HubTopBar(stringResource(R.string.status_title), onBack = onBack) }) { padding ->
        val current = card
        if (current == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = viewModel::refresh, modifier = Modifier.padding(padding).fillMaxSize()) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                item { ServiceStatusStrip(current, onClick = null) }
                item { MetaText(stringResource(R.string.status_campus_note)) }
                items(current.services, key = { it.id }) { service ->
                    ServiceRow(
                        service = service,
                        onOpenGuide = onOpenGuide,
                        onOpenSource = { context.openExternalUrl(it) },
                    )
                }
                item {
                    TextButton(onClick = onOpenTroubleshooters) { Text(stringResource(R.string.home_fix_step_by_step)) }
                }
            }
        }
    }
}

@Composable
private fun ServiceRow(service: ServiceStatus, onOpenGuide: (String) -> Unit, onOpenSource: (String) -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                Icon(HubIcons.serviceState(service.state.id), contentDescription = null)
                Text(service.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).semantics { heading() })
                Text(stringResource(service.state.label()), style = MaterialTheme.typography.labelLarge)
            }
            if (service.isStale(Instant.now())) WarningBanner(stringResource(R.string.status_stale))
            if (service.summary.isNotBlank()) Text(service.summary, style = MaterialTheme.typography.bodyMedium)
            service.updatedAt?.let { MetaText(stringResource(R.string.status_updated, it.formattedDate())) }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                service.relatedGuideSlug?.let { slug ->
                    TextButton(onClick = { onOpenGuide(slug) }, contentPadding = PaddingValues(0.dp)) {
                        Text(stringResource(R.string.status_open_guide))
                    }
                }
                service.source?.let { url ->
                    TextButton(onClick = { onOpenSource(url) }) { Text(stringResource(R.string.status_open_notices)) }
                }
            }
        }
    }
}

internal fun ServiceState.label(): Int = when (this) {
    ServiceState.OPERATIONAL -> R.string.status_operational
    ServiceState.DEGRADED -> R.string.status_degraded
    ServiceState.OUTAGE -> R.string.status_outage
    ServiceState.MAINTENANCE -> R.string.status_maintenance
    ServiceState.UNKNOWN -> R.string.status_unknown
}

@Composable
private fun StatusCard.headline(): String = when (overall) {
    ServiceState.OUTAGE, ServiceState.DEGRADED, ServiceState.MAINTENANCE ->
        stringResource(R.string.status_headline_problem, problems.joinToString { it.name })
    ServiceState.OPERATIONAL -> stringResource(R.string.status_headline_ok)
    ServiceState.UNKNOWN -> stringResource(R.string.status_headline_unknown)
}

@Composable
private fun StatusCard.detail(): String = when (overall) {
    ServiceState.OUTAGE, ServiceState.DEGRADED, ServiceState.MAINTENANCE -> stringResource(R.string.status_detail_problem)
    ServiceState.OPERATIONAL -> stringResource(R.string.status_detail_ok)
    ServiceState.UNKNOWN -> stringResource(R.string.status_detail_unknown)
}

@Composable
private fun StatusCard.freshnessText(): String {
    val time = checkedAt?.formattedDateTime()
    return when {
        freshness == StatusFreshness.LIVE && time != null -> stringResource(R.string.status_live, time)
        freshness == StatusFreshness.CACHED && time != null -> stringResource(R.string.status_cached, time)
        canRefresh -> stringResource(R.string.status_bundled)
        else -> stringResource(R.string.status_bundled_only)
    }
}
