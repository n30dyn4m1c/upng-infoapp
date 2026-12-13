package app.upnghub

import android.content.Context
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.upnghub.core.ui.LocalOpenGetHelp
import app.upnghub.core.ui.email
import app.upnghub.core.ui.openExternalUrl
import app.upnghub.feature.dates.DatesScreen
import app.upnghub.feature.explore.ExploreScreen
import app.upnghub.feature.explore.SystemsScreen
import app.upnghub.feature.explore.TopicScreen
import app.upnghub.feature.faq.FaqsScreen
import app.upnghub.feature.guide.GuideScreen
import app.upnghub.feature.help.ContactsScreen
import app.upnghub.feature.help.GetHelpScreen
import app.upnghub.feature.help.HelpRequestArgs
import app.upnghub.feature.help.HelpRequestScreen
import app.upnghub.feature.home.ServiceStatusScreen
import app.upnghub.feature.troubleshoot.TroubleshooterScreen
import app.upnghub.feature.troubleshoot.TroubleshootersScreen
import app.upnghub.feature.home.HomeScreen
import app.upnghub.feature.saved.ChecklistScreen
import app.upnghub.feature.saved.SavedScreen
import app.upnghub.feature.search.SearchScreen
import app.upnghub.feature.settings.AboutScreen
import app.upnghub.feature.settings.PrivacyScreen
import app.upnghub.feature.settings.SettingsScreen
import app.upnghub.feature.surveys.SurveysScreen
import app.upnghub.navigation.AboutKey
import app.upnghub.navigation.BrowseKey
import app.upnghub.navigation.ChecklistKey
import app.upnghub.navigation.ContactsKey
import app.upnghub.navigation.DatesKey
import app.upnghub.navigation.FaqsKey
import app.upnghub.navigation.GetHelpKey
import app.upnghub.navigation.GuideKey
import app.upnghub.navigation.HelpRequestKey
import app.upnghub.navigation.StatusKey
import app.upnghub.navigation.TroubleshooterKey
import app.upnghub.navigation.TroubleshootersKey
import app.upnghub.navigation.HomeKey
import app.upnghub.navigation.PrivacyKey
import app.upnghub.navigation.SavedKey
import app.upnghub.navigation.SearchKey
import app.upnghub.navigation.SettingsKey
import app.upnghub.navigation.SurveysKey
import app.upnghub.navigation.SystemsKey
import app.upnghub.navigation.TopLevelKeys
import app.upnghub.navigation.TopicKey

private data class Tab(val key: NavKey, val label: Int, val selected: ImageVector, val unselected: ImageVector)

