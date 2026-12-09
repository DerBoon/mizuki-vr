package com.r3ap3redit.anisurgex.screens.aichat

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AiChatMarkdownTest {
    @Test
    fun parsesEscapedAnisurgeMarkdownLinkAsAction() {
        val segment = parseInline("[Witch Hat Atelier]\\(anisurge://info/21827)").single()

        assertEquals("Witch Hat Atelier", segment.text)
        assertEquals("anisurge://info/21827", segment.linkUrl)
        assertTrue(isAiChatActionLink(segment.linkUrl))
    }
}
