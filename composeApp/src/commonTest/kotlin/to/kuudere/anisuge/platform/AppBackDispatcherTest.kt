package com.r3ap3redit.anisurgex.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppBackDispatcherTest {
    @Test
    fun screenHandlerPrecedesRootAndDisposalRestoresRoot() {
        val dispatcher = AppBackDispatcher()
        val calls = mutableListOf<String>()
        dispatcher.register({ true }) { calls.add("root") }
        val removeScreen = dispatcher.register({ true }) { calls.add("screen") }
        assertTrue(dispatcher.dispatch())
        assertEquals(listOf("screen"), calls)
        removeScreen()
        removeScreen()
        assertTrue(dispatcher.dispatch())
        assertEquals(listOf("screen", "root"), calls)
    }

    @Test
    fun readsEnabledStateAtDispatchTime() {
        val dispatcher = AppBackDispatcher()
        var enabled = false
        var called = 0
        dispatcher.register({ enabled }) { called++ }
        assertFalse(dispatcher.dispatch())
        enabled = true
        assertTrue(dispatcher.dispatch())
        assertEquals(1, called)
        enabled = false
        assertFalse(dispatcher.dispatch())
    }

    @Test
    fun handlerMayUnregisterItself() {
        val dispatcher = AppBackDispatcher()
        var unregister: () -> Unit = {}
        unregister = dispatcher.register({ true }) { unregister() }
        assertTrue(dispatcher.dispatch())
        assertFalse(dispatcher.dispatch())
    }
}
