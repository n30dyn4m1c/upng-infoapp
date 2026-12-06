package app.upnghub.feature.surveys

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.EmptyState
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.model.Survey
import app.upnghub.core.model.SurveyMode
import app.upnghub.core.ui.HubTopBar
import app.upnghub.core.ui.formattedDate
import app.upnghub.core.ui.openExternalUrl

@Composable
fun SurveysScreen(
    onBack: (() -> Unit)?,
    viewModel: SurveysViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(topBar = { HubTopBar(stringResource(R.string.surveys_title), onBack = onBack) }) { padding ->
        if (!state.loading && state.open.isEmpty() && state.closed.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Poll,
                title = stringResource(R.string.surveys_empty_title),
                message = stringResource(R.string.surveys_empty_message),
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            if (state.open.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.surveys_open)) }
                items(state.open, key = { it.id }) { SurveyRow(it, enabled = true) }
            }
            if (state.closed.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.surveys_closed)) }
                items(state.closed, key = { it.id }) { SurveyRow(it, enabled = false) }
            }
        }
    }
}

@Composable
private fun SurveyRow(survey: Survey, enabled: Boolean) {
    val context = LocalContext.current
    val url = (survey.mode as? SurveyMode.External)?.url
    ListItem(
        headlineContent = { Text(survey.title) },
        supportingContent = {
            val closes = survey.closesAt?.formattedDate()
            Text(
                buildString {
                    append(survey.description)
                    if (closes != null) {
                        if (isNotEmpty()) append('\n')
                        append(
                            if (enabled) {
                                stringResource(R.string.surveys_closes, closes)
                            } else {
                                stringResource(R.string.surveys_closed_on, closes)
                            },
                        )
                    }
                },
            )
        },
        leadingContent = { Icon(Icons.Outlined.Poll, contentDescription = null) },
        trailingContent = if (enabled && url != null) {
            { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null) }
        } else {
            null
        },
        modifier = if (enabled && url != null) Modifier.clickable { context.openExternalUrl(url) } else Modifier,
    )
}
