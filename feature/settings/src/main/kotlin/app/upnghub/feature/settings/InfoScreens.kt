package app.upnghub.feature.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.ui.HubTopBar
import app.upnghub.core.ui.MarkdownText

@Composable
fun AboutScreen(appVersion: String, onBack: () -> Unit) {
    TextPage(stringResource(R.string.more_about), stringResource(R.string.about_markdown, appVersion), onBack)
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    TextPage(stringResource(R.string.more_privacy), stringResource(R.string.privacy_markdown), onBack)
}

@Composable
private fun TextPage(title: String, markdown: String, onBack: () -> Unit) {
    Scaffold(topBar = { HubTopBar(title, onBack = onBack) }) { padding ->
        MarkdownText(
            markdown,
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.m),
        )
    }
}
