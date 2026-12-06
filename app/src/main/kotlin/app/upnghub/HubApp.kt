package app.upnghub

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.upnghub.feature.explore.ExploreScreen
import app.upnghub.feature.explore.SystemsScreen
import app.upnghub.feature.explore.TopicScreen
import app.upnghub.feature.faq.FaqsScreen
import app.upnghub.feature.guide.GuideScreen
import app.upnghub.feature.home.HomeScreen
import app.upnghub.feature.search.SearchScreen
import app.upnghub.feature.settings.AboutScreen
import app.upnghub.feature.settings.MoreScreen
import app.upnghub.feature.settings.PrivacyScreen
import app.upnghub.feature.surveys.SurveysScreen
import app.upnghub.navigation.AboutKey
import app.upnghub.navigation.ExploreKey
import app.upnghub.navigation.FaqsKey
import app.upnghub.navigation.GuideKey
import app.upnghub.navigation.HomeKey
import app.upnghub.navigation.MoreKey
import app.upnghub.navigation.PrivacyKey
import app.upnghub.navigation.SearchKey
import app.upnghub.navigation.SurveysKey
import app.upnghub.navigation.SystemsKey
import app.upnghub.navigation.TopLevelKeys
import app.upnghub.navigation.TopicKey

private data class Tab(val key: NavKey, val label: Int, val selected: ImageVector, val unselected: ImageVector)

private val tabs = listOf(
    Tab(HomeKey, R.string.tab_home, Icons.Filled.Home, Icons.Outlined.Home),
    Tab(ExploreKey, R.string.tab_explore, Icons.Filled.Explore, Icons.Outlined.Explore),
    Tab(MoreKey, R.string.tab_more, Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz),
)

/** Single-activity shell: bottom bar plus one Navigation 3 back stack. */
@Composable
fun HubApp(deepLink: NavKey?, onDeepLinkHandled: () -> Unit, appVersion: String) {
    val backStack = rememberNavBackStack(HomeKey)

    LaunchedEffect(deepLink) {
        if (deepLink != null) {
            backStack.add(deepLink)
            onDeepLinkHandled()
        }
    }

    val current = backStack.lastOrNull()
    // The tab that owns the current screen: the last top-level key on the stack.
    val currentTab = backStack.lastOrNull { it in TopLevelKeys } ?: HomeKey

    Scaffold(
        bottomBar = {
            if (current in TopLevelKeys) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = tab.key == currentTab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { backStack.selectTab(tab.key) },
                            icon = { Icon(if (selected) tab.selected else tab.unselected, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
        val openGuide: (String) -> Unit = { backStack.add(GuideKey(it)) }
        NavDisplay(
            backStack = backStack,
            onBack = back,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<HomeKey> {
                    HomeScreen(
                        onOpenSearch = { backStack.add(SearchKey) },
                        onOpenGuide = openGuide,
                        onOpenSystems = { backStack.add(SystemsKey) },
                        onOpenSurveys = { backStack.add(SurveysKey) },
                    )
                }
                entry<ExploreKey> {
                    ExploreScreen(
                        onOpenTopic = { backStack.add(TopicKey(it)) },
                        onOpenSystems = { backStack.add(SystemsKey) },
                        onOpenFaqs = { backStack.add(FaqsKey()) },
                    )
                }
                entry<MoreKey> {
                    MoreScreen(
                        appVersion = appVersion,
                        onOpenSurveys = { backStack.add(SurveysKey) },
                        onOpenFaqs = { backStack.add(FaqsKey()) },
                        onOpenAbout = { backStack.add(AboutKey) },
                        onOpenPrivacy = { backStack.add(PrivacyKey) },
                    )
                }
                entry<TopicKey> { key -> TopicScreen(slug = key.slug, onBack = back, onOpenGuide = openGuide) }
                entry<GuideKey> { key -> GuideScreen(slug = key.slug, onBack = back, onOpenGuide = openGuide) }
                entry<FaqsKey> { key -> FaqsScreen(initialTopic = key.topic, onBack = back) }
                entry<SystemsKey> { SystemsScreen(onBack = back, onOpenGuide = openGuide) }
                entry<SearchKey> {
                    SearchScreen(
                        onBack = back,
                        onOpenGuide = openGuide,
                        onOpenTopic = { backStack.add(TopicKey(it)) },
                    )
                }
                entry<SurveysKey> { SurveysScreen(onBack = back) }
                entry<AboutKey> { AboutScreen(appVersion = appVersion, onBack = back) }
                entry<PrivacyKey> { PrivacyScreen(onBack = back) }
            },
        )
    }
}

/** Home is always the root; other tabs sit directly on top of it. */
private fun MutableList<NavKey>.selectTab(tab: NavKey) {
    clear()
    add(HomeKey)
    if (tab != HomeKey) add(tab)
}
