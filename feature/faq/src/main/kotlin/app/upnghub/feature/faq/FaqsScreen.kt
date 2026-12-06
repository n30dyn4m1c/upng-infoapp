package app.upnghub.feature.faq

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.upnghub.core.designsystem.Spacing
import app.upnghub.core.ui.FaqItem
import app.upnghub.core.ui.HubTopBar

@Composable
fun FaqsScreen(
    initialTopic: String?,
    onBack: () -> Unit,
    viewModel: FaqsViewModel = hiltViewModel<FaqsViewModel, FaqsViewModel.Factory> { it.create(initialTopic) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(topBar = { HubTopBar(stringResource(R.string.faqs_title), onBack = onBack) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Spacing.m, vertical = Spacing.s),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    item {
                        FilterChip(
                            selected = state.selectedTopic == null,
                            onClick = { viewModel.select(null) },
                            label = { Text(stringResource(R.string.faqs_all)) },
                        )
                    }
                    items(state.topics, key = { it.slug }) { topic ->
                        FilterChip(
                            selected = state.selectedTopic == topic.slug,
                            onClick = { viewModel.select(topic.slug) },
                            label = { Text(topic.title) },
                        )
                    }
                }
            }
            items(state.faqs, key = { it.id }) { FaqItem(it) }
        }
    }
}
