package com.example.clipboardless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TrackingDetectorTest {
    private val config = TrackingConfig(keywords = listOf("utm_", "spm=", "track_id="))
    private val token = "xK9mP2qR7vT4wZ8nB3cF6hJ1"

    @Test fun symbolCodesAreDetectedByDefaultWithoutKeywords() {
        val defaults = TrackingConfig(keywords = emptyList())
        for (code in listOf("3.s:/¥^XaoxFuzs00^", "1:/^WEBAPP0088^4", " 3.s:/￥^XaoxFuzs00^\n")) {
            assertEquals("命中特殊符号口令", TrackingDetector.clearReason(code, defaults))
            assertNotNull(TrackingDetector.clearReason(code, defaults.copy(detectTokens = false)))
            assertNull(TrackingDetector.clearReason(code, defaults.copy(regexRules = emptyList())))
        }
    }

    @Test fun customRulesAreIndependentAndUseTheEditorMatcher() {
        val id = RegexRule("编号", """ID-\d{6}""")
        val custom = config.copy(detectTokens = false, regexRules = listOf(RegexRule.symbolCode.copy(enabled = false), id))
        assertNull(TrackingDetector.clearReason("1:/^WEBAPP0088^4", custom))
        assertEquals("命中编号", TrackingDetector.clearReason(" ID-123456 ", custom))
        assertNull(TrackingDetector.clearReason("备注 ID-123456", custom))
        assertNull(TrackingDetector.clearReason("ID-123456", custom.copy(regexRules = listOf(id.copy(pattern = "ABC")))))
        val any = RegexRule("所有", ".*")
        val link = "ID-123456 https://example.com"
        assertEquals(false, any.matches(link))
        assertNull(TrackingDetector.clearReason(link, custom.copy(regexRules = listOf(any))))
    }

    @Test fun invalidPatternsAreRejectedAndSkipped() {
        for (pattern in listOf("", "  ", "[", "(abc", "*")) {
            val invalid = RegexRule("错误", pattern)
            assertNotNull(invalid.error())
            assertNull(TrackingDetector.clearReason("abc", config.copy(regexRules = listOf(invalid))))
        }
        assertNull(RegexRule.symbolCode.error())
    }

    @Test fun symbolCodeMustMatchTheWholeClipboard() {
        val code = "1:/^WEBAPP0088^4"
        for (text in listOf("备注 $code", "$code\n正文", "$code https://a.cn", "1:/^AB123^4", "1:/^WEBAPP0088")) {
            assertNull(text, TrackingDetector.clearReason(text, config))
        }
    }

    @Test fun bilibiliShareTokenTriggersDeletion() {
        val share = "2233 （$token） [https://m.bilibili.com](https://m.bilibili.com)"
        assertNotNull(TrackingDetector.clearReason(share, config))
        assertNull(TrackingDetector.clearReason(share, config.copy(detectTokens = false)))
    }

    @Test fun tokenBetweenLinksOverridesParameterCleanup() {
        assertNotNull(TrackingDetector.clearReason("https://a.cn?spm=1\n$token https://b.cn", config))
    }

    @Test fun tokensInsideUrlsNeverTriggerDeletion() {
        assertNull(TrackingDetector.clearReason("分享 https://a.cn/$token?spm=$token https://b.cn#$token", config))
    }

    @Test fun ordinaryTextStillUsesKeywords() {
        assertNotNull(TrackingDetector.clearReason("分享 spm=1", config))
    }

    @Test
    fun keyword_match_is_case_insensitive() {
        assertNotNull(TrackingDetector.detect("https://example.com/a?UTM_Source=x", config))
    }

    @Test
    fun plain_chinese_text_is_clean() {
        assertNull(TrackingDetector.detect("明天下午三点开会，记得带材料", config))
    }

    @Test
    fun long_random_token_is_flagged() {
        assertNotNull(TrackingDetector.detect("复制这条信息 xK9mP2qR7vT4wZ8nB3cF6hJ1 打开App", config))
    }

    @Test
    fun uuid_is_flagged() {
        assertNotNull(TrackingDetector.detect("550e8400-e29b-41d4-a716-446655440000", config))
    }

    @Test
    fun long_english_word_without_digits_is_clean() {
        assertNull(TrackingDetector.detect("internationalization", config))
    }

    @Test
    fun repetitive_alphanumeric_is_clean() {
        assertNull(TrackingDetector.detect("aaaa1111aaaa1111aaaa1111", config))
    }

    @Test
    fun short_token_is_clean() {
        assertNull(TrackingDetector.detect("订单号 SF1234567890123", config))
    }

    @Test
    fun long_digits_only_is_clean() {
        assertNull(TrackingDetector.detect("6222021234567890123", config))
    }

    @Test
    fun empty_keyword_list_still_detects_random_token() {
        val noKeywords = TrackingConfig(keywords = emptyList())
        assertNotNull(TrackingDetector.detect("xK9mP2qR7vT4wZ8nB3cF6hJ1", noKeywords))
        assertNull(TrackingDetector.detect("普通的一段文字", noKeywords))
    }
}
