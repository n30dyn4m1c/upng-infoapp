package app.upnghub.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.upnghub.core.designsystem.HubIcons
import app.upnghub.core.model.Notice
import app.upnghub.core.model.NoticeCategories

/** A notice in a list: title, date and category, with an unread dot. */
@Composable
fun NoticeRow(notice: Notice, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val unread = stringResource(R.string.ui_notice_unread)
    ListItem(
        headlineContent = {
            Text(
                notice.title,
                maxLines = 2,
                fontWeight = if (notice.isRead) FontWeight.Normal else FontWeight.SemiBold,
            )
        },
        supportingContent = {
            Text(
                buildString {
                    append(notice.publishedAt.formattedDate())
                    append(" · ")
                    append(stringResource(noticeCategoryLabel(notice.category)))
                    if (notice.urgent) append(" · ").append(stringResource(R.string.ui_notice_urgent))
                },
            )
        },
        leadingContent = {
            Icon(
                imageVector = when {
                    notice.urgent -> Icons.Outlined.PriorityHigh
                    notice.pinned -> Icons.Outlined.PushPin
                    else -> HubIcons.Notice
                },
                contentDescription = if (notice.pinned) stringResource(R.string.ui_notice_pinned) else null,
                tint = if (notice.urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = if (!notice.isRead) {
            {
                Box(
                    Modifier
                        .size(10.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .semantics { contentDescription = unread },
                )
            }
        } else {
            null
        },
        modifier = modifier.clickable(onClickLabel = stringResource(R.string.ui_open_notice), onClick = onClick),
    )
}

@StringRes
fun noticeCategoryLabel(category: String): Int = when (NoticeCategories.normalize(category)) {
    NoticeCategories.ACADEMIC -> R.string.ui_notice_category_academic
    NoticeCategories.REGISTRATION -> R.string.ui_notice_category_registration
    NoticeCategories.FEES -> R.string.ui_notice_category_fees
    NoticeCategories.EXAMS -> R.string.ui_notice_category_exams
    NoticeCategories.EVENTS -> R.string.ui_notice_category_events
    NoticeCategories.CAMPUS -> R.string.ui_notice_category_campus
    NoticeCategories.APP -> R.string.ui_notice_category_app
    else -> R.string.ui_notice_category_general
}
