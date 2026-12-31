package com.example.clipboardless

import org.junit.Assert.*
import org.junit.Test

class LinkCleanerTest {
    private val rules = listOf("utm_", "spm=", "fbclid=", "custom")
    private fun clean(input: String) = LinkCleaner.clean(input, rules)

    @Test fun retainsEncodingDuplicatesAndFragment() {
        val input = "https://a.cn/x?UTM_Source=x&id=a+b&spm=1&id=%2f%20&spm=2#utm_test=ok"
        val expected = "https://a.cn/x?id=a+b&id=%2f%20#utm_test=ok"
        assertEquals(Cleanup(expected, 3), clean(input))
        assertEquals(Cleanup(expected, 0), clean(expected))
    }

    @Test fun multipleLinksAndPunctuation() {
        assertEquals(Cleanup("看（http://a.cn），还有 HTTPS://b.cn/#top。", 3),
            clean("看（http://a.cn?utm_source=wx），还有 HTTPS://b.cn/?custom&FBCLID=#top。"))
    }

    @Test fun onlyMatchesNames() {
        val text = "https://a.cn/utm_x?myspm=1&v=spm=x&ref=utm_x#?spm=y"
        assertEquals(Cleanup(text, 0), clean(text))
    }

    @Test fun encodedAndMalformedKeys() {
        assertEquals(Cleanup("https://a.cn?%zz=1", 1), clean("https://a.cn?%zz=1&%75tm_medium=a"))
    }

    @Test fun longIdSurvives() {
        val url = "https://a.cn?id=550e8400-e29b-41d4-a716-446655440000"
        assertEquals(Cleanup(url, 0), clean(url))
    }

    @Test fun ordinaryTextUsesExistingDetector() {
        assertNull(clean("复制口令 spm=123"))
        val config = TrackingConfig(rules, detectTokens = false)
        assertNull(TrackingDetector.detect("550e8400-e29b-41d4-a716-446655440000", config))
        assertNotNull(TrackingDetector.detect("复制口令 spm=123", config))
    }

    @Test fun preservesAdjacentProse() {
        val text = "打开https://a.cn?spm=123查看详情"
        assertEquals(Cleanup(text, 0), clean(text))
    }

    @Test fun ambiguousNestedUrlIsPreserved() {
        val url = "https://a.cn?next=https://b.cn?id=42&spm=ok"
        assertEquals(Cleanup(url, 0), clean(url))
    }
}
