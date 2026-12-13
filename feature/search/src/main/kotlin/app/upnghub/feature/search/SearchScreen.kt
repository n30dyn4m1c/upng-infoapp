package app.upnghub.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.EmptyState
import app.upnghub.core.designsystem.HubIcons
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.model.Faq
import app.upnghub.core.model.SearchResult
import app.upnghub.core.model.SearchResultType
import app.upnghub.core.ui.GuideRow
import app.upnghub.core.ui.MarkdownText
import app.upnghub.core.ui.openExternalUrl
import kotlinx.coroutines.launch

/** Offline full-text search across task groups, guides, FAQs, contacts and links. */
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenTopic: (String) -> Unit,
    onOpenContact: (String) -> Unit,
    onOpenTroubleshooter: (String) -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val state by viewModel.results.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var openFaq by remember { mutableStateOf<Faq?>(null) }
    LaunchedEffect(Unit) { focus.requestFocus() }

    openFaq?.let { faq ->
        AlertDialog(
            onDismissRequest = { openFaq = null },
            title = { Text(faq.question) },
            text = { MarkdownText(faq.answerMarkdown, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { openFaq = null }) { Text(stringResource(R.string.search_close)) } },
        )
    }

    Scaffold(
        topBar = {
            TextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                singleLine = true,
                leadingIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.search_back))
                    }
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = stringResource(R.string.search_clear))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { keyboard?.hide() }),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .statusBarsPadding(),
            )
        },
    ) { padding ->
        when {
            query.isBlank() -> LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                if (suggestions.isNotEmpty()) item { SectionHeader(stringResource(R.string.search_suggestions)) }
                items(suggestions, key = { it.slug }) { guide ->
                    GuideRow(guide, onClick = { onOpenGuide(guide.slug) })
                }
            }
            state.results.isEmpty() -> EmptyState(
                icon = Icons.Outlined.SearchOff,
                title = stringResource(R.string.search_no_results_title),
                message = stringResource(R.string.search_no_results_message),
                modifier = Modifier.padding(padding),
            )
            else -> LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                state.results.groupBy { it.type }.forEach { (type, results) ->
                    item(key = "h-$type") { SectionHeader(stringResource(type.label())) }
                    items(results, key = { "${it.type}-${it.refId}" }) { result ->
                        ListItem(
                            headlineContent = { Text(result.title) },
                            supportingContent = { Text(result.snippet.highlighted(), maxLines = 3) },
                            leadingContent = { Icon(type.icon(), contentDescription = null) },
                            modifier = Modifier.clickable {
                                when (result.type) {
                                    SearchResultType.GUIDE -> onOpenGuide(result.refId)
                                    SearchResultType.TOPIC -> onOpenTopic(result.refId)
                                    SearchResultType.FAQ -> scope.launch { openFaq = viewModel.faq(result.refId) }
                                    SearchResultType.CONTACT -> onOpenContact(result.refId)
                                    SearchResultType.TROUBLESHOOTER -> onOpenTroubleshooter(result.refId)
                                    SearchResultType.LINK -> scope.launch {
                                        viewModel.link(result.refId)?.let { context.openExternalUrl(it.url) }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun SearchResultType.label() = when (this) {
    SearchResultType.TOPIC -> R.string.search_group_topics
    SearchResultType.GUIDE -> R.string.search_group_guides
    SearchResultType.FAQ -> R.string.search_group_faqs
    SearchResultType.LINK -> R.string.search_group_links
    SearchResultType.CONTACT -> R.string.search_group_contacts
    SearchResultType.TROUBLESHOOTER -> R.string.search_group_troubleshooters
}

private fun SearchResultType.icon() = when (this) {
    SearchResultType.TOPIC -> HubIcons.topic("")
    SearchResultType.GUIDE -> HubIcons.Guide
    SearchResultType.FAQ -> HubIcons.Faq
    SearchResultType.LINK -> HubIcons.Link
    SearchResultType.CONTACT -> HubIcons.topic("contacts")
    SearchResultType.TROUBLESHOOTER -> HubIcons.Troubleshoot
}

/** Bolds the matched terms marked by the FTS snippet() function. */
@Composable
private fun String.highlighted(): AnnotatedString {
    val color = MaterialTheme.colorScheme.primary
    return buildAnnotatedString {
        var rest = this@highlighted
        while (rest.isNotEmpty()) {
            val start = rest.indexOf(SearchResult.SNIPPET_MARK_START)
            if (start < 0) {
                append(rest)
                break
            }
            append(rest.substring(0, start))
            val end = rest.indexOf(SearchResult.SNIPPET_MARK_END, start + 1).takeIf { it >= 0 } ?: rest.length
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = color)) {
                append(rest.substring(start + 1, end))
            }
            rest = if (end < rest.length) rest.substring(end + 1) else ""
        }
    }
}
