package app.upnghub.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.upnghub.core.designsystem.MetaText
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.model.Contact

/**
 * An office or service with large Call and Email buttons. Calls open the phone's dialler, which
 * needs no permission and lets the student check the number first.
 */
@Composable
fun ContactCard(
    contact: Contact,
    modifier: Modifier = Modifier,
    onOpenGuide: ((String) -> Unit)? = null,
    prominent: Boolean = false,
) {
    val context = LocalContext.current
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                contact.name,
                style = if (prominent) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (contact.summary.isNotBlank()) Text(contact.summary, style = MaterialTheme.typography.bodyMedium)
            contact.hours.forEach { MetaText(it) }
            if (contact.location.isNotBlank()) MetaText(contact.location)
            if (contact.note.isNotBlank()) {
                Text(
                    contact.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
                modifier = Modifier.padding(top = Spacing.s),
            ) {
                contact.phones.forEach { phone ->
                    val label = stringResource(R.string.ui_call_number, phone)
                    FilledTonalButton(
                        onClick = { context.dial(phone) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) {
                        Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.padding(end = Spacing.s))
                        Text(if (prominent) label else phone)
                    }
                }
                contact.emails.forEach { email ->
                    OutlinedButton(onClick = { context.email(email) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.padding(end = Spacing.s))
                        Text(email)
                    }
                }
                val guide = contact.guide
                if (guide != null && onOpenGuide != null) {
                    TextButton(onClick = { onOpenGuide(guide) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.padding(end = Spacing.s))
                        Text(stringResource(R.string.ui_more_info))
                    }
                }
            }
        }
    }
}

/** Opens the dialler with [number] filled in. */
fun Context.dial(number: String) {
    startSafely(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number.filter { it.isDigit() || it == '+' })))
}

fun Context.email(address: String, subject: String? = null, body: String? = null) {
    val uri = buildString {
        append("mailto:").append(address)
        val params = listOfNotNull(
            subject?.let { "subject=" + Uri.encode(it) },
            body?.let { "body=" + Uri.encode(it) },
        )
        if (params.isNotEmpty()) append('?').append(params.joinToString("&"))
    }
    startSafely(Intent(Intent.ACTION_SENDTO, Uri.parse(uri)))
}

private fun Context.startSafely(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No dialler or email app (for example a tablet): nothing sensible to do.
    }
}
