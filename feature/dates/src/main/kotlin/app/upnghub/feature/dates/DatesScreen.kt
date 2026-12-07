package app.upnghub.feature.dates

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.EmptyState
import app.upnghub.core.designsystem.HubThemeTokens
import app.upnghub.core.designsystem.MetaText
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.KeyDate
import app.upnghub.core.ui.GetHelpAction
import app.upnghub.core.ui.openExternalUrl
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val ANNOUNCEMENTS_URL = "https://www.upng.ac.pg/announcements"

/** Key dates from official notices: upcoming first, past dates collapsed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatesScreen(
    onOpenGuide: (String) -> Unit,
    viewModel: DatesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showPast by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.dates_title)) }, actions = { GetHelpAction() }) },
    ) { padding ->
        val s = state ?: return@Scaffold
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item {
                MetaText(
                    stringResource(R.string.dates_intro),
                    Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
                )
            }
            if (s.upcoming.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.EventAvailable,
                        title = stringResource(R.string.dates_none_title),
                        message = stringResource(R.string.dates_none_message),
                        action = {
                            TextButton(onClick = { context.openExternalUrl(ANNOUNCEMENTS_URL) }) {
                                Text(stringResource(R.string.dates_open_announcements))
                            }
                        },
                    )
                }
            } else {
                item { SectionHeader(stringResource(R.string.dates_upcoming)) }
                items(s.upcoming, key = { it.id }) { DateRow(it, onOpenGuide) }
            }
            if (s.past.isNotEmpty()) {
                item {
                    TextButton(onClick = { showPast = !showPast }, modifier = Modifier.padding(horizontal = Spacing.s)) {
                        Text(stringResource(if (showPast) R.string.dates_hide_past else R.string.dates_show_past, s.past.size))
                    }
                }
                if (showPast) items(s.past, key = { "past-" + it.id }) { DateRow(it, onOpenGuide, past = true) }
            }
        }
    }
}

private val dayFormat = DateTimeFormatter.ofPattern("d", Locale.getDefault())
private val monthFormat = DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())
private val fullFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

@Composable
private fun DateRow(date: KeyDate, onOpenGuide: (String) -> Unit, past: Boolean = false) {
    val context = LocalContext.current
    val guide = date.guide
    val source = date.source
    ListItem(
        leadingContent = {
            Column(Modifier.width(56.dp)) {
                Text(
                    date.start.format(dayFormat),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (past) HubThemeTokens.brand.muted else HubThemeTokens.brand.formalAccent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(56.dp),
                )
                Text(
                    date.start.format(monthFormat),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(56.dp),
                )
            }
        },
        headlineContent = { Text(date.title) },
        supportingContent = {
            Column {
                date.end?.let { Text(stringResource(R.string.dates_range, date.start.format(fullFormat), it.format(fullFormat))) }
                if (date.detail.isNotBlank()) Text(date.detail)
            }
        },
        colors = if (past) ListItemDefaults.colors(headlineColor = HubThemeTokens.brand.muted) else ListItemDefaults.colors(),
        modifier = when {
            guide != null -> Modifier.clickable(onClickLabel = stringResource(R.string.dates_open_guide)) { onOpenGuide(guide) }
            source != null -> Modifier.clickable(onClickLabel = stringResource(R.string.dates_open_notice)) { context.openExternalUrl(source) }
            else -> Modifier
        },
    )
}
