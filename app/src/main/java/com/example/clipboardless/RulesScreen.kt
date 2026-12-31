package com.example.clipboardless

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun RulesScreen(
    modifier: Modifier, keywords: List<String>, rules: List<RegexRule>,
    onKeywords: (List<String>) -> Unit, onRegex: (List<RegexRule>) -> Unit, onBack: () -> Unit
) {
    var index by rememberSaveable { mutableStateOf<Int?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Int?>(null) }
    var editingKeywords by rememberSaveable { mutableStateOf(false) }
    val selected = index
    val close = {
        when {
            selected != null -> index = null
            editingKeywords -> editingKeywords = false
            deleting != null -> deleting = null
            else -> onBack()
        }
    }
    BackHandler { close() }
    if (selected != null) {
        RegexEditor(modifier, rules.getOrNull(selected), close) { rule ->
            val updated = rules.toMutableList()
            if (selected == rules.size) updated.add(rule) else updated[selected] = rule
            onRegex(updated)
            index = null
        }
        return
    }
    if (editingKeywords) {
        var draft by rememberSaveable { mutableStateOf(keywords.joinToString("\n")) }
        Column(modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            RuleHeader("关键词规则", "取消", close)
            Text("每行一条，忽略大小写。链接中按参数名匹配，spm= 匹配 spm，utm_ 匹配以 utm_ 开头的参数。")
            Text("普通文本包含任一关键词时，清空剪贴板。", color = MaterialTheme.colorScheme.error)
            OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth(),
                label = { Text("关键词") }, minLines = 8, maxLines = 14)
            Button({
                onKeywords(draft.lines().map(String::trim).filter(String::isNotEmpty).distinctBy { it.lowercase() })
                editingKeywords = false
            }, Modifier.fillMaxWidth()) { Text("保存关键词") }
        }
        return
    }
    Column(modifier.verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RuleHeader("追踪规则", "返回", close)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("关键词规则 · " + keywords.size + " 条", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton({ editingKeywords = true; deleting = null }) { Text("编辑关键词") }
        }
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("正则表达式规则", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            FilledTonalButton({ index = rules.size; deleting = null }) { Text("新增规则") }
        }
        Text("普通文本全文匹配任一已启用的正则时，清空剪贴板。忽略首尾空白，跳过含 HTTP(S) 链接的文本。",
            style = MaterialTheme.typography.bodyMedium)
        if (rules.isEmpty()) Text("暂无正则规则")
        rules.forEachIndexed { i, rule ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(rule.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Switch(rule.enabled, { enabled ->
                            onRegex(rules.toMutableList().apply { set(i, rule.copy(enabled = enabled)) })
                        })
                    }
                    Text(rule.pattern, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (deleting == i) {
                            TextButton({ deleting = null }) { Text("取消") }
                            TextButton({
                                deleting = null
                                onRegex(rules.filterIndexed { j, _ -> j != i })
                            }) { Text("确认删除", color = MaterialTheme.colorScheme.error) }
                        } else {
                            TextButton({ deleting = i }) { Text("删除", color = MaterialTheme.colorScheme.error) }
                            TextButton({ index = i; deleting = null }) { Text("编辑与测试") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleHeader(title: String, action: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        TextButton(onClick) { Text(action) }
    }
}

@Composable
private fun RegexEditor(modifier: Modifier, initial: RegexRule?, cancel: () -> Unit, save: (RegexRule) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var pattern by rememberSaveable { mutableStateOf(initial?.pattern.orEmpty()) }
    var enabled by rememberSaveable { mutableStateOf(initial?.enabled ?: true) }
    var sample by remember { mutableStateOf("") }
    val rule = remember(pattern) { RegexRule("", pattern) }
    val error = rule.error()
    Column(modifier.verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RuleHeader(if (initial == null) "新增正则规则" else "编辑正则规则", "取消", cancel)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("规则名称") })
        OutlinedTextField(pattern, { pattern = it }, Modifier.fillMaxWidth(), minLines = 2,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            label = { Text("正则表达式") }, isError = pattern.isNotEmpty() && error != null,
            supportingText = { Text(if (pattern.isEmpty()) "例如 ^ID-\\d{6}$" else error ?: "语法正确") })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("启用规则", Modifier.weight(1f))
            Switch(enabled, { enabled = it })
        }
        HorizontalDivider()
        Text("匹配测试", style = MaterialTheme.typography.titleMedium)
        Text("忽略首尾空白后全文匹配，跳过含 HTTP(S) 链接的文本。测试不修改剪贴板。",
            style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(sample, { sample = it }, Modifier.fillMaxWidth(), minLines = 2,
            label = { Text("输入测试文本") })
        key(pattern, sample) {
            val scope = rememberCoroutineScope()
            var result by remember { mutableStateOf("") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton({
                    val input = sample
                    result = "测试中…"
                    scope.launch {
                        val matches = withContext(Dispatchers.Default) { rule.matches(input) }
                        result = if (matches) "匹配成功" else "未匹配"
                    }
                }, enabled = error == null && sample.isNotBlank() && result != "测试中…") { Text("测试匹配") }
                Text(result, Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.primary)
            }
        }
        Button({ save(RegexRule(name.trim(), pattern, enabled)) }, Modifier.fillMaxWidth(),
            enabled = name.isNotBlank() && error == null) { Text("保存规则") }
    }
}
