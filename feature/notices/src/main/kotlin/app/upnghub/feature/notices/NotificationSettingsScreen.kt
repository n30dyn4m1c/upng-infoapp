package app.upnghub.feature.notices

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.SectionHeader
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.PushTopic
import app.upnghub.core.ui.HubTopBar

/** Which notices send an alert. Reached from the Notices tab and from More. */
@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    viewModel: NotificationSettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var systemEnabled by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    // The student may change this in Android's settings and come back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    Scaffold(topBar = { HubTopBar(stringResource(R.string.alerts_title), onBack = onBack) }) { padding ->
        val current = settings ?: return@Scaffold
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
            when {
                !current.pushAvailable -> InfoCard(stringResource(R.string.alerts_unavailable))
                !systemEnabled -> InfoCard(stringResource(R.string.alerts_system_off)) {
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }) { Text(stringResource(R.string.alerts_open_settings)) }
                }
            }

            Text(
                stringResource(R.string.alerts_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
            )

            val enabled = current.pushAvailable
            TopicRow(PushTopic.ALL, current.topics, enabled, viewModel::setTopicEnabled)
            HorizontalDivider()
            SectionHeader(stringResource(R.string.alerts_more_topics))
            PushTopic.entries.filter { it != PushTopic.ALL }.forEach { topic ->
                TopicRow(topic, current.topics, enabled, viewModel::setTopicEnabled)
            }
        }
    }
}

@Composable
private fun TopicRow(
    topic: PushTopic,
    selected: Set<PushTopic>,
    enabled: Boolean,
    onChange: (PushTopic, Boolean) -> Unit,
) {
    val checked = topic in selected
    val (title, summary) = topic.labels()
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(stringResource(summary)) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        modifier = Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = { onChange(topic, it) },
        ),
    )
}

@Composable
private fun InfoCard(text: String, action: (@Composable () -> Unit)? = null) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth().padding(Spacing.m),
    ) {
        ListItem(
            headlineContent = { Text(text) },
            leadingContent = { Icon(Icons.Outlined.NotificationsOff, contentDescription = null) },
            colors = androidx.compose.material3.ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
        action?.let { Column(Modifier.padding(start = Spacing.s, bottom = Spacing.s)) { it() } }
    }
}

private fun PushTopic.labels(): Pair<Int, Int> = when (this) {
    PushTopic.ALL -> R.string.alerts_topic_all to R.string.alerts_topic_all_summary
    PushTopic.CAMPUS_WAIGANI -> R.string.alerts_topic_waigani to R.string.alerts_topic_waigani_summary
    PushTopic.CAMPUS_TAURAMA -> R.string.alerts_topic_taurama to R.string.alerts_topic_taurama_summary
    PushTopic.FIRST_YEAR -> R.string.alerts_topic_first_year to R.string.alerts_topic_first_year_summary
    PushTopic.POSTGRADUATE -> R.string.alerts_topic_postgraduate to R.string.alerts_topic_postgraduate_summary
}
