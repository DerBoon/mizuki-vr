package com.r3ap3redit.anisurgex.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavigationHistoryTest {
    @Test
    fun repeatedBackVisitsPreviousTabsThenStopsAtHome() {
        val history = NavigationHistory("Home")
        history.visit("Search")
        history.visit("Calendar")
        assertEquals("Search", history.back())
        assertEquals("Home", history.back())
        assertNull(history.back())
        assertEquals("Search", history.forward())
        assertEquals("Calendar", history.forward())
        assertNull(history.forward())
    }

    @Test
    fun reselectDoesNotAddAHistoryEntry() {
        val history = NavigationHistory("Home")
        assertFalse(history.visit("Home"))
        history.visit("Search")
        assertFalse(history.visit("Search"))
        assertEquals("Home", history.back())
        assertNull(history.back())
    }

    @Test
    fun freshNavigationClearsForwardHistory() {
        val history = NavigationHistory("Home")
        history.visit("Search")
        history.visit("Calendar")
        history.back()
        history.visit("Settings")
        assertFalse(history.canGoForward)
        assertNull(history.forward())
    }

    @Test
    fun failedPopAndFailedForwardPreserveTheRightHistory() {
        val forward = NavigationForwardStack<String>()
        forward.recordPop("info/example", didPop = false)
        assertFalse(forward.canGoForward)
        forward.recordPop(null, didPop = true)
        assertFalse(forward.canGoForward)
        forward.recordPop("info/example", didPop = true)
        assertFalse(forward.forward { false })
        assertTrue(forward.canGoForward)
        assertTrue(forward.forward { it == "info/example" })
        assertFalse(forward.canGoForward)
    }

    @Test
    fun boundsHistoryAndClearsSensitiveRoutes() {
        val forward = NavigationForwardStack<String>(limit = 2)
        listOf("one", "two", "three").forEach { forward.recordPop(it, true) }
        val routes = mutableListOf<String>()
        while (forward.forward { routes.add(it) }) { /* Drain bounded forward history. */ }
        assertEquals(listOf("three", "two"), routes)
        forward.recordPop("profile", true)
        forward.clear()
        assertFalse(forward.canGoForward)
    }

    @Test
    fun fillsOptionalArgumentsWithoutRequiringEveryQueryParameter() {
        val args = mapOf("animeId" to "example", "episodeNumber" to "4", "lang" to "sub")
        assertEquals("watch/example/4?lang=sub", fillNavigationRoute(Screen.Watch.route, args::get))
        assertEquals("home", fillNavigationRoute(Screen.Home.route) { null })
        assertEquals("home?tab=Settings", fillNavigationRoute(Screen.Home.route) {
            if (it == "tab") "Settings" else null
        })
        assertNull(fillNavigationRoute(Screen.Info.route) { null })
    }

    @Test
    fun pathAndQueryValuesAreUtf8EncodedExactlyOnce() {
        val args = mapOf("animeId" to "夜 #1", "episodeNumber" to "2", "offlinePath" to "/tmp/My Subs/a+1%20.mkv")
        assertEquals(
            "watch/%E5%A4%9C%20%231/2?offlinePath=%2Ftmp%2FMy%20Subs%2Fa%2B1%2520.mkv",
            fillNavigationRoute(Screen.Watch.route, args::get),
        )
        assertEquals("info/a%2Fb", fillNavigationRoute(Screen.Info.route) { "a/b" })
    }
}
