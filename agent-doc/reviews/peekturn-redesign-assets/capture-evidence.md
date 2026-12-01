# 字幕截图证据

## 范围与来源

截图使用 Android 15 AOSP x86_64 模拟器中的生产 `FullscreenCaptions` 组件。背景为黑色，播放位置由测试输入；这些图不代表真实视频、音频或网络播放。PNG 均为原始 `UiAutomation.takeScreenshot` 输出，没有重绘、拼接或裁剪。

| 项目 | 标识 |
| --- | --- |
| Before 源码 | `6b8848ac3ad8bdb18e48dcdebc40b5e1aa8186f7`，取自存档采集 |
| 当前验证源码 | `f9622db533dd1f87eb5bd63714890d81af19bb55` |
| 当前 `app/src/main` tree | `011f2e301294989481085dad2742e81fcdb74f7a` |
| 当前采集程序 SHA-256 | `e2d5bb1c609e55b96b45552a62ce4bd9e99a459f4b953e6071d97976e88cd82f` |
| 横屏 / 竖屏 viewport | 800 × 360 dp / 360 × 800 dp |
| 密度与系统字号 | 320 dpi，font scale 1 |

[完整原图与逐图元数据 ZIP](./caption-evidence.zip) 内的 `before/` 为存档基线，`after/` 为当前 APK 的 portrait、raw、source 和 interaction 四个场景。[独立比较结果](./caption-metadata/independent-comparison.json) 包含逐文件 hash、像素差异、source ranges、可见性和底边计算。源码和 fixture 标识由调用参数传入；本地 fixture 文件 hash 另行计算核对，APK hash 见[验证记录](../peekturn-redesign-verification.json)。

## 观察结果

| 检查 | 结果 |
| --- | --- |
| 原始长 cue | 2 页，每页 2 行；全部 200 个非空白字符可见。 |
| 带四个源锚点的同一长句 | 4 页，每页 1 行，按 0 / 6000 / 12000 / 18000 ms 的源起点切换。 |
| 字幕区域底边 | 六张横屏图的 line-box bottom = FIT bottom = 720 px；额外布局间距为 0 px。 |
| 字形底边 | RGB 每通道至少 160 的最后字形像素 bottom exclusive 为 719 px，保留 1 px 字体像素留白。 |
| 文字完整性 | 两组均可补回原有空白，精确重建 247 字符输入。基线各有 21 个非空白字符没有完整可见覆盖。 |
| 竖屏 1 / 2 / 4 行 | 每组差异像素 0；PNG 字节和 SHA-256 相同。 |
| 屏幕触摸 | 全局注入滑动后页面改变；显示 controls 输入不改变文字及边界；点词 `markdown` 返回源范围 `[147,155)`。 |

九张 portrait/raw/source 原图的元数据记录了 27 条 frame-commit fence：单窗口、有焦点、连续三帧相同。保留的是最终 PNG，未单独保存中间三帧；字形像素数量已用最终 PNG 独立重算。Before/After 的 locale 和 safe insets 元数据不同，已完整保留；英文字体、字号、密度和 viewport 相同，竖屏像素比较仍完全一致。

## 采集程序与环境

[RevisionCaptionFixtureTest.kt](./RevisionCaptionFixtureTest.kt) 是独立采集源码，不加入常规 Android 测试发现路径，因为它需要明确的来源标识和 viewport 参数。复现时将它临时放入 `app/src/androidTest/java/app/peekturn/reader/fixture/`，构建并安装 app 与 Android test APK，然后执行 `app.peekturn.reader.fixture.RevisionCaptionFixtureTest`。传入 `fixtureVariant=after`、`fixtureLabel`、`fixtureRevision`、`fixtureHash`、`fixtureViewport` 和 `fixtureScenes`；后两者对应 portrait/portrait 或 landscape/raw、source、interaction。

各场景使用固定显示方向：`wm fixed-to-user-rotation enabled`，随后 `wm user-rotation lock 0`（竖屏）或 `lock 1`（横屏）。输出存于 App 私有 `files/caption-revision-fixtures/<label>/`，可用 `run-as` 导出。结束后恢复方向设置。

当前环境没有硬件虚拟化。初次启动在 Readium 初始化期间触发 ANR；对已安装包执行 DEX 预校验后，正常冷启动为 13,939 ms。请求的编译过滤器是 `speed`，实际日志为 `verify`，不声称完成了 full AOT。随后 12 项设备回归全部通过。

采集前处理了实际出现的 Launcher/System UI ANR 弹窗，并临时设置 `immersive_mode_confirmations=confirmed`，避免首次全屏说明遮住组件；这种测试环境设置也用于 [AOSP CTS](https://android.googlesource.com/platform/cts.git/+/0c55e5e18e604b0b890dc73e2d63a0cd6f2b1159/tests/inputmethod/util/src/android/view/inputmethod/cts/util/DisableImmersiveModeConfirmationRule.java)。设置随后恢复。未更改 APK、渲染逻辑、断言或系统 ANR 超时。被遮挡或方向错误的采集失败得到保留和记录，不计为有效 Before/After。
