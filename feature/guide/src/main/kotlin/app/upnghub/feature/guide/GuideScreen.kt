package app.upnghub.feature.guide

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.EmptyState
import app.upnghub.core.designsystem.InShortCard
import app.upnghub.core.designsystem.MetaText
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.designsystem.WarningBanner
import app.upnghub.core.model.Freshness
import app.upnghub.core.model.Guide
import app.upnghub.core.ui.ContactCard
import app.upnghub.core.ui.GuideRow
import app.upnghub.core.ui.HubTopBar
import app.upnghub.core.ui.LinkRow
import app.upnghub.core.ui.MarkdownText
import app.upnghub.core.ui.formatted

@Composable
fun GuideScreen(
    slug: String,
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onReportProblem: (title: String) -> Unit,
    /** "No, I still need help": opens Prepare help request with this guide attached. */
    onStillNeedHelp: (guideSlug: String, topic: String) -> Unit = { _, _ -> },
    viewModel: GuideViewModel = hiltViewModel<GuideViewModel, GuideViewModel.Factory> { it.create(slug) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val ready = state as? GuideUiState.Ready
    val shareTitle = stringResource(R.string.guide_share)
    val shareFooter = stringResource(R.string.guide_share_footer)
    Scaffold(
        topBar = {
            HubTopBar(
                title = ready?.guide?.title.orEmpty(),
                onBack = onBack,
                actions = {
                    if (ready != null) {
                        IconButton(onClick = { viewModel.setSaved(!ready.saved) }) {
                            Icon(
                                if (ready.saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(if (ready.saved) R.string.guide_unsave else R.string.guide_save),
                            )
                        }
                        IconButton(onClick = {
                            val send = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_SUBJECT, ready.guide.title)
                                .putExtra(Intent.EXTRA_TEXT, ready.guide.shareText(shareFooter))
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
            is GuideUiState.Ready -> GuideBody(
                state = s,
                onOpenGuide = onOpenGuide,
                onReportProblem = onReportProblem,
                onSolved = viewModel::markHelpful,
                onStillNeedHelp = { onStillNeedHelp(s.guide.slug, s.guide.topic) },
                modifier = Modifier.padding(padding),
            )
        }
    }
}

/** The structured guide template (proposal section 2.5): answer first, detail after. */
@Composable
private fun GuideBody(
    state: GuideUiState.Ready,
    onOpenGuide: (String) -> Unit,
    onReportProblem: (String) -> Unit,
    onSolved: () -> Unit,
    onStillNeedHelp: () -> Unit,
    modifier: Modifier,
) {
    val guide = state.guide
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                guide.title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            if (state.freshness == Freshness.OUT_OF_DATE) {
                WarningBanner(
                    stringResource(
                        R.string.guide_out_of_date,
                        guide.owner.ifBlank { stringResource(R.string.guide_owner_fallback) },
                    ),
                )
            }
            if (guide.inShort.isNotBlank()) {
                InShortCard(title = stringResource(R.string.guide_in_short), text = guide.inShort)
            }
            MarkdownText(guide.bodyMarkdown)
        }

        if (state.links.isNotEmpty()) {
            SectionHeader(stringResource(R.string.guide_links))
            state.links.forEach { LinkRow(it, onLoginHelp = { slug -> if (slug != guide.slug) onOpenGuide(slug) }) }
        }

        if (state.contacts.isNotEmpty()) {
            SectionHeader(stringResource(R.string.guide_who_can_help))
            Column(
                Modifier.padding(horizontal = Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                state.contacts.forEach { contact ->
                    ContactCard(contact, onOpenGuide = { slug -> if (slug != guide.slug) onOpenGuide(slug) })
                }
            }
        }

        if (state.related.isNotEmpty()) {
            SectionHeader(stringResource(R.string.guide_related), Modifier.padding(top = Spacing.s))
            state.related.forEach { GuideRow(it, onClick = { onOpenGuide(it.slug) }) }
        }

        SolvedCard(
            answered = state.answeredHelpful,
            onYes = onSolved,
            onNo = onStillNeedHelp,
            modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
        )

        HorizontalDivider(Modifier.padding(top = Spacing.m))
        Column(
            Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            MetaText(
                buildString {
                    if (guide.owner.isNotBlank()) append(guide.owner).append(" · ")
                    append(stringResource(R.string.guide_last_checked, guide.reviewedAt.formatted()))
                    guide.reviewDue?.let { append(" · ").append(stringResource(R.string.guide_review_due, it.formatted())) }
                },
            )
            MetaText(stringResource(R.string.guide_disclaimer))
            TextButton(
                onClick = { onReportProblem(guide.title) },
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(stringResource(R.string.guide_report_problem))
            }
        }
    }
}

/** KCS feedback loop: small, at the end of the guide, never a pop-up. */
@Composable
private fun SolvedCard(answered: Boolean, onYes: () -> Unit, onNo: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (answered) {
                Text(
                    stringResource(R.string.guide_solved_thanks),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            } else {
                Text(stringResource(R.string.guide_solved_question), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    OutlinedButton(onClick = onYes) { Text(stringResource(R.string.guide_solved_yes)) }
                    OutlinedButton(onClick = onNo) { Text(stringResource(R.string.guide_solved_no)) }
                }
            }
        }
    }
}

private fun Guide.shareText(footer: String): String = buildString {
    append(title).append("\n\n")
    if (inShort.isNotBlank()) append(inShort).append("\n\n")
    append(bodyMarkdown.trim())
    append("\n\n").append(footer)
}
