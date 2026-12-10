package app.upnghub.core.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.upnghub.core.designsystem.HubIcons
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.Faq
import app.upnghub.core.model.Guide
import app.upnghub.core.model.Link

@Composable
fun GuideRow(guide: Guide, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ListItem(
        headlineContent = { Text(guide.title) },
        supportingContent = guide.summary.takeIf { it.isNotBlank() }?.let { { Text(it, maxLines = 2) } },
        leadingContent = { Icon(HubIcons.Guide, contentDescription = null) },
        modifier = modifier.clickable(onClickLabel = stringResource(R.string.ui_open_guide), onClick = onClick),
    )
}

/** An external link. Tapping opens it in a Custom Tab; [onLoginHelp] opens its "how to log in" guide. */
@Composable
fun LinkRow(link: Link, modifier: Modifier = Modifier, onLoginHelp: ((String) -> Unit)? = null) {
    val context = LocalContext.current
    ListItem(
        headlineContent = { Text(link.title) },
        supportingContent = {
            Column {
                if (link.description.isNotBlank()) Text(link.description, maxLines = 3)
                // Show where the link goes and, for documents, how much data it costs.
                Text(
                    text = link.costLabel(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
                val guide = link.loginGuide
                if (guide != null && onLoginHelp != null) {
                    Text(
                        text = stringResource(R.string.ui_login_help),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .padding(top = Spacing.xs)
                            .clickable(role = Role.Button) { onLoginHelp(guide) }
                            .padding(vertical = Spacing.s),
                    )
                }
            }
        },
        leadingContent = { Icon(HubIcons.system(link.id), contentDescription = null) },
        trailingContent = {
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = stringResource(R.string.ui_opens_in_browser))
        },
        modifier = modifier.clickable(onClickLabel = stringResource(R.string.ui_open_link)) {
            context.openExternalUrl(link.url)
        },
    )
}

/** A question that expands in place to show its Markdown answer. */
@Composable
fun FaqItem(faq: Faq, modifier: Modifier = Modifier, initiallyExpanded: Boolean = false) {
    var expanded by rememberSaveable(faq.id) { mutableStateOf(initiallyExpanded) }
    val state = stringResource(if (expanded) R.string.ui_expanded else R.string.ui_collapsed)
    Column(modifier = modifier.animateContentSize()) {
        ListItem(
            headlineContent = { Text(faq.question) },
            leadingContent = { Icon(HubIcons.Faq, contentDescription = null) },
            trailingContent = {
                Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
            },
            modifier = Modifier
                .clickable(role = Role.Button) { expanded = !expanded }
                .semantics { stateDescription = state },
        )
        if (expanded) {
            MarkdownText(
                markdown = faq.answerMarkdown,
                modifier = Modifier.padding(start = 56.dp, end = Spacing.m, bottom = Spacing.m),
            )
        }
    }
}

/** "upng.ac.pg" for web pages, or "PDF · 1.2 MB · upng.ac.pg" for documents. */
fun Link.costLabel(): String = buildString {
    fileType?.let { append(it.uppercase()).append(" · ") }
    sizeBytes?.let { append(formatBytes(it)).append(" · ") }
    append(host)
}

/** Human-readable size: "53 KB", "1.2 MB". */
fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${(bytes + 512) / 1024} KB"
    else -> String.format(java.util.Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
}
