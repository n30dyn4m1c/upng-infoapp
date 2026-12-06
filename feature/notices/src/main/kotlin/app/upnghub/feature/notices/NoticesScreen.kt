package app.upnghub.feature.notices

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.EmptyState
import app.upnghub.core.designsystem.HubIcons
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.ui.NoticeRow
import app.upnghub.core.ui.noticeCategoryLabel

/** The Notices tab: every current notice, newest first, with category filters. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoticesScreen(
    onOpenNotice: (String) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    viewModel: NoticesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notices_title)) },
                actions = {
                    if (state.unreadCount > 0) {
                        IconButton(onClick = viewModel::markAllRead) {
                            Icon(Icons.Outlined.DoneAll, contentDescription = stringResource(R.string.notices_mark_all_read))
                        }
                    }
                    IconButton(onClick = onOpenNotificationSettings) {
                        Icon(
                            Icons.Outlined.NotificationsNone,
                            contentDescription = stringResource(R.string.notices_alert_settings),
                        )
                    }
                },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                if (state.categories.size > 1) {
                    item(key = "filters") {
                        CategoryFilters(state.categories, state.selectedCategory, viewModel::selectCategory)
                    }
                }
                if (!state.loading && state.notices.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            icon = HubIcons.Notice,
                            title = stringResource(R.string.notices_empty_title),
                            message = stringResource(R.string.notices_empty_message),
                        )
                    }
                }
                items(state.notices, key = { it.id }) { notice ->
                    NoticeRow(notice, onClick = { onOpenNotice(notice.id) })
                }
            }
        }
    }
}

@Composable
private fun CategoryFilters(categories: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.m, vertical = Spacing.xs),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.notices_filter_all)) },
        )
        categories.forEach { category ->
            FilterChip(
                selected = selected == category,
                onClick = { onSelect(if (selected == category) null else category) },
                label = { Text(stringResource(noticeCategoryLabel(category))) },
            )
        }
    }
}
