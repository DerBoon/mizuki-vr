package com.r3ap3redit.anisurgex.data.services

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AiChatWebSearchTest {
    @Test
    fun parsesCurrentDuckDuckGoResultShape() {
        val html = """
            <div class="result results_links results_links_deep web-result">
              <a rel="nofollow" class="result__a" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fexample.com%2Flatest&amp;rut=x">Latest &amp; greatest</a>
              <a class="result__snippet"><b>Fresh</b> news&#x27; today</a>
            </div>
            <div class="result results_links web-result">
              <a class="result__a" href="https://example.org/direct">Direct result</a>
            </div>
        """.trimIndent()

        val parsed = parseWebSearchResults(html)

        assertEquals(2, parsed.lines().count { it.startsWith("- ") })
        assertTrue("Latest & greatest" in parsed)
        assertTrue("Fresh news' today" in parsed)
        assertTrue("https://example.com/latest" in parsed)
    }
}
