package app.upnghub.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.data.SyncResult
import app.upnghub.core.designsystem.HubIcons
import app.upnghub.core.designsystem.MetaText
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.ContentSource
import app.upnghub.core.ui.HubTopBar
import app.upnghub.core.ui.ProfileQuestions
import app.upnghub.core.ui.formattedDate
import app.upnghub.core.ui.formattedDateTime
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable

/** Settings, opened from Home's top bar. */
@Composable
fun SettingsScreen(
    appVersion: String,
    onBack: () -> Unit,
    onOpenSurveys: () -> Unit,
    onOpenFaqs: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onReportProblem: () -> Unit,
    viewModel: MoreViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(topBar = { HubTopBar(stringResource(R.string.more_title), onBack = onBack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
            SectionHeader(stringResource(R.string.settings_you))
            MetaText(
                stringResource(R.string.settings_you_summary),
                Modifier.padding(horizontal = Spacing.m),
            )
            ProfileQuestions(
                profile = state.profile,
                onChange = viewModel::setProfile,
                modifier = Modifier.padding(Spacing.m),
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text(stringResource(R.string.more_surveys)) },
                leadingContent = { Icon(Icons.Outlined.Poll, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onOpenSurveys),
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.more_faqs)) },
                leadingContent = { Icon(HubIcons.Faq, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onOpenFaqs),
            )
            HorizontalDivider()

            SectionHeader(stringResource(R.string.more_content))
            val status = state.status
            ListItem(
                headlineContent = {
                    Text(
                        when (val built = status?.builtAt?.formattedDate()) {
                            null -> stringResource(R.string.more_content_none)
                            else -> if (status?.source == ContentSource.SEED) {
                                stringResource(R.string.more_content_seed, built)
                            } else {
                                stringResource(R.string.more_content_network, built)
                            }
                        },
                    )
                },
                supportingContent = {
                    Text(
                        when {
                            status?.syncEnabled == false -> stringResource(R.string.more_sync_disabled)
                            state.lastResult is SyncResult.Failed -> stringResource(R.string.more_sync_failed)
                            state.lastResult is SyncResult.NeedsAppUpdate -> stringResource(R.string.more_sync_needs_update)
                            else -> status?.lastSyncedAt?.let {
                                stringResource(R.string.more_last_checked, it.formattedDateTime())
                            } ?: stringResource(R.string.more_never_checked)
                        },
                    )
                },
                leadingContent = { Icon(Icons.Outlined.Sync, contentDescription = null) },
                trailingContent = if (state.syncing) {
                    { CircularProgressIndicator(Modifier.size(24.dp)) }
                } else {
                    null
                },
                modifier = if (status?.syncEnabled == true && !state.syncing) {
                    Modifier.clickable(onClickLabel = stringResource(R.string.more_check_updates)) { viewModel.checkForUpdates() }
                } else {
                    Modifier
                },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.more_data_saver)) },
                supportingContent = { Text(stringResource(R.string.more_data_saver_summary)) },
                leadingContent = { Icon(Icons.Outlined.DataSaverOn, contentDescription = null) },
                trailingContent = { Switch(checked = state.dataSaver, onCheckedChange = null) },
                modifier = Modifier.toggleable(
                    value = state.dataSaver,
                    role = Role.Switch,
                    onValueChange = viewModel::setDataSaver,
                ),
            )
            HorizontalDivider()

            SectionHeader(stringResource(R.string.more_about_section))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_report)) },
                supportingContent = { Text(stringResource(R.string.settings_report_summary)) },
                leadingContent = { Icon(Icons.Outlined.Feedback, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onReportProblem),
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.more_about)) },
                supportingContent = { Text(stringResource(R.string.more_version, appVersion)) },
                leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onOpenAbout),
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.more_privacy)) },
                leadingContent = { Icon(Icons.Outlined.Policy, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onOpenPrivacy),
            )
            MetaText(stringResource(R.string.more_official_notices), Modifier.padding(Spacing.m))
        }
    }
}
