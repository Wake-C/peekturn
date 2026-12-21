# Peekturn

Peekturn is an Android reading and video language-learning domain where people stay inside original English books, articles, and videos while looking up unfamiliar words in context.

## Language

### Content & Library

**Book**:
One imported EPUB publication in the local library, kept in its original language without translation or text reconstruction.
_Avoid_: Translated book, reconstructed text, document

**Video**:
A saved public YouTube video entry with a viewing position, distinct from a local video file or an EPUB.
_Avoid_: Video file, clip, downloaded video

**Playlist**:
An ordered collection of public YouTube videos represented as one shelf entry that resumes at a specific episode.
_Avoid_: Folder, video group, series

**Last-read book**:
The book most recently opened successfully for reading, not merely a tapped or highlighted shelf item.
_Avoid_: Selected book, highlighted card

**Media download**:
An explicitly saved offline audio or video copy of a video entry, distinct from the saved video entry itself and from saved subtitles.
_Avoid_: Cache, cached stream, saved video

### Reading & Video Presentation

**Reading position**:
A durable location within a book that remains valid across screen sizes and layout changes.
_Avoid_: Page, page number

**Chapter page position**:
The currently visible page and total pages for the current chapter under the current layout, not a durable location or fixed whole-book page count.
_Avoid_: Reading position, book page count

**Watch mode**:
The video presentation showing the video picture alongside synchronized subtitles.
_Avoid_: Video-only mode, full player

**Read mode**:
The video presentation showing the synchronized transcript as a reading surface with audio playback.
_Avoid_: Audio-only mode, transcript view

**Original subtitles**:
The video's source caption text and timing as provided before sentence grouping.
_Avoid_: Raw transcript, merged captions

**Playback group**:
The displayed subtitle unit used for replay and previous/next navigation, anchored to a distinct source timestamp (marked approximate when word timing is unavailable). It may combine several complete sentences that share one anchor while keeping original words, punctuation, and order unchanged.
_Avoid_: Subtitle line, sentence, rewritten caption

### Selection & Lookup

**Selection**:
The exact word or phrase chosen in a rendered book page, video subtitle, or external app screen.
_Avoid_: Highlight, bookmark

**Selection session**:
A selection together with its subsequent range adjustments, ending when the selection is cleared.
_Avoid_: Individual word tap, separate lookup per adjustment

**Context window**:
Available text immediately before and after a selection; it is not guaranteed to be a complete sentence or paragraph.
_Avoid_: Full sentence, surrounding paragraph

**Explanation**:
AI-generated help interpreting a selection within its context window, distinct from chapter translation or an offline dictionary entry.
_Avoid_: Translation, dictionary entry

**Dictionary lookup**:
An explicit offline lexical lookup by exact normalized term; it does not interpret the current sentence.
_Avoid_: Contextual explanation, online lookup

**Quick Explain**:
Opening an explanation directly from a new selection without an extra Explain action.
_Avoid_: Auto-translate, instant dictionary

**Floating Lookup**:
Cross-app lookup triggered over another app, recognizing on-device text and displaying the lookup without leaving that app.
_Avoid_: System overlay, screen capture

### Pronunciation & Speech

**Pronunciation**:
Audible reading of a selected term, phrase, or example; written IPA is phonetic notation, not pronunciation audio.
_Avoid_: IPA, phonetic spelling

**Word audio**:
Pronunciation audio played for a single word, requested from an online dictionary service and falling back to online speech when unavailable; it is not app-owned, not guaranteed to be a human recording, and distinct from sentence audio, system speech, and written IPA.
_Avoid_: Sentence audio, human recording, system TTS

**Sentence audio**:
Synthesized pronunciation audio played for a phrase, example, or continuous narration from the selected online speech service; it is not app-owned and distinct from word audio and system speech.
_Avoid_: Word audio, verified recording, system TTS

**System speech**:
Synthesized reading of text produced by the device's configured speech engine.
_Avoid_: Online speech, word audio

**Preferred accent**:
The reader's desired English pronunciation variety; it does not guarantee the accent of every available voice or audio source.
_Avoid_: Guaranteed accent, voice accent

### Learning Activity

**Reading time**:
Measured active foreground duration spent reading a book; it is not vocabulary mastery or estimated time remaining.
_Avoid_: Mastery, time remaining

**Learning time**:
Measured active duration across book reading, video viewing or listening, and reading lookup results; it is not video progress or playback-speed-adjusted time.
_Avoid_: Watch progress, playback duration

### Model & App Configuration

**Model configuration**:
The settings (endpoint, credentials, model identifier, and sampling parameters) used to request contextual explanations from a model provider.
_Avoid_: Profile, preset

**Model profile**:
A named, saved model configuration.
_Avoid_: Provider preset, raw configuration

**Active profile**:
The model profile currently selected for new explanation requests.
_Avoid_: Default preset, fallback model

**Temperature**:
Sampling randomness for explanation generation, not response speed or reasoning mode.
_Avoid_: Speed, reasoning mode

**Interface language**:
The language of the app's own controls and messages (English or Simplified Chinese); book text, chapter titles, dictionary data, and IPA keep their original language.
_Avoid_: Content language, translation language
