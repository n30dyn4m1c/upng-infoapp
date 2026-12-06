package app.upnghub.feature.guide

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.EmptyState
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.Guide
import app.upnghub.core.ui.GuideRow
import app.upnghub.core.ui.HubTopBar
import app.upnghub.core.ui.MarkdownText
import app.upnghub.core.ui.formatted

@Composable
fun GuideScreen(
    slug: String,
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
    viewModel: GuideViewModel = hiltViewModel<GuideViewModel, GuideViewModel.Factory> { it.create(slug) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val ready = state as? GuideUiState.Ready
    val shareTitle = stringResource(R.string.guide_share)
    Scaffold(
        topBar = {
            HubTopBar(
                title = ready?.guide?.title.orEmpty(),
                onBack = onBack,
                actions = {
                    if (ready != null) {
                        IconButton(onClick = {
                            val send = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_SUBJECT, ready.guide.title)
                                .putExtra(Intent.EXTRA_TEXT, ready.guide.shareText())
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
            GuideUiState.Loading -> Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            GuideUiState.NotFound -> EmptyState(
                icon = Icons.Outlined.Construction,
                title = stringResource(R.string.guide_not_found_title),
                message = stringResource(R.string.guide_not_found_message),
                modifier = Modifier.padding(padding),
            )
            is GuideUiState.Ready -> GuideBody(s, onOpenGuide, Modifier.padding(padding))
        }
    }
}

@Composable
private fun GuideBody(state: GuideUiState.Ready, onOpenGuide: (String) -> Unit, modifier: Modifier) {
    val guide = state.guide
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s)) {
            Text(
                guide.title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = buildString {
                    append(stringResource(R.string.guide_last_checked, guide.reviewedAt.formatted()))
                    if (guide.owner.isNotBlank()) append(" · ").append(stringResource(R.string.guide_source, guide.owner))
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.m),
            )
            MarkdownText(guide.bodyMarkdown)
            Text(
                stringResource(R.string.guide_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.l),
            )
        }
        if (state.related.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(top = Spacing.m))
            SectionHeader(stringResource(R.string.guide_related))
            state.related.forEach { GuideRow(it, onClick = { onOpenGuide(it.slug) }) }
        }
    }
}

private fun Guide.shareText(): String = buildString {
    append(title).append("\n\n")
    if (summary.isNotBlank()) append(summary).append("\n\n")
    append(bodyMarkdown.trim())
    append("\n\n(Shared from Student Hub, an unofficial guide for UPNG students. Check official UPNG notices for the latest information.)")
}
