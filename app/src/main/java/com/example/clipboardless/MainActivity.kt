package com.example.clipboardless

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.example.clipboardless.ui.theme.ClipboardlessTheme

data class ScanStatus(val title: String, val detail: String, val checked: Boolean = false)

class MainActivity : ComponentActivity() {
    private lateinit var settings: SettingsStore
    private var status by mutableStateOf(ScanStatus("正在检测", "等待剪贴板访问权限"))
    private var counts by mutableStateOf(0 to 0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        settings = SettingsStore(this)
        setContent {
            ClipboardlessTheme {
                HomeScreen(status, counts, settings, ::scanClipboard)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) scanClipboard()
    }

    private var scanJob: Job? = null

    private fun scanClipboard() {
        scanJob?.cancel()
        scanJob = lifecycleScope.launch {
            val clipboard = getSystemService(ClipboardManager::class.java)
            status = try {
                process(clipboard)
            } catch (_: SecurityException) {
                ScanStatus("无法访问剪贴板", "请返回应用后重试")
            }
            counts = settings.today to settings.total
        }
    }

    private suspend fun process(clipboard: ClipboardManager): ScanStatus {
        val empty = ScanStatus("剪贴板为空", "当前没有需要处理的内容")
        val clip = clipboard.primaryClip ?: return empty
        val skipped = ScanStatus("已跳过检测", "仅处理单条纯文本，其他格式保持原样")
        if (clip.itemCount != 1) return skipped
        val item = clip.getItemAt(0)
        if (item.uri != null || item.intent != null || item.htmlText != null ||
            clip.description.isStyledText) return skipped
        val text = item.text?.toString() ?: return skipped
        if (text.isBlank()) return empty
        val rules = settings.keywords
        val changed = ScanStatus("剪贴板已变化", "请重新检测最新内容")
        val config = TrackingConfig(rules, detectTokens = settings.detectTokens, regexRules = settings.regexRules)
        val reason = withContext(Dispatchers.Default) { TrackingDetector.clearReason(text, config) }
        if (!hasWindowFocus() || config.regexRules != settings.regexRules ||
            rules != settings.keywords || config.detectTokens != settings.detectTokens) {
            return ScanStatus("检测已中止", "请重新检测最新内容")
        }
        if (reason != null) {
            if (clipboard.primaryClipDescription?.timestamp != clip.description.timestamp) return changed
            clipboard.clearPrimaryClip()
            settings.recordCleanup()
            return ScanStatus("已清空剪贴板", reason, true)
        }
        val result = LinkCleaner.clean(text, rules)
        if (result != null) {
            if (!settings.cleanLinks) return ScanStatus("链接已保留", "智能链接净化已关闭")
            if (result.removed == 0) return ScanStatus("链接已保留", "未移除任何查询参数", true)
            val replacement = ClipData.newPlainText("Clipboardless", result.text)
            clip.description.extras?.let { replacement.description.extras = it }
            if (clipboard.primaryClipDescription?.timestamp != clip.description.timestamp) return changed
            clipboard.setPrimaryClip(replacement)
            settings.recordCleanup()
            return ScanStatus("链接已净化", "已移除 ${result.removed} 个追踪参数，可直接粘贴", true)
        }
        return ScanStatus("未发现追踪内容", "已按当前规则检测普通文本", true)
    }
}

