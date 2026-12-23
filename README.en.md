<p align="center">
  <img src="assets/images/icon.png" width="84" height="84" alt="Peekturn">
</p>

<h1 align="center">Peekturn</h1>

<p align="center">
  <strong>Android reader for English EPUBs, web articles, and YouTube captions with in-context lookup and pronunciation</strong>
</p>

<p align="center">
  <a href="README.md">中文</a> · English · <a href="https://wake-c.github.io/projects/peekturn/">Website</a>
</p>

<p align="center">
  <a href="https://github.com/Wake-C/peekturn/releases/latest"><img src="https://img.shields.io/badge/release-v2.10.3-0066DC?style=flat-square" alt="release v2.10.3"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square" alt="Android 8.0+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-Apache--2.0-555555?style=flat-square" alt="Apache-2.0 License"></a>
</p>

<p align="center">
  <a href="https://cdn.jsdelivr.net/gh/Wake-C/peekturn-media@91e0ecdd3cd6061f68372af72b52c8ba0aa5f5e6/v2.10.3/04-cat2-story/peekturn-cat2-promo-story.mp4">
    <img src="https://cdn.jsdelivr.net/gh/Wake-C/peekturn-media@91e0ecdd3cd6061f68372af72b52c8ba0aa5f5e6/v2.10.3/04-cat2-story/cover.jpg" width="600" alt="Peekturn 2.10.3 demo video cover showing the Cat 2 icon, The Prophet reader, compact word lookup, NASA article import, Watch and Read modes, and landscape timeline">
  </a>
</p>

<p align="center">
  <sub>Click the cover to watch the 44-second demo with audio: <a href="https://cdn.jsdelivr.net/gh/Wake-C/peekturn-media@91e0ecdd3cd6061f68372af72b52c8ba0aa5f5e6/v2.10.3/04-cat2-story/peekturn-cat2-promo-story.mp4">MP4</a> · <a href="https://cdn.jsdelivr.net/gh/Wake-C/peekturn-media@91e0ecdd3cd6061f68372af72b52c8ba0aa5f5e6/v2.10.3/04-cat2-story/contact-sheet.jpg">12-scene sheet</a> · <a href="https://cdn.jsdelivr.net/gh/Wake-C/peekturn-media@91e0ecdd3cd6061f68372af72b52c8ba0aa5f5e6/v2.10.3/04-cat2-story/cover.jpg">Cover</a></sub>
</p>

## Features

- **EPUB reading**: Includes *The Prophet*, imports local EPUBs, saves position, offers 7 themes
- **Tap-to-explain**: Tap any word in books, articles, or captions for context meaning, examples, pronunciation
- **Web article import**: Paste or share a link to read the article with book typography
- **YouTube captions**: Import videos or playlists, switch Watch and Read modes, background audio continues automatically
- **Floating lookup**: Drag the floating icon onto words in other apps for on-device OCR lookup
- **Offline and narration**: Built-in offline dictionary, sentence-level narration, and offline playback for saved media

<p align="center">
  <img src="docs/screenshots/en-library.jpg" width="240" alt="Peekturn English Library screen">
  <img src="docs/screenshots/en-video-lookup.jpg" width="240" alt="Peekturn English portrait video lookup popup (exploration)">
  <img src="docs/screenshots/en-video-dark.jpg" width="240" alt="Peekturn English Focus Dark video lookup popup (exploration)">
</p>

<p align="center">
  <img src="docs/screenshots/en-video-landscape.jpg" width="728" alt="Peekturn landscape fullscreen video player with bottom timeline and two-line captions">
</p>

## Quick Start

1. Download and install the APK from [GitHub Releases](https://github.com/Wake-C/peekturn/releases/latest) (Android 8.0 or later).
2. Open the included *The Prophet* by Kahlil Gibran, or import an EPUB, web article, or public YouTube video/playlist link. Each playlist occupies one row in Video; tap Episodes in the player to switch, and reopening returns to your last episode.
3. Add your own endpoint, model name, and API key in Settings when you want AI context explanations. Providers may charge per request and responses can be inaccurate; the offline dictionary works without setup.

<details>
<summary><strong>Cross-app floating lookup</strong></summary>

Enable floating lookup in Settings or add Lookup to Android Quick Settings. Drag the floating icon onto an English word in another app and release. Peekturn captures the screen, runs on-device OCR, and displays the lookup over the page. When the icon is docked at the edge, tap once to expand before dragging.

Overlay permission is required, and Android prompts for screen-sharing confirmation each time you start. Stop from Quick Settings, the icon's Stop control, or the notification. Protected screens or apps that block overlays may not be readable.

</details>

<details>
<summary><strong>Web article import</strong></summary>

Common Substack, WordPress, Ghost, and static blog layouts are supported, including custom domains. X, Anthropic, OpenAI, and other sites use the general article extractor. If a page shows only a paid preview, sign in or open the full article you can access inside the import browser before importing.

</details>

<details>
<summary><strong>Data and privacy</strong></summary>

- Books, captions, reading and viewing positions, and learning statistics stay on your device. API keys are encrypted on the device.
- AI explanations send the selected text and a short surrounding context to your configured provider. Online pronunciation and narration send text to the selected speech service.
- Cross-app lookup is off by default. It captures the screen only when you release the icon and runs OCR on the device; screenshots and recognized text are not saved to the explanation cache.
- Video and caption availability depends on the source. Temporary buffering is not an offline download; save only content you have permission to download. Subtitle grouping does not correct source transcription errors.

</details>

<details>
<summary><strong>Build from source</strong></summary>

Requirements: JDK 17 and Android SDK 35 (`minSdk 26`, `targetSdk 35`).

```sh
./gradlew :app:assembleDebug
```

See [agent-doc/essential/DELIVERY.md](agent-doc/essential/DELIVERY.md) for local signed packaging and targeted test commands.

</details>

## Credits and License

Demo video content: [The Prophet](https://www.gutenberg.org/ebooks/58585) by Kahlil Gibran, [Why Is the Sky Blue?](https://spaceplace.nasa.gov/blue-sky/en/) from NASA Space Place, and NASA's public-domain video *Tour of NASA Moon Rover South Pole Landing Site*. In-app lookup explanations in the demo come from a local mock endpoint; Chrome floating lookup runs live on-device ML Kit OCR.

[Apache-2.0](LICENSE) · [Third-party notices](THIRD_PARTY_NOTICES.md) · [Development and delivery](agent-doc/essential/DELIVERY.md)