private val tabs = listOf(
    Tab(HomeKey, R.string.tab_home, Icons.Filled.Home, Icons.Outlined.Home),
    Tab(BrowseKey, R.string.tab_browse, Icons.Filled.GridView, Icons.Outlined.GridView),
    Tab(DatesKey, R.string.tab_dates, Icons.Filled.Event, Icons.Outlined.Event),
    Tab(SavedKey, R.string.tab_saved, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
)

/** Single-activity shell: bottom bar plus one Navigation 3 back stack. */
@Composable
fun HubApp(deepLink: NavKey?, onDeepLinkHandled: () -> Unit, appVersion: String, feedbackEmail: String) {
    val backStack = rememberNavBackStack(HomeKey)
    val context = LocalContext.current

    LaunchedEffect(deepLink) {
        if (deepLink != null) {
            backStack.add(deepLink)
            onDeepLinkHandled()
        }
    }

    val current = backStack.lastOrNull()
    // The tab that owns the current screen: the last top-level key on the stack.
    val currentTab = backStack.lastOrNull { it in TopLevelKeys } ?: HomeKey
    val openGetHelp: () -> Unit = { if (backStack.lastOrNull() != GetHelpKey) backStack.add(GetHelpKey) }
    val resources = LocalResources.current
    val reportSubject = stringResource(R.string.report_subject_general)
    val reportBody = stringResource(R.string.report_body, appVersion)
    val reportProblem: (String?) -> Unit = { page ->
        context.reportProblem(
            feedbackEmail = feedbackEmail,
            subject = page?.let { resources.getString(R.string.report_subject, it) } ?: reportSubject,
            body = reportBody,
        )
    }

    CompositionLocalProvider(LocalOpenGetHelp provides openGetHelp) {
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
            val openTroubleshooters: () -> Unit = { backStack.add(TroubleshootersKey) }
            val openTroubleshooter: (String) -> Unit = { backStack.add(TroubleshooterKey(it)) }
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
                            onOpenGetHelp = openGetHelp,
                            onOpenSettings = { backStack.add(SettingsKey) },
                            onOpenChecklist = { backStack.add(ChecklistKey) },
                            onOpenDates = { backStack.selectTab(DatesKey) },
                            onOpenStatus = { backStack.add(StatusKey) },
                            onOpenTroubleshooters = openTroubleshooters,
                        )
                    }
                    entry<BrowseKey> {
                        ExploreScreen(
                            onOpenTopic = { backStack.add(TopicKey(it)) },
                            onOpenSystems = { backStack.add(SystemsKey) },
                            onOpenFaqs = { backStack.add(FaqsKey()) },
                            onOpenContacts = { backStack.add(ContactsKey()) },
                            onOpenChecklist = { backStack.add(ChecklistKey) },
                            onOpenSearch = { backStack.add(SearchKey) },
                        )
                    }
                    entry<DatesKey> { DatesScreen(onOpenGuide = openGuide) }
                    entry<SavedKey> {
                        SavedScreen(onOpenGuide = openGuide, onOpenChecklist = { backStack.add(ChecklistKey) })
                    }
                    entry<TopicKey> { key ->
                        TopicScreen(slug = key.slug, onBack = back, onOpenGuide = openGuide, onOpenTroubleshooter = openTroubleshooter)
                    }
                    entry<GuideKey> { key ->
                        GuideScreen(
                            slug = key.slug,
                            onBack = back,
                            onOpenGuide = openGuide,
                            onReportProblem = reportProblem,
                            onStillNeedHelp = { slug, topic -> backStack.add(HelpRequestKey(category = topic, guideSlug = slug)) },
                        )
                    }
                    entry<FaqsKey> { key -> FaqsScreen(initialTopic = key.topic, onBack = back) }
                    entry<SystemsKey> { SystemsScreen(onBack = back, onOpenGuide = openGuide) }
                    entry<SearchKey> {
                        SearchScreen(
                            onBack = back,
                            onOpenGuide = openGuide,
                            onOpenTopic = { backStack.add(TopicKey(it)) },
                            onOpenContact = { backStack.add(ContactsKey(it)) },
                            onOpenTroubleshooter = openTroubleshooter,
                        )
                    }
                    entry<GetHelpKey> {
                        GetHelpScreen(
                            onBack = back,
                            onOpenGuide = openGuide,
                            onOpenContacts = { backStack.add(ContactsKey()) },
                            onOpenTroubleshooters = openTroubleshooters,
                            onPrepareRequest = { backStack.add(HelpRequestKey()) },
                        )
                    }
                    entry<ContactsKey> { key -> ContactsScreen(onBack = back, onOpenGuide = openGuide, highlightId = key.highlight) }
                    entry<ChecklistKey> { ChecklistScreen(onBack = back, onOpenGuide = openGuide, onOpenGetHelp = openGetHelp) }
                    entry<SurveysKey> { SurveysScreen(onBack = back) }
                    entry<SettingsKey> {
                        SettingsScreen(
                            appVersion = appVersion,
                            onBack = back,
                            onOpenSurveys = { backStack.add(SurveysKey) },
                            onOpenFaqs = { backStack.add(FaqsKey()) },
                            onOpenAbout = { backStack.add(AboutKey) },
                            onOpenPrivacy = { backStack.add(PrivacyKey) },
                            onReportProblem = { reportProblem(null) },
                        )
                    }
                    entry<AboutKey> { AboutScreen(appVersion = appVersion, onBack = back) }
                    entry<PrivacyKey> { PrivacyScreen(onBack = back) }
                    entry<StatusKey> {
                        ServiceStatusScreen(onBack = back, onOpenGuide = openGuide, onOpenTroubleshooters = openTroubleshooters)
                    }
                    entry<TroubleshootersKey> { TroubleshootersScreen(onBack = back, onOpenTroubleshooter = openTroubleshooter) }
                    entry<TroubleshooterKey> { key ->
                        TroubleshooterScreen(
                            id = key.id,
                            onBack = back,
                            onOpenGuide = openGuide,
                            onEscalate = { category, treeId, path ->
                                backStack.add(HelpRequestKey(category = category, troubleshooterId = treeId, path = path))
                            },
                        )
                    }
                    entry<HelpRequestKey> { key ->
                        HelpRequestScreen(
                            args = HelpRequestArgs(key.category, key.guideSlug, key.troubleshooterId, key.path),
                            appVersion = appVersion,
                            fallbackEmail = feedbackEmail,
                            onBack = back,
                        )
                    }
                },
            )
        }
    }
}

/** Home is always the root; other tabs sit directly on top of it. */
private fun MutableList<NavKey>.selectTab(tab: NavKey) {
    clear()
    add(HomeKey)
    if (tab != HomeKey) add(tab)
}

private const val CONTACT_US_URL = "https://www.upng.ac.pg/contact-us"

/** Emails the content team when an address is configured, otherwise opens UPNG's Contact Us page. */
private fun Context.reportProblem(feedbackEmail: String, subject: String, body: String) {
    if (feedbackEmail.isNotBlank()) email(feedbackEmail, subject, body) else openExternalUrl(CONTACT_US_URL)
}
