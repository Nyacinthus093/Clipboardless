package com.example.clipboardless

import java.util.regex.PatternSyntaxException

data class RegexRule(val name: String, val pattern: String, val enabled: Boolean = true) {
    private val compiled by lazy {
        try {
            Result.success(Regex(pattern))
        } catch (e: PatternSyntaxException) {
            Result.failure(e)
        } catch (e: StackOverflowError) {
            Result.failure(e)
        }
    }

    fun error(): String? {
        if (pattern.isBlank()) return "请输入正则表达式"
        return when (val e = compiled.exceptionOrNull()) {
            null -> null
            is PatternSyntaxException -> {
                val position = if (e.index >= 0) "（位置 " + (e.index + 1) + "）" else ""
                "语法错误$position：" + e.description
            }
            else -> "表达式过于复杂"
        }
    }

    fun matches(text: String): Boolean {
        if (text.isBlank() || pattern.isBlank() || LinkCleaner.withoutLinks(text) != text) return false
        return try {
            compiled.getOrNull()?.matches(text.trim()) == true
        } catch (_: StackOverflowError) {
            false
        } catch (_: RuntimeException) {
            false
        }
    }

    companion object {
        val symbolCode = RegexRule("特殊符号口令", """^\d+(?:\.[a-zA-Z])?:/[¥￥]?\^[A-Za-z0-9]{6,32}\^\d*$""")
    }
}
