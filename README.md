# Clipboardless

Clipboardless 是一款适用于 Android 14 及以上版本的剪贴板清理工具。它能去掉分享链接中的追踪参数，也能按自定义规则清空含有推广或追踪意图、看似乱码的文本。检测在本机完成，无需联网。

## 使用方法

1. 复制一条纯文本或包含 HTTP(S) 链接的分享文案。
2. 打开 Clipboardless，应用会自动检测。停留在首页时也可以点击「立即检测」。
3. 查看首页的处理结果。若显示「链接已净化」，直接粘贴即可。

例如，开启「智能链接净化」并使用默认规则时，应用会移除下面的 `utm_source` 和 `spm`，保留商品编号、页面锚点和周围的文字。

```text
处理前  看看这个 https://example.com/item?id=42&utm_source=chat&spm=abc#reviews
处理后  看看这个 https://example.com/item?id=42#reviews
```

> **注意**：命中清空规则时，应用会清空整条剪贴板内容。随机令牌检测可能误判订单号等长字符串，复制重要内容前可在首页关闭该选项。

## 检测规则

应用仅处理单条纯文本。进入首页的「追踪规则」可编辑关键词，也可新增、测试和启用正则表达式。规则测试不会修改剪贴板。

| 内容 | 处理方式 |
| --- | --- |
| HTTP(S) 链接 | 开启净化时，按参数名忽略大小写匹配。以 `_` 结尾的规则按前缀匹配，如 `utm_`。其他规则按完整参数名匹配，如 `spm=` 只匹配 `spm`。 |
| 不含链接的文本 | 包含任一关键词，或去掉首尾空白后全文匹配已启用的正则表达式，就会清空剪贴板。 |
| 链接以外的疑似随机令牌 | 开启检测时，若发现至少 20 位、同时含字母和数字且有至少 8 种不同字符的令牌，会优先清空整条内容，即使其中也有链接。 |

## 本地构建

项目使用 Kotlin、Jetpack Compose 和 Material 3。准备 JDK 17 和 Android SDK Platform 36，用 Android Studio 打开项目根目录并同步 Gradle，或在已配置 SDK 路径的 PowerShell 中运行以下命令。

```powershell
# 运行本地单元测试
.\gradlew.bat :app:testDebugUnitTest

# 构建调试版 APK
.\gradlew.bat :app:assembleDebug
```

调试包输出到 `app/build/outputs/apk/debug/app-debug.apk`。调试构建无需发布签名密钥。
