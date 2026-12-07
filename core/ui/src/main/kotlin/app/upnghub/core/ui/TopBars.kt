package app.upnghub.core.ui

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow

/**
 * Opens the Get help now page. Provided once by the app shell so every top bar can offer it
 * without each feature passing a callback around. Null hides the action (for example on the
 * Get help now page itself).
 */
val LocalOpenGetHelp = staticCompositionLocalOf<(() -> Unit)?> { null }

/** Top app bar for detail screens, with a back arrow when [onBack] is set and Get help now. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubTopBar(
    title: String,
    onBack: (() -> Unit)?,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    showGetHelp: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.ui_back))
                }
            }
        },
        actions = {
            actions()
            if (showGetHelp) GetHelpAction()
        },
        scrollBehavior = scrollBehavior,
    )
}

/** The Get help now icon button, for top bars that don't use [HubTopBar]. */
@Composable
fun GetHelpAction() {
    val open = LocalOpenGetHelp.current ?: return
    IconButton(onClick = open) {
        Icon(Icons.Outlined.HealthAndSafety, contentDescription = stringResource(R.string.ui_get_help_now))
    }
}
