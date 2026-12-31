package com.example.clipboardless

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var regexRules: List<RegexRule>
        get() {
            val data = JSONArray(prefs.getString(KEY_REGEX, "[]")!!)
            return List(data.length()) { i ->
                val item = data.getJSONObject(i)
                RegexRule(item.getString("name"), item.getString("pattern"), item.getBoolean("enabled"))
            }
        }
        set(value) {
            val data = JSONArray()
            value.forEach { rule ->
                data.put(JSONObject().put("name", rule.name).put("pattern", rule.pattern).put("enabled", rule.enabled))
            }
            prefs.edit().putString(KEY_REGEX, data.toString()).apply()
        }

    init {
        // Migrate the former shared switch once. A saved empty list is intentional.
        if (!prefs.contains(KEY_REGEX)) regexRules = listOf(RegexRule.symbolCode.copy(enabled = detectTokens))
    }

    var keywords: List<String>
        get() = prefs.getString(KEY_KEYWORDS, null)
            ?.split('\n')
            ?.map(String::trim)
            ?.filter(String::isNotEmpty)
            ?: DEFAULT_KEYWORDS
        set(value) {
            prefs.edit().putString(KEY_KEYWORDS, value.joinToString("\n")).apply()
        }

    var cleanLinks: Boolean
        get() = prefs.getBoolean("cleanLinks", true)
        set(value) { prefs.edit().putBoolean("cleanLinks", value).apply() }

    var detectTokens: Boolean
        get() = prefs.getBoolean("detectTokens", true)
        set(value) { prefs.edit().putBoolean("detectTokens", value).apply() }

    val today: Int
        get() = if (prefs.getString("day", null) == LocalDate.now().toString())
            prefs.getInt("today", 0) else 0
    val total: Int get() = prefs.getInt("total", 0)

    fun recordCleanup() {
        prefs.edit().putString("day", LocalDate.now().toString())
            .putInt("today", today + 1).putInt("total", total + 1).apply()
    }

    companion object {
        private const val KEY_KEYWORDS = "tracking_keywords"
        private const val KEY_REGEX = "regex_rules"
        private val DEFAULT_KEYWORDS = listOf(
            "utm_",
            "spm=",
            "fbclid=",
            "gclid=",
            "msclkid=",
            "tt_from=",
            "share_source=",
            "share_token=",
            "track_id=",
        )
    }
}
