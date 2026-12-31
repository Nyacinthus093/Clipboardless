package com.example.clipboardless

data class TrackingConfig(
    val keywords: List<String>,
    val minRandomTokenLength: Int = DEFAULT_MIN_RANDOM_LENGTH,
    val detectTokens: Boolean = true,
    val regexRules: List<RegexRule> = listOf(RegexRule.symbolCode),
) {
    companion object {
        const val DEFAULT_MIN_RANDOM_LENGTH = 20
    }
}

object TrackingDetector {
    private val TOKEN = Regex("[A-Za-z0-9_-]+")

    fun clearReason(text: String, config: TrackingConfig): String? {
        val body = LinkCleaner.withoutLinks(text)
        if (body == text) return detect(text, config)
        // In shared text, URL rules only clean parameters. A separate token takes priority.
        return detectRandomToken(body, config)
    }

    /** 命中返回原因描述，干净返回 null */
    fun detect(text: String, config: TrackingConfig): String? {
        val keyword = config.keywords.firstOrNull { it.isNotEmpty() && text.contains(it, ignoreCase = true) }
        if (keyword != null) return "命中关键词「$keyword」"

        val rule = config.regexRules.firstOrNull { it.enabled && it.matches(text) }
        if (rule != null) return "命中" + rule.name
        return detectRandomToken(text, config)
    }

    private fun detectRandomToken(text: String, config: TrackingConfig): String? {
        if (!config.detectTokens) return null
        val token = TOKEN.findAll(text)
            .map { it.value }
            .firstOrNull { it.length >= config.minRandomTokenLength && looksRandom(it) }
        if (token != null) return "疑似随机令牌（${token.length} 位）"
        return null
    }

    private fun looksRandom(token: String): Boolean {
        var hasLetter = false
        var hasDigit = false
        for (c in token) {
            if (c in '0'..'9') hasDigit = true
            else if (c in 'a'..'z' || c in 'A'..'Z') hasLetter = true
        }
        return hasLetter && hasDigit && token.toSet().size >= 8
    }
}
