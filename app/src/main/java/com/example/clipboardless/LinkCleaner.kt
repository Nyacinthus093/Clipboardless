package com.example.clipboardless

import java.net.URLDecoder

data class Cleanup(val text: String, val removed: Int)

object LinkCleaner {
    private val link = Regex("""https?://[^\s<>"“”‘’，。！？；、【】（）《》]+""", RegexOption.IGNORE_CASE)

    // Keep the boundary so tokens on either side cannot merge.
    fun withoutLinks(text: String): String = link.replace(text, " ")

    // null means ordinary text.
    fun clean(text: String, rules: List<String>): Cleanup? {
        var found = false
        var removed = 0
        val output = link.replace(text) { match ->
            found = true
            val raw = match.value
            val url = raw.trimEnd('.', ',', '!', ';', ')', ']', '}', '\'')
            val end = url.indexOf('#').let { if (it < 0) url.length else it }
            val start = url.indexOf('?')
            if (start !in 0 until end) return@replace raw
            val query = url.substring(start + 1, end)
            // An unescaped nested URL makes ownership of subsequent parameters ambiguous.
            if (query.contains("://")) return@replace raw
            val parts = query.split('&')
            val kept = parts.filterIndexed { index, part ->
                // A trailing Chinese sentence can run directly into the final value.
                if (index == parts.lastIndex && end == url.length &&
                    part.substringAfter('=', "").any { it in '一'..'鿿' }) return@filterIndexed true
                val key = try {
                    URLDecoder.decode(part.substringBefore('='), "UTF-8")
                } catch (_: IllegalArgumentException) {
                    return@filterIndexed true
                }
                rules.none { rule ->
                    when {
                        rule.isBlank() -> false
                        rule.endsWith('_') -> key.startsWith(rule, ignoreCase = true)
                        else -> key.equals(rule.removeSuffix("="), ignoreCase = true)
                    }
                }
            }
            if (kept.size == parts.size) return@replace raw
            removed += parts.size - kept.size
            val remaining = if (kept.all { it.isEmpty() }) "" else kept.joinToString("&", "?")
            url.substring(0, start) + remaining + raw.substring(end)
        }
        return if (found) Cleanup(output, removed) else null
    }
}
