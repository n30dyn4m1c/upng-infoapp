package app.upnghub.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.mikepenz.markdown.m3.Markdown

/** Renders guide and FAQ Markdown as native Compose text (no WebView). Links open in a Custom Tab. */
@Composable
fun MarkdownText(markdown: String, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalUriHandler provides rememberExternalUriHandler()) {
        Markdown(content = markdown, modifier = modifier)
    }
}
