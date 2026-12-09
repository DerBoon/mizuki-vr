package com.r3ap3redit.anisurgex.navigation

import io.ktor.http.encodeURLParameter

/** Local tab history is separate from NavController's screen back stack. */
internal class NavigationHistory<T>(initial: T, private val limit: Int = 50) {
    var current: T = initial
        private set
    private val previous = mutableListOf<T>()
    private val next = mutableListOf<T>()

    val canGoBack: Boolean get() = previous.isNotEmpty()
    val canGoForward: Boolean get() = next.isNotEmpty()

    fun visit(value: T): Boolean {
        if (current == value) return false
        previous.add(current)
        if (previous.size > limit) previous.removeAt(0)
        current = value
        next.clear()
        return true
    }

    fun back(): T? {
        val value = previous.removeLastOrNull() ?: return null
        next.add(current)
        current = value
        return value
    }

    fun forward(): T? {
        val value = next.removeLastOrNull() ?: return null
        previous.add(current)
        current = value
        return value
    }

    fun clearForward() = next.clear()
}

internal class NavigationForwardStack<T>(private val limit: Int = 50) {
    private val entries = mutableListOf<T>()

    val canGoForward: Boolean get() = entries.isNotEmpty()

    fun recordPop(entry: T?, didPop: Boolean) {
        if (!didPop || entry == null) return
        entries.add(entry)
        if (entries.size > limit) entries.removeAt(0)
    }

    fun forward(navigate: (T) -> Boolean): Boolean {
        val entry = entries.lastOrNull() ?: return false
        if (!navigate(entry)) return false
        entries.removeAt(entries.lastIndex)
        return true
    }

    fun clear() = entries.clear()
}

private val routePlaceholder = Regex("\\{([^{}]+)\\}")

/** Optional query parameters may be absent; path arguments must be present. */
internal fun fillNavigationRoute(pattern: String, argument: (String) -> String?): String? {
    fun fill(part: String, optional: Boolean): String? {
        var missing = false
        val filled = routePlaceholder.replace(part) { match ->
            val value = argument(match.groupValues[1])
            if (value == null || (!optional && value.isEmpty())) {
                missing = true
                ""
            } else {
                value.encodeURLParameter()
            }
        }
        return filled.takeUnless { missing }
    }

    val path = fill(pattern.substringBefore('?'), optional = false) ?: return null
    val query = pattern.substringAfter('?', "")
        .split('&')
        .filter { it.isNotEmpty() }
        .mapNotNull { fill(it, optional = true) }
    return if (query.isEmpty()) path else "$path?${query.joinToString("&")}"
}
