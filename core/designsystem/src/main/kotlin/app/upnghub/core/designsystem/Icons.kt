package app.upnghub.core.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.AppRegistration
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

/** Maps the icon names used in content (topics.json) to Material icons. Unknown names fall back to Info. */
object HubIcons {
    fun topic(name: String): ImageVector = when (name) {
        "start" -> Icons.Outlined.Flag
        "registration" -> Icons.Outlined.AppRegistration
        "fees" -> Icons.Outlined.Payments
        "academic" -> Icons.Outlined.School
        "library" -> Icons.AutoMirrored.Outlined.LibraryBooks
        "ict" -> Icons.Outlined.Computer
        "services" -> Icons.Outlined.HealthAndSafety
        "accommodation" -> Icons.Outlined.Apartment
        "campus" -> Icons.Outlined.Celebration
        "contacts" -> Icons.Outlined.ContactPhone
        "wifi" -> Icons.Outlined.Wifi
        "email" -> Icons.Outlined.Email
        "key" -> Icons.Outlined.Key
        "badge" -> Icons.Outlined.Badge
        "build" -> Icons.Outlined.Build
        "security" -> Icons.Outlined.Security
        else -> Icons.Outlined.Info
    }

    /** Icons for the official systems grid, by link id prefix. */
    fun system(id: String): ImageVector = when {
        id == "uis" -> Icons.Outlined.AccountBalance
        id.startsWith("moodle") -> Icons.Outlined.School
        id.contains("email") -> Icons.Outlined.Email
        id == "announcements" -> Icons.Outlined.Campaign
        id.contains("website") -> Icons.Outlined.Language
        id.contains("faq") -> Icons.AutoMirrored.Outlined.HelpOutline
        else -> Icons.Outlined.Link
    }

    val Guide: ImageVector get() = Icons.AutoMirrored.Outlined.Article
    val Faq: ImageVector get() = Icons.AutoMirrored.Outlined.HelpOutline
    val Link: ImageVector get() = Icons.Outlined.Link
    val Troubleshoot: ImageVector get() = Icons.Outlined.Build

    /** Service status icons, so state is never shown by colour alone. Ids as in status.json. */
    fun serviceState(id: String): ImageVector = when (id) {
        "operational" -> Icons.Outlined.CheckCircle
        "degraded" -> Icons.Outlined.Warning
        "outage" -> Icons.Outlined.ErrorOutline
        "maintenance" -> Icons.Outlined.Build
        else -> Icons.AutoMirrored.Outlined.HelpOutline
    }
}
