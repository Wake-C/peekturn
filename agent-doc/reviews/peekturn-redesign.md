# Peekturn redesign 与修复报告

PR #2 · 对照基线 `6b8848ac3ad8bdb18e48dcdebc40b5e1aa8186f7` · 验证源码：`f9622db533dd1f87eb5bd63714890d81af19bb55`

本次改动改善横屏字幕的可读性与完整性，并整理书架、视频库、阅读和模型配置入口。竖屏保留原布局；横屏显示页与源文字、时间、查询身份分开管理。

## Before / After

| 范围 | Before：基线行为 | After：当前实现 |
| --- | --- | --- |
| 横屏字幕 | 长句排成四行，末行部分裁切；基线 fixture 中可见区域止于 620 px，FIT 画面底边为 720 px。 | 按实际字体与宽度测量，每页最多两行，字幕区域底部与 FIT 画面底边对齐，额外底部间距为 0；播放时接续分页，暂停可左右滑动。显示控制栏不移动或重排字幕。 |
| 竖屏字幕 | 根据画面空间置于画面下方或覆盖画面，支持换行与滚动。 | 保留这条渲染路径、位置及滚动行为，不应用横屏两行限制。 |
| 时间、词与 lookup | 以完整 cue 作为显示、选词和跳转单位。 | 新增分页仍保留完整源文、cue ID、原时间锚点和字符 offsets；点击、长按跨页词片段映射回完整原词，seek/replay 使用源时间。 |
| 书架搜索 | 搜索栏随列表滚动，搜索与书架共用列表位置。 | 搜索栏固定；结果数量、清空和无结果恢复可见；搜索与书架分别保留滚动位置，主动打开搜索才请求键盘。 |
| 视频搜索与继续 | 缺少搜索，同一条目在“继续”和列表中重复出现。 | 可按标题、频道及播放列表成员搜索；继续入口去重并保留下载、删除等操作，按阅读/观看及完成状态显示正确文案。 |
| 播放入口与设置 | 观看/阅读切换与仅音频分散，多项设置直接铺开。 | 三种模式统一入口；字幕、画质、下载和缓存先显示当前值，再展开细项。 |
| 排版、朗读、导入 | 排版缺少文字预览；倍速循环切换；导入状态与按钮同排。 | 应用前预览当前选项，取消不保存；倍速明确列出 0.75–2×，主要触控目标至少 48 dp；窄屏/大字导入状态与恢复按钮分行，工作中显示进度并禁用重复提交。 |
| 自定义模型 | 所有字段平铺。 | 首层展示 API key 和服务摘要；高级设置保留配置名称、自定义 Base URL、任意模型 ID/alias 与温度。必填项不全时自动展开；名称不代替请求中的模型 ID。 |

实现依据：[字幕与播放器](../../app/src/main/java/app/peekturn/reader/video/VideoScreen.kt)、[书架](../../app/src/main/java/app/peekturn/reader/ui/LibraryScreen.kt)、[视频库](../../app/src/main/java/app/peekturn/reader/video/VideoLibraryScreen.kt)、[排版预览](../../app/src/main/java/app/peekturn/reader/reader/ReaderSheets.kt)、[模型表单](../../app/src/main/java/app/peekturn/reader/ui/SettingsScreen.kt)。预览是原生文字示例，EPUB 的最终排版仍由 Readium 决定。

## 字幕边界与修复

**源字幕合并边界与阅读分句规则保持原有逻辑。** Short/Standard 只控制观看片段的预算：短段为 16 词、90 字符、6 秒，标准为 24 词、140 字符、8 秒；它们不是句数上限。片段依赖已有时间锚点，不可分的源块可以超过预算，再由实际测量分页，避免删词或制造新 seek 时间。[分段与预算](../../app/src/main/java/app/peekturn/reader/video/CaptionWatchSegments.kt)

Arena 发现的 P1 是重叠 cue 已切换显示所有权，旧 cue 的后续页却仍排在其较长源时长内。修复以“原结束时间与下一条较晚起点的较小值”约束展示时钟，并把窗口外的文本和锚点留在最后一个可达片段。P2 暂停切换 cue 后滑动失效，则通过让手势与当前 cue/片段/页状态使用一致身份修复。[回归用例](../../app/src/test/java/app/peekturn/reader/video/LandscapeCaptionOwnershipRegressionTest.kt)

代价是重叠字幕可能翻页更快，最后片段可能超预算。窗口外锚点保留为源数据；窗口内优先跟随真实锚点，极短区间不保证每页自动停留。当前观看片段的完整文字仍可在暂停时翻页查看；其他片段随播放位置切换。

## 原图证据

