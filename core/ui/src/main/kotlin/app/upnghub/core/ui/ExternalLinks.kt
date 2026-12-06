package app.upnghub.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.UriHandler

/**
 * Opens external sites in a Custom Tab: the student's real browser, with saved passwords and a
 * visible address bar. The app never shows UPNG logins in a WebView (plan decision D9).
 */
fun Context.openExternalUrl(url: String) {
    val uri = Uri.parse(url)
    if (uri.scheme == APP_LINK_SCHEME) {
        openAppLink(uri)
        return
    }
    try {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(this, uri)
    } catch (_: ActivityNotFoundException) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            // No browser installed: nothing sensible to do.
        }
    }
}

/** Scheme of in-app links such as upnghub://guide/{slug}, used in notices and guides. */
const val APP_LINK_SCHEME = "upnghub"

/** Routes an upnghub:// link back into this app, where MainActivity turns it into a screen. */
private fun Context.openAppLink(uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW, uri)
        .setPackage(packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Not reachable: MainActivity handles the scheme.
    }
}

/** A [UriHandler] that routes Markdown links through [openExternalUrl]. */
@Composable
fun rememberExternalUriHandler(): UriHandler {
    val context = LocalContext.current
    return remember(context) {
        object : UriHandler {
            override fun openUri(uri: String) = context.openExternalUrl(uri)
        }
    }
}
