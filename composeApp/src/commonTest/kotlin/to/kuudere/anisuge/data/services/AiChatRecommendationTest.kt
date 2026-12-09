package com.r3ap3redit.anisurgex.data.services

import com.r3ap3redit.anisurgex.data.models.AiChatAnimeCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AiChatRecommendationTest {
    private val previous = AiChatAnimeCard(animeId = "151202", title = "Call of the Night")
    private val next = AiChatAnimeCard(animeId = "185407", title = "Smoking Behind the Supermarket with You")

    @Test
    fun recommendationDoesNotReusePreviousAnimeCard() {
        val reply = "**Next up: Smoking Behind the Supermarket with You 🚬**\nA change of pace after Call of the Night."
        assertEquals("Smoking Behind the Supermarket with You", explicitRecommendationTitle(reply))
        assertNull(selectReplyAnimeCard(reply, listOf(previous)))
        assertEquals(next, selectReplyAnimeCard(reply, listOf(previous, next)))
    }

    @Test
    fun matchingLookupCanSupplyCardForAnUnsearchedRecommendation() {
        val reply = "Next up: **Smoking Behind the Supermarket with You** 🚬\nIt's on your planning list."
        assertEquals(next, selectReplyAnimeCard(reply, listOf(next)))
    }

    @Test
    fun unrelatedSearchResultsAreNotAttachedToAnswers() {
        assertNull(selectReplyAnimeCard("I can suggest another if you tell me your mood.", listOf(previous)))
        assertEquals(previous, selectReplyAnimeCard("**Call of the Night** is a vampire romance.", listOf(previous)))
    }
}