字幕图为**真实 Android 模拟器中的生产组件 fixture**：测试提供播放位置，不含真实视频、音频或网络播放。Before 使用基线存档；After 的源码与采集信息见下方记录，历史 After 不计入本次结果。

| 横屏 Before：存档基线 fixture | 横屏 After：当前模拟器 fixture |
| --- | --- |
| ![横屏基线：长句裁切](./peekturn-redesign-assets/landscape-before.png) | ![当前横屏：实测两行](./peekturn-redesign-assets/landscape-after.png) |

| 竖屏 Before：存档基线 fixture | 竖屏 After：当前模拟器 fixture |
| --- | --- |
| ![竖屏基线布局](./peekturn-redesign-assets/portrait-before.png) | ![当前竖屏布局](./peekturn-redesign-assets/portrait-after.png) |

| 模型 Before：存档实际 App 页面 | 模型 After：当前实际 App 页面 |
| --- | --- |
| ![基线模型字段](./peekturn-redesign-assets/model-before.png) | ![保存重启后展开并滚动到自定义字段](./peekturn-redesign-assets/model-advanced-after.png) |

模型 After 为保存并重启 App 后重新展开的高级设置。主层的摘要与 API key 布局见[收起状态截图](./peekturn-redesign-assets/model-primary-after.png)。

长句最后一页，包含原来裁切掉的结尾：

![当前横屏长句后页](./peekturn-redesign-assets/landscape-tail-after.png)

相同的 800 × 360 dp 横屏 viewport 中，原始长 cue 形成 **2 页、每页 2 行**；带源时间锚点的同一段文本形成 **4 页、每页 1 行**。六张图的字幕 line-box 底边和 FIT 画面底边均为 **720 px，额外布局间距 0 px**；最后亮色字形距边缘 1 px，是字体自身的像素留白。两组都覆盖全部 **200 个非空白字符**，补回原有空白后精确重建 247 字符输入，无省略号或裁切。竖屏 **1 / 2 / 4 行**均与基线逐像素一致，PNG 文件字节也相同。

## 验证与剩余范围

三名 agent 独立进行同提供方 Arena review；其他模型提供方不可用，未做跨厂商验证。已完成的原生 Compose/Robolectric 回归先复现 **3 项失败**，修复后相关 **22 项通过，0 失败、0 错误、0 跳过**；其中滑动用例派发真实触摸事件。Python/UI lint **30 项通过**，规则同时覆盖横屏与竖屏字幕入口。

| 当前源码验证 | 结果 |
| --- | --- |
| 旧底部间距、遗漏内部锚点的定向反例 | 旧 48 dp 空隙触发 1 项 native 布局失败；省略内部锚点触发 2 项 native 时序失败。还原正式代码后全套通过。 |
| 全套 `testDebugUnitTest` | 881 项：876 通过、5 项条件跳过、0 失败、0 错误。跳过项为 opt-in 在线视频/缓存验证与字幕评估导出，不计入通过。 |
| Android instrumentation | 12 项字幕回归全部通过；另有竖屏、原始长 cue、带源锚点长句、全局原生触摸 4 个组件采集场景通过。全局触摸验证暂停翻页后点词的原始字符范围。 |
| Android lint 与 APK 构建 | `lintDebug`、`assembleDebug`、`assembleDebugAndroidTest` 全部成功；APK SHA-256 见验证记录。 |
| 实际模型表单 | 新增 `GatewayQA`，填写 `https://gateway.example/v1` 与 `vendor/DeepSeek:R1`，保存并停止/重启 App 后重开高级设置，三个字段及大小写、路径均完整保留。无 API key，未发真实服务请求。 |
| GitHub CI | 验证源码 `f9622db` 的 [Debug APK 工作流](https://github.com/Wake-C/peekturn/actions/runs/46534554549) 成功，包含 JVM、Android lint 与 APK 构建。 |

验证摘要与截图来源：[完整验证记录](./peekturn-redesign-verification.json)、[设备回归日志](./peekturn-redesign-assets/device-regressions.log)、[截图与采集源码](./peekturn-redesign-assets/capture-evidence.md)。初次设备运行在启动阶段触发 ANR；完成 DEX 预校验、处理系统提示并固定采集方向后，用同一 APK 和原有断言重跑。首次失败与被系统窗口遮挡的截图不计入通过结果。

仍保留两项 P2：矮横屏窗口配合 2× 系统字体时，播放控件可能重叠；lookup 打开时旋转或重排，页面及高亮可能偏离所选词，源查询身份仍正确。模型测试覆盖字段编辑、保存重开和受控请求边界；截图不证明第三方模型服务可用，也不构成真实媒体播放、网络导入或朗读的全流程验收。
