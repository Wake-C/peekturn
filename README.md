<p align="center">
  <img src="assets/images/icon.png" width="84" height="84" alt="Peekturn">
</p>

<h1 align="center">Peekturn</h1>

<p align="center">
  <strong>Android 英文 EPUB、网页文章与 YouTube 字幕阅读器，点词直接看语境释义与发音</strong>
</p>

<p align="center">
  中文 · <a href="README.en.md">English</a> · <a href="https://wake-c.github.io/zh/projects/peekturn/">项目主页</a>
</p>

<p align="center">
  <a href="https://github.com/Wake-C/peekturn/releases/latest"><img src="https://img.shields.io/badge/release-v2.10.3-0066DC?style=flat-square" alt="release v2.10.3"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square" alt="Android 8.0+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-Apache--2.0-555555?style=flat-square" alt="Apache-2.0 License"></a>
</p>

<p align="center">
  <a href="https://cdn.jsdelivr.net/gh/Wake-C/peekturn-media@91e0ecdd3cd6061f68372af72b52c8ba0aa5f5e6/v2.10.3/04-cat2-story/peekturn-cat2-promo-story.mp4">
    <img src="https://cdn.jsdelivr.net/gh/Wake-C/peekturn-media@91e0ecdd3cd6061f68372af72b52c8ba0aa5f5e6/v2.10.3/04-cat2-story/cover.jpg" width="600" alt="Peekturn 2.10.3 演示视频封面，展示 Cat 2 图标、《先知》阅读、紧凑查词弹窗、NASA 文章导入、看视频与读字幕双模式以及横屏时间轴">
  </a>
</p>

<p align="center">
  <sub>点击封面播放演示视频（44 秒，含音频）：<a href="https://cdn.jsdelivr.net/gh/Wake-C/peekturn-media@91e0ecdd3cd6061f68372af72b52c8ba0aa5f5e6/v2.10.3/04-cat2-story/peekturn-cat2-promo-story.mp4">MP4</a> · <a href="https://cdn.jsdelivr.net/gh/Wake-C/peekturn-media@91e0ecdd3cd6061f68372af72b52c8ba0aa5f5e6/v2.10.3/04-cat2-story/contact-sheet.jpg">12 幕分镜</a> · <a href="https://cdn.jsdelivr.net/gh/Wake-C/peekturn-media@91e0ecdd3cd6061f68372af72b52c8ba0aa5f5e6/v2.10.3/04-cat2-story/cover.jpg">静态封面</a></sub>
</p>

## 功能

- **EPUB 阅读**：内置《先知》，支持导入本地书籍、调节排版与 7 套主题，自动保存进度
- **点词查义**：在书页、文章或字幕里点选生词，查看当前语境释义、双语例句与发音
- **网页文章导入**：粘贴链接或从其他 App 分享，提取正文后按图书排版阅读与朗读
- **YouTube 字幕**：导入公开视频或合集，顶栏切换看视频与读字幕，后台自动继续播放音频
- **跨 App 悬浮查词**：把悬浮图标拖到其他 App 的单词上，本机 OCR 识别后直接显示释义
- **离线与朗读**：离线词典免配置，已下载音视频与字幕支持离线播放，可按句子朗读与调倍速

<p align="center">
  <img src="docs/screenshots/zh-library.jpg" width="240" alt="Peekturn 中文书架首页">
  <img src="docs/screenshots/zh-reader-lookup.jpg" width="240" alt="Peekturn EPUB 阅读器中文双语查词弹窗（beheld）">
  <img src="docs/screenshots/zh-video-lookup.jpg" width="240" alt="Peekturn 竖屏视频中文双语查词弹窗（exploration）">
</p>

## 开始使用

1. 从 [GitHub Releases](https://github.com/Wake-C/peekturn/releases/latest) 下载并安装 APK（支持 Android 8.0 及以上）。
2. 打开后可以直接读内置的纪伯伦《先知》，也可以导入本地 EPUB、网页文章或公开 YouTube 视频与合集链接。合集在视频列表里只占一行，点顶部「选集」切换剧集，下次打开会回到上次观看的那一集。
3. 需要 AI 语境解释时，在「设置」里填写自己的模型服务地址、模型名和 API Key。服务商可能按调用计费，解释结果也可能出错；不配置也能使用离线词典。

<details>
<summary><strong>跨 App 悬浮查词</strong></summary>

在设置里开启悬浮查词，或把「悬浮查词」添加到 Android 快捷设置。将悬浮图标拖到其他 App 的英文单词上并松手，Peekturn 会截取当前屏幕并在本机识别文字，随后在原页面上方显示释义。图标靠边收起后，先点一下展开，再拖动。

此功能需要悬浮窗权限，每次启动还需确认系统屏幕共享。可通过快捷设置、图标上的「停止」或通知结束共享。受系统保护的页面或禁止悬浮窗的 App 可能无法识别。

</details>

<details>
<summary><strong>网页文章导入</strong></summary>

支持 Substack、WordPress、Ghost 与静态博客的常见排版（含独立域名）。X、Anthropic、OpenAI 等站点使用通用文章提取。如果页面只显示付费预览，可先在导入浏览器里登录或打开你有权访问的全文，再执行导入。

</details>

<details>
<summary><strong>数据与隐私</strong></summary>

- 书籍、字幕、阅读与观看进度以及学习统计保存在本地设备，API Key 在设备上加密存储。
- AI 解释会把选中文本和少量上下文发送给你配置的服务商。在线发音与朗读会把待读文本发送给对应语音服务。
- 跨 App 悬浮查词默认关闭，只在松开图标时截图并在本机识别文字，截图与 OCR 结果不会写入解释缓存。
- 视频与字幕能否获取取决于来源。临时缓冲不是离线下载，请仅下载你有权保存的内容。字幕分组不会修正原字幕里的识别错误。

</details>

<details>
<summary><strong>从源码构建</strong></summary>

环境要求：JDK 17、Android SDK 35（`minSdk 26` / `targetSdk 35`）。

```sh
./gradlew :app:assembleDebug
```

本地签名打包与回归测试入口见 [agent-doc/essential/DELIVERY.md](agent-doc/essential/DELIVERY.md)。

</details>

## 说明与许可

演示视频素材：纪伯伦[《先知》](https://www.gutenberg.org/ebooks/58585)、NASA Space Place 的 [Why Is the Sky Blue?](https://spaceplace.nasa.gov/blue-sky/en/)，以及 NASA 公有领域月球车视频 *Tour of NASA Moon Rover South Pole Landing Site*。应用内展示的双语查词释义为本地演示服务响应，Chrome 悬浮查词使用本机 ML Kit OCR 实时识别。

[Apache-2.0](LICENSE) · [第三方声明](THIRD_PARTY_NOTICES.md) · [开发与交付](agent-doc/essential/DELIVERY.md)
