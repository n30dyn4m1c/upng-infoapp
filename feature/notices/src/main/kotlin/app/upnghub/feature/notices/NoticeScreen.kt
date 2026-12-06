package app.upnghub.feature.notices

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.EmptyState
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.Notice
import app.upnghub.core.ui.HubTopBar
import app.upnghub.core.ui.MarkdownText
import app.upnghub.core.ui.formattedDate
import app.upnghub.core.ui.noticeCategoryLabel
import app.upnghub.core.ui.openExternalUrl

/** One notice. Also the target of notice pushes and upnghub://notice/{id} links. */
@Composable
fun NoticeScreen(
    id: String,
    onBack: () -> Unit,
    viewModel: NoticeViewModel = hiltViewModel<NoticeViewModel, NoticeViewModel.Factory> { it.create(id) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val ready = state as? NoticeUiState.Ready
    val shareTitle = stringResource(R.string.notice_share)
    val shareFooter = stringResource(R.string.notice_share_footer)
    Scaffold(
        topBar = {
            HubTopBar(
                title = stringResource(R.string.notice_title),
                onBack = onBack,
                actions = {
                    if (ready != null) {
                        IconButton(onClick = {
                            val send = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_SUBJECT, ready.notice.title)
                                .putExtra(Intent.EXTRA_TEXT, ready.notice.shareText(shareFooter))
                            context.startActivity(Intent.createChooser(send, shareTitle))
                        }) {
                            Icon(Icons.Outlined.Share, contentDescription = shareTitle)
                        }
                    }
                },
            )
        },
    ) { padding ->
        when (val s = state) {
            NoticeUiState.Loading, NoticeUiState.Fetching -> Box(
                Modifier.padding(padding).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    if (s == NoticeUiState.Fetching) {
                        Text(
                            stringResource(R.string.notice_fetching),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = Spacing.m),
                        )
                    }
                }
            }
            is NoticeUiState.NotFound -> EmptyState(
                icon = Icons.Outlined.CloudOff,
                title = stringResource(R.string.notice_not_found_title),
                message = stringResource(
                    if (s.canRetry) R.string.notice_not_found_offline else R.string.notice_not_found_message,
                ),
                modifier = Modifier.padding(padding),
                action = if (s.canRetry) {
                    { TextButton(onClick = viewModel::retry) { Text(stringResource(R.string.notice_retry)) } }
                } else {
                    null
                },
            )
            is NoticeUiState.Ready -> NoticeBody(s, viewModel::onAlertPromptAnswered, Modifier.padding(padding))
        }
    }
}

@Composable
private fun NoticeBody(state: NoticeUiState.Ready, onAlertPromptAnswered: () -> Unit, modifier: Modifier) {
    val notice = state.notice
    val context = LocalContext.current
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
    ) {
        if (state.expired) {
            Banner(stringResource(R.string.notice_expired), MaterialTheme.colorScheme.surfaceContainerHighest)
        } else if (notice.urgent) {
            Banner(stringResource(R.string.notice_urgent_banner), MaterialTheme.colorScheme.errorContainer)
        }
        Text(
            notice.title,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = buildString {
                append(notice.publishedAt.formattedDate())
                append(" · ").append(stringResource(noticeCategoryLabel(notice.category)))
                if (notice.source.isNotBlank()) append(" · ").append(stringResource(R.string.notice_source, notice.source))
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.m),
        )
        MarkdownText(notice.bodyMarkdown)
        notice.expiresAt?.takeIf { !state.expired }?.let {
            Text(
                stringResource(R.string.notice_expires, it.formattedDate()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.m),
            )
        }

        if (notice.links.isNotEmpty() || notice.sourceUrl != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
                modifier = Modifier.padding(top = Spacing.l),
            ) {
                notice.sourceUrl?.let { url ->
                    Button(onClick = { context.openExternalUrl(url) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.notice_read_official))
                        Icon(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.padding(start = Spacing.s),
                        )
                    }
                }
                notice.links.forEach { link ->
                    OutlinedButton(onClick = { context.openExternalUrl(link.url) }, modifier = Modifier.fillMaxWidth()) {
                        Text(link.title)
                    }
                }
            }
        }

        if (state.offerAlerts) AlertPrompt(onAnswered = onAlertPromptAnswered)

        Text(
            stringResource(R.string.notice_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Spacing.l, bottom = Spacing.m),
        )
    }
}

@Composable
private fun Banner(text: String, color: androidx.compose.ui.graphics.Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = color),
        modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.m),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(Spacing.m))
    }
}

/**
 * Asks once, after the student has read a notice, whether they want alerts. On Android 13+
 * "Turn on" shows the system permission dialog; on older versions notifications are already on,
 * so the card never appears there.
 */
@Composable
private fun AlertPrompt(onAnswered: () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    if (granted) return
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onAnswered() }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.l),
    ) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                Text(
                    stringResource(R.string.notice_alerts_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = Spacing.s),
                )
            }
            Text(stringResource(R.string.notice_alerts_message), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Button(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                    Text(stringResource(R.string.notice_alerts_turn_on))
                }
                TextButton(onClick = onAnswered) { Text(stringResource(R.string.notice_alerts_not_now)) }
            }
        }
    }
}

private fun Notice.shareText(footer: String): String = buildString {
    append(title).append("\n\n")
    append(bodyMarkdown.trim())
    sourceUrl?.let { append("\n\n").append(it) }
    append("\n\n").append(footer)
}
