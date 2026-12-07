package app.upnghub.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Brand artwork. The UPNG crest may only be used from approved master artwork supplied by the
 * university (proposal section 5.1). Until it is supplied, [crest] stays null and the app shows
 * the wordmark alone. To add it: put the approved vector in this module's res/drawable as
 * `upng_crest.xml` (it is kept out of the open-source licence; see brand-assets/README.md) and set
 * [crest] to `R.drawable.upng_crest`.
 */
object BrandAssets {
    @DrawableRes
    val crest: Int? = null

    const val UNIVERSITY_NAME = "University of Papua New Guinea"
    const val MOTTO = "Premier University of PNG and the Pacific"
}

/**
 * The university's mark: the crest (when approved artwork is present) beside the wordmark.
 * Used on Home's header, the welcome screen and About. Never as decoration elsewhere.
 */
@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    crestSize: Dp = 40.dp,
    showMotto: Boolean = false,
    centered: Boolean = false,
) {
    val content: @Composable () -> Unit = {
        BrandAssets.crest?.let {
            Image(
                painter = painterResource(it),
                contentDescription = BrandAssets.UNIVERSITY_NAME,
                modifier = Modifier.size(crestSize),
            )
        }
        Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
            Text(
                text = BrandAssets.UNIVERSITY_NAME,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MaterialTheme.typography.titleLarge.fontFamily),
                color = MaterialTheme.colorScheme.primary,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            )
            if (showMotto) {
                Text(
                    text = BrandAssets.MOTTO,
                    style = MaterialTheme.typography.bodySmall,
                    color = HubThemeTokens.brand.formalAccent,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                )
            }
        }
    }
    if (centered) {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            content()
        }
    } else {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            content()
        }
    }
}

/** The most important element of a guide: the short answer, on a warm gold background. */
@Composable
fun InShortCard(title: String, text: String, modifier: Modifier = Modifier) {
    Surface(
        color = HubThemeTokens.brand.highlightContainer,
        contentColor = HubThemeTokens.brand.onHighlightContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = HubThemeTokens.brand.formalAccent,
                modifier = Modifier.semantics { heading() },
            )
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** A warning such as "This page may be out of date". Amber, with an icon, never colour alone. */
@Composable
fun WarningBanner(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = HubThemeTokens.brand.warningContainer,
        contentColor = HubThemeTokens.brand.onWarningContainer,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(Spacing.m), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** A slim, neutral bar. Being offline is normal, so this is never red. */
@Composable
fun OfflineBanner(text: String, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** A time-critical card on Home: warm card with a gold bar on the left. */
@Composable
fun RightNowCard(
    title: String,
    detail: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    val body: @Composable () -> Unit = {
        Row(Modifier.heightIn(min = 72.dp)) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(72.dp)
                    .background(HubThemeTokens.brand.gold),
            )
            Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (onClick != null) {
        Card(onClick = onClick, colors = colors, modifier = modifier.fillMaxWidth()) { body() }
    } else {
        Card(colors = colors, modifier = modifier.fillMaxWidth()) { body() }
    }
}

/** A step number or icon in a navy circle. */
@Composable
fun BadgeCircle(text: String, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

/** Muted metadata line: dates, owners and sources. */
@Composable
fun MetaText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = HubThemeTokens.brand.muted, modifier = modifier)
}
