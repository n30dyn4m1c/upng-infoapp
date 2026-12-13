package app.upnghub.feature.help

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.MetaText
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.designsystem.WarningBanner
import app.upnghub.core.model.Campus
import app.upnghub.core.model.HelpDiagnostics
import app.upnghub.core.model.HelpRequest
import app.upnghub.core.model.StudentType
import app.upnghub.core.model.Troubleshooter
import app.upnghub.core.ui.HubTopBar
import app.upnghub.core.ui.email
import app.upnghub.core.ui.label
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Prepare help request (Smart Escalation). Works fully offline: nothing is sent until the student
 * copies, shares or emails the summary. No passwords and no ID numbers are collected.
 */
@Composable
fun HelpRequestScreen(
    args: HelpRequestArgs,
    appVersion: String,
    /** Used for the email draft only when content has no ICT Division email. */
    fallbackEmail: String,
    onBack: () -> Unit,
    viewModel: HelpRequestViewModel = hiltViewModel<HelpRequestViewModel, HelpRequestViewModel.Factory> { it.create(args) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val form = state.form
    var copied by rememberSaveable { mutableStateOf(false) }
    val preparedAt = remember { LocalDateTime.now().format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)) }

    val other = stringResource(R.string.request_category_other)
    val request = HelpRequest(
        campus = form.campus?.let { stringResource(it.label()) },
        serviceCategory = form.category?.let { slug -> state.topics.firstOrNull { it.slug == slug }?.title ?: other },
        affectedSystem = form.systemId?.let { id -> state.systems.firstOrNull { it.id == id }?.name },
        studentType = form.studentType?.let { stringResource(it.label()) },
        description = form.description,
        triedGuides = listOfNotNull(state.triedGuideTitle),
        troubleshooterTitle = state.troubleshooterTitle,
        troubleshooterPath = state.path,
        diagnostics = HelpDiagnostics(
            appVersion = appVersion,
            platform = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            online = state.online,
            preparedAt = preparedAt,
        ),
    )
    val text = request.format()
    val emailTo = state.escalationEmail ?: fallbackEmail.takeIf { it.isNotBlank() }
    val shareTitle = stringResource(R.string.request_share)

    Scaffold(topBar = { HubTopBar(stringResource(R.string.request_title), onBack = onBack) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(stringResource(R.string.request_intro), style = MaterialTheme.typography.bodyLarge)

            Choices(
                title = stringResource(R.string.request_campus),
                options = Campus.entries.map { it to stringResource(it.label()) },
                selected = form.campus,
                notSure = stringResource(R.string.request_not_sure),
                onSelect = { value -> viewModel.update { it.copy(campus = value, systemId = null) } },
            )
            Choices(
                title = stringResource(R.string.request_category),
                options = state.topics.map { it.slug to it.title } + (Troubleshooter.OTHER_CATEGORY to other),
                selected = form.category,
                notSure = null,
                onSelect = { value -> viewModel.update { it.copy(category = value) } },
            )
            if (state.systems.isNotEmpty()) {
                Choices(
                    title = stringResource(R.string.request_system),
                    options = state.systems.map { it.id to it.name },
                    selected = form.systemId,
                    notSure = stringResource(R.string.request_not_sure),
                    onSelect = { value -> viewModel.update { it.copy(systemId = value) } },
                )
            }
            Choices(
                title = stringResource(R.string.request_student_type),
                options = StudentType.entries.map { it to stringResource(it.label()) },
                selected = form.studentType,
                notSure = stringResource(R.string.request_not_sure),
                onSelect = { value -> viewModel.update { it.copy(studentType = value) } },
            )

            OutlinedTextField(
                value = form.description,
                onValueChange = { value -> copied = false; viewModel.update { it.copy(description = value.take(HelpRequest.MAX_DESCRIPTION)) } },
                label = { Text(stringResource(R.string.request_description)) },
                supportingText = { Text(stringResource(R.string.request_description_help)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            if (HelpRequest.looksLikeSecret(form.description)) {
                WarningBanner(stringResource(R.string.request_password_warning))
            }

            Text(stringResource(R.string.request_preview), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            MetaText(stringResource(R.string.request_preview_help))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(Spacing.m),
                )
            }

            Button(
                onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText(shareTitle, text))
                    copied = true
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                Text(stringResource(R.string.request_copy), Modifier.padding(start = Spacing.s))
            }
            if (copied) {
                Text(
                    stringResource(R.string.request_copied),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            OutlinedButton(
                onClick = {
                    val send = Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_SUBJECT, request.emailSubject())
                        .putExtra(Intent.EXTRA_TEXT, text)
                    context.startActivity(Intent.createChooser(send, shareTitle))
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null)
                Text(stringResource(R.string.request_share), Modifier.padding(start = Spacing.s))
            }
            if (emailTo != null) {
                OutlinedButton(onClick = { context.email(emailTo, request.emailSubject(), text) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Email, contentDescription = null)
                    Text(stringResource(R.string.request_email, emailTo), Modifier.padding(start = Spacing.s))
                }
                state.escalationName?.let { MetaText(stringResource(R.string.request_email_note, it)) }
            } else {
                MetaText(stringResource(R.string.request_no_email))
            }
            MetaText(stringResource(R.string.request_privacy))
        }
    }
}

/** A labelled radio group, with an optional "Not sure" choice that clears the answer. */
@Composable
private fun <T> Choices(
    title: String,
    options: List<Pair<T, String>>,
    selected: T?,
    notSure: String?,
    onSelect: (T?) -> Unit,
) {
    Column(Modifier.selectableGroup()) {
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        options.forEach { (value, label) -> ChoiceRow(label, selected == value) { onSelect(value) } }
        if (notSure != null) ChoiceRow(notSure, selected == null) { onSelect(null) }
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = Spacing.s))
    }
}
