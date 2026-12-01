package kz.qalqan.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.qalqan.app.ui.screens.CheckScreen
import kz.qalqan.app.ui.screens.FamilyScreen
import kz.qalqan.app.ui.screens.HomeScreen
import kz.qalqan.app.ui.screens.LinkScreen
import kz.qalqan.app.ui.screens.OnboardingScreen
import kz.qalqan.app.ui.screens.PermissionsScreen
import kz.qalqan.app.ui.screens.ReportScreen
import kz.qalqan.app.ui.screens.SettingsScreen
import kz.qalqan.app.ui.screens.TypesScreen
import kz.qalqan.app.ui.theme.Q
import kz.qalqan.app.ui.theme.QalqanTheme
import kz.qalqan.engine.Channel

sealed interface Screen {
    data object Home : Screen
    data class Check(val text: String = "") : Screen
    data class Link(val url: String = "", val channel: Channel = Channel.MANUAL) : Screen
    data object Types : Screen
    data object Family : Screen
    data object Settings : Screen
    data object Permissions : Screen
    data class Report(val eventId: Long? = null, val text: String = "") : Screen
}

class NavModel : ViewModel() {
    val stack = mutableStateListOf<Screen>(Screen.Home)
    val top: Screen get() = stack.last()
    fun go(s: Screen) { stack.add(s) }
    fun tab(s: Screen) { stack.clear(); stack.add(s) }
    fun back(): Boolean = if (stack.size > 1) { stack.removeAt(stack.lastIndex); true } else false
}

/** Bumped on every resume so permission states are re-read after the user returns from Settings. */
val LocalResume = compositionLocalOf { 0 }

class MainActivity : ComponentActivity() {
    private val nav: NavModel by viewModels()
    private val resume = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) route(intent)
        setContent {
            QalqanTheme {
                CompositionLocalProvider(LocalResume provides resume.intValue) { App(nav) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        route(intent)
    }

    override fun onResume() {
        super.onResume()
        resume.intValue++
    }

    private fun route(i: Intent?) {
        when (i?.getStringExtra(EXTRA_OPEN)) {
            OPEN_CHECK -> nav.go(Screen.Check(i.getStringExtra(EXTRA_TEXT).orEmpty()))
            OPEN_LINK -> nav.go(
                Screen.Link(
                    i.getStringExtra(EXTRA_TEXT).orEmpty(),
                    runCatching { Channel.valueOf(i.getStringExtra(EXTRA_CHANNEL).orEmpty()) }.getOrDefault(Channel.MANUAL),
                ),
            )
            OPEN_REPORT -> nav.go(Screen.Report(i.getLongExtra(EXTRA_EVENT, -1).takeIf { it >= 0 }))
        }
    }

    companion object {
        const val EXTRA_OPEN = "open"
        const val EXTRA_TEXT = "text"
        const val EXTRA_EVENT = "event"
        const val EXTRA_CHANNEL = "channel"
        const val OPEN_CHECK = "check"
        const val OPEN_LINK = "link"
        const val OPEN_REPORT = "report"
    }
}

private data class Tab(val screen: Screen, val label: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
private fun App(nav: NavModel) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs by ctx.graph.settings.current.collectAsStateWithLifecycle()
    if (!prefs.loaded) {
        Box(Modifier.fillMaxSize().background(Q.Mist))
        return
    }
    if (!prefs.onboarded) {
        OnboardingScreen(onDone = { ctx.graph.settings.setOnboarded() })
        return
    }
    BackHandler(enabled = nav.stack.size > 1) { nav.back() }

    val tabs = listOf(
        Tab(Screen.Home, R.string.nav_home, Icons.Outlined.Home),
        Tab(Screen.Check(), R.string.nav_check, Icons.Outlined.Search),
        Tab(Screen.Family, R.string.nav_family, Icons.Outlined.FamilyRestroom),
        Tab(Screen.Settings, R.string.nav_settings, Icons.Outlined.Settings),
    )
    val top = nav.top
    val activeTab = when (top) {
        is Screen.Home -> 0
        is Screen.Check, is Screen.Link, is Screen.Types -> 1
        is Screen.Family -> 2
        is Screen.Settings, is Screen.Permissions -> 3
        is Screen.Report -> -1
    }
    Scaffold(
        containerColor = Q.Mist,
        bottomBar = {
            if (activeTab >= 0) {
                NavigationBar(containerColor = Q.White) {
                    tabs.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = i == activeTab,
                            onClick = { nav.tab(t.screen) },
                            icon = { Icon(t.icon, null) },
                            label = { Text(stringResource(t.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Q.Night,
                                selectedTextColor = Q.Night,
                                indicatorColor = Q.Sky.copy(alpha = 0.25f),
                                unselectedIconColor = Q.Muted,
                                unselectedTextColor = Q.Muted,
                            ),
                        )
                    }
                }
            }
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(bottom = pad.calculateBottomPadding())) {
            val m = if (top is Screen.Home) Modifier else Modifier.statusBarsPadding()
            Box(m.fillMaxSize()) {
                when (top) {
                    is Screen.Home -> HomeScreen(nav)
                    is Screen.Check -> CheckScreen(nav, top.text)
                    is Screen.Link -> LinkScreen(nav, top.url, top.channel)
                    is Screen.Types -> TypesScreen(nav)
                    is Screen.Family -> FamilyScreen()
                    is Screen.Settings -> SettingsScreen(nav)
                    is Screen.Permissions -> PermissionsScreen(nav)
                    is Screen.Report -> ReportScreen(nav, top.eventId, top.text)
                }
            }
        }
    }
}
