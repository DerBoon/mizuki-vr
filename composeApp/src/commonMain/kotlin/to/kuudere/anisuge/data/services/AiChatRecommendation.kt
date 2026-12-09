package com.r3ap3redit.anisurgex.data.services

import com.r3ap3redit.anisurgex.data.models.AiChatAnimeCard

internal fun explicitRecommendationTitle(reply: String): String? {
    val lead = reply.lineSequence().firstOrNull { it.isNotBlank() }
        ?.trim()?.trimStart('#', ' ')?.replace("**", "")?.trim() ?: return null
    val title = Regex("^(?:Next up|Recommendation|My pick):\\s*(.+)$", RegexOption.IGNORE_CASE)
        .find(lead)?.groupValues?.get(1)?.trim()?.trimEnd { !it.isLetterOrDigit() }?.trim()
    return title?.takeIf { it.isNotBlank() }
}

internal fun selectReplyAnimeCard(reply: String, cards: List<AiChatAnimeCard>): AiChatAnimeCard? {
    val title = explicitRecommendationTitle(reply)
    if (title != null) {
        val normalizedTitle = title.filter(Char::isLetterOrDigit).lowercase()
        return cards.firstOrNull { it.title.filter(Char::isLetterOrDigit).lowercase() == normalizedTitle }
    }

    val lead = reply.lineSequence().firstOrNull { it.isNotBlank() }?.lowercase().orEmpty()
    return cards.firstOrNull { it.title.isNotBlank() && lead.contains(it.title.lowercase()) }
}
