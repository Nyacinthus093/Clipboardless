package com.example.clipboardless

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(status: ScanStatus, counts: Pair<Int, Int>, settings: SettingsStore, scan: () -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var rules by remember { mutableStateOf(settings.keywords) }
    var regexRules by remember { mutableStateOf(settings.regexRules) }
    var links by remember { mutableStateOf(settings.cleanLinks) }
    var tokens by remember { mutableStateOf(settings.detectTokens) }
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Scaffold { inset ->
        val body = Modifier.padding(inset).imePadding().fillMaxSize()
            .wrapContentWidth().widthIn(max = 560.dp).fillMaxWidth()
        if (editing) {
            RulesScreen(body, rules, regexRules,
                onKeywords = { settings.keywords = it; rules = it },
                onRegex = { settings.regexRules = it; regexRules = it },
                onBack = { editing = false })
            return@Scaffold
        }
        Column(body.verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Clipboardless", Modifier.fillMaxWidth(), style = type.titleLarge, fontWeight = FontWeight.Bold)
            Surface(shape = RoundedCornerShape(28.dp), color = colors.primaryContainer) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(64.dp)) {
                        val u = size.width / 24f
                        val shield = Path().apply {
                            moveTo(12*u, u)
                            lineTo(21*u, 5*u)
                            cubicTo(21*u, 15*u, 20*u, 18*u, 12*u, 23*u)
                            cubicTo(4*u, 18*u, 3*u, 15*u, 3*u, 5*u)
                            close()
                        }
                        drawPath(shield, colors.primary)
                        val mark = Path().apply {
                            if (status.checked) {
                                moveTo(8*u, 12*u)
                                lineTo(11*u, 15*u)
                                lineTo(16*u, 9*u)
                            } else {
                                moveTo(8*u, 12*u)
                                lineTo(16*u, 12*u)
                            }
                        }
                        drawPath(mark, colors.onPrimary, style = Stroke(2*u, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(status.title, style = type.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(status.detail, Modifier.padding(top = 6.dp), style = type.bodyMedium, textAlign = TextAlign.Center)
                    Button(onClick = scan, modifier = Modifier.padding(top = 20.dp).fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("立即检测")
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 4.dp)) {
                listOf("今日处理" to counts.first, "累计处理" to counts.second).forEachIndexed { index, (label, count) ->
                    if (index == 1) VerticalDivider()
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(count.toString(), style = type.headlineMedium, color = colors.primary, fontWeight = FontWeight.Bold)
                        Text(label, style = type.labelLarge, color = colors.onSurfaceVariant)
                    }
                }
            }
            Surface(shape = RoundedCornerShape(22.dp), color = colors.surfaceContainer) {
                Column {
                    ListItem(headlineContent = { Text("智能链接净化") },
                        supportingContent = { Text("仅移除 HTTP(S) 链接中的追踪参数") },
                        trailingContent = { Switch(links, { links = it; settings.cleanLinks = it }) },
                        colors = ListItemDefaults.colors(containerColor = colors.surfaceContainer))
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    ListItem(headlineContent = { Text("随机令牌检测") },
                        supportingContent = { Text("链接外含疑似长令牌时清空剪贴板") },
                        trailingContent = { Switch(tokens, { tokens = it; settings.detectTokens = it }) },
                        colors = ListItemDefaults.colors(containerColor = colors.surfaceContainer))
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    ListItem(headlineContent = { Text("追踪规则") },
                        supportingContent = { Text("关键词 ${rules.size} 条 · 正则已启用 ${regexRules.count { it.enabled }}/${regexRules.size}") },
                        trailingContent = { Text("管理  ›", color = colors.primary, style = type.titleMedium) },
                        modifier = Modifier.clickable { editing = true },
                        colors = ListItemDefaults.colors(containerColor = colors.surfaceContainer))
                }
            }
            Text("进入应用时自动检测 · 仅在本机处理", style = type.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}
