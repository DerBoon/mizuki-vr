package com.r3ap3redit.anisurgex.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.InternalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.r3ap3redit.anisurgex.platform.AppBackDispatcher
import com.r3ap3redit.anisurgex.platform.LocalAppBackDispatcher
import com.r3ap3redit.anisurgex.platform.PlatformBackHandler
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, InternalTestApi::class)
class DesktopNavigationIntegrationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun forwardRestoresNavHostPathAndOptionalQueryArguments() {
        lateinit var nav: NavHostController
        val history = NavigationForwardStack<String>()
        val replay = mutableStateOf(false)
        compose.setContent {
            nav = rememberNavController()
            DisposableEffect(nav) {
                val listener = NavController.OnDestinationChangedListener { _, _, _ ->
                    if (!replay.value) history.clear()
                }
                nav.addOnDestinationChangedListener(listener)
                onDispose { nav.removeOnDestinationChangedListener(listener) }
            }
            NavHost(navController = nav, startDestination = "home") {
                composable("home") {}
                composable(Screen.Info.route) {}
                composable(
                    Screen.Watch.route,
                    arguments = listOf("animeId", "episodeNumber", "server", "lang", "offlinePath", "offlineTitle", "resumeAt", "standaloneTitle")
                        .map { name -> navArgument(name) {
                            type = NavType.StringType
                            if (name != "animeId" && name != "episodeNumber") {
                                nullable = true
                                defaultValue = null
                            }
                        } },
                ) {}
            }
        }
        compose.runOnIdle { nav.navigate("info/example") }
        compose.waitForIdle()
        compose.runOnIdle {
            val entry = nav.currentBackStackEntry!!
            val route = fillNavigationRoute(entry.destination.route!!) { name ->
                entry.arguments?.read { if (contains(name)) getString(name) else null }
            }
            assertEquals("info/example", route)
            replay.value = true
            history.recordPop(route, nav.popBackStack())
            replay.value = false
            assertEquals("home", nav.currentDestination?.route)
        }
        compose.waitForIdle()
        compose.runOnIdle {
            assertTrue(history.canGoForward)
            replay.value = true
            assertTrue(history.forward { nav.navigate(it); true })
            replay.value = false
            assertEquals(Screen.Info.route, nav.currentDestination?.route)
        }
        compose.waitForIdle()
        compose.runOnIdle {
            nav.navigate(Screen.Watch("example", 3, lang = "sub", offlineTitle = "Test 夜 + spaces").route)
        }
        compose.waitForIdle()
        compose.runOnIdle {
            val entry = nav.currentBackStackEntry!!
            val route = fillNavigationRoute(entry.destination.route!!) { name ->
                entry.arguments?.read { if (contains(name)) getString(name) else null }
            }
            replay.value = true
            history.recordPop(route, nav.popBackStack())
            replay.value = false
        }
        compose.waitForIdle()
        compose.runOnIdle {
            assertTrue(history.canGoForward)
            replay.value = true
            assertTrue(history.forward { nav.navigate(it); true })
            replay.value = false
            assertEquals("Test 夜 + spaces", nav.currentBackStackEntry?.arguments?.read { getString("offlineTitle") })
            assertEquals("3", nav.currentBackStackEntry?.arguments?.read { getString("episodeNumber") })
        }
    }

    @Test
    fun keyboardAndMouseFallbackRunsScreenBackHandlerBeforeNavigation() {
        lateinit var nav: NavHostController
        val dispatcher = AppBackDispatcher()
        val panelOpen = mutableStateOf(true)
        var panelDismissals = 0
        compose.setContent {
            nav = rememberNavController()
            CompositionLocalProvider(LocalAppBackDispatcher provides dispatcher) {
                com.r3ap3redit.anisurgex.platform.PlatformNavigationRoot {
                com.r3ap3redit.anisurgex.platform.PlatformNavigationInput { action ->
                    if (action == com.r3ap3redit.anisurgex.platform.DesktopMouseNav.Back && !dispatcher.dispatch()) {
                        nav.popBackStack()
                    }
                }
                NavHost(navController = nav, startDestination = "home") {
                    composable("home") {}
                    composable("detail") {
                        PlatformBackHandler(panelOpen.value) {
                            panelOpen.value = false
                            panelDismissals++
                        }
                    }
                }
                }
            }
        }
        compose.runOnIdle { nav.navigate("detail") }
        compose.waitForIdle()
        compose.runOnIdle {
            com.r3ap3redit.anisurgex.platform.DesktopInputBridge.requestNavigation(
                com.r3ap3redit.anisurgex.platform.DesktopMouseNav.Back,
            )
        }
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals(1, panelDismissals)
            assertEquals("detail", nav.currentDestination?.route)
            com.r3ap3redit.anisurgex.platform.DesktopInputBridge.requestNavigation(
                com.r3ap3redit.anisurgex.platform.DesktopMouseNav.Back,
            )
        }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals("home", nav.currentDestination?.route) }
    }

    @Test
    fun onlyResumedScreenBackHandlerRunsAndUpdatedCallbacksAreUsed() {
        lateinit var nav: NavHostController
        val dispatcher = AppBackDispatcher()
        val enabled = mutableStateOf(true)
        val callbackVersion = mutableStateOf(1)
        val calls = mutableListOf<String>()
        compose.setContent {
            nav = rememberNavController()
            CompositionLocalProvider(LocalAppBackDispatcher provides dispatcher) {
                NavHost(navController = nav, startDestination = "home") {
                    composable("home") {
                        PlatformBackHandler { calls.add("home") }
                    }
                    composable("detail") {
                        val version = callbackVersion.value
                        PlatformBackHandler(enabled.value) { calls.add("detail-$version") }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.runOnIdle { assertTrue(dispatcher.dispatch()) }
        compose.runOnIdle { nav.navigate("detail") }
        compose.waitForIdle()
        compose.runOnIdle { assertTrue(dispatcher.dispatch()) }
        compose.runOnIdle { callbackVersion.value = 2 }
        compose.waitForIdle()
        compose.runOnIdle { assertTrue(dispatcher.dispatch()) }
        compose.runOnIdle { enabled.value = false }
        compose.waitForIdle()
        compose.runOnIdle { assertFalse(dispatcher.dispatch()) }
        compose.runOnIdle { nav.popBackStack() }
        compose.waitForIdle()
        compose.runOnIdle {
            assertTrue(dispatcher.dispatch())
            assertEquals(listOf("home", "detail-1", "detail-2", "home"), calls)
        }
    }
}
