package app.peekturn.reader.fixture

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.peekturn.reader.model.FullscreenCaptionSize
import app.peekturn.reader.ui.PeekturnTheme
import app.peekturn.reader.video.CaptionCue
import app.peekturn.reader.video.CaptionDocument
import app.peekturn.reader.video.FullscreenCaptions
import app.peekturn.reader.video.VideoPlaybackState
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * TEMPORARY CAPTURE HARNESS: never include in the product patch.
 *
 * Calls the real FullscreenCaptions through the common baseline/current API. The black background
 * is not a video frame. Position is an explicit fixture input; no player, network, decoder, audio,
 * source-video playback, word timestamps, app lifecycle, or E2E journey is claimed.
 *
 * Pair the exact same source bytes on 6b8848ac and current. The operator sets physical orientation
 * before instrumentation. A manual Compose clock, committed native draw, and three identical full
 * display screenshots establish each capture. No source pagination helper is imported or copied.
 */
@RunWith(AndroidJUnit4::class)
class RevisionCaptionFixtureTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val arguments = InstrumentationRegistry.getArguments()
    private val viewport = arguments.getString("fixtureViewport") ?: "portrait"
    private val variant = arguments.getString("fixtureVariant") ?: "before"
    private val label = arguments.getString("fixtureLabel") ?: "unlabelled"
    private val revision = arguments.getString("fixtureRevision") ?: "unrecorded"
    private val fixtureHash = arguments.getString("fixtureHash") ?: "unrecorded"
    private val scenes = (arguments.getString("fixtureScenes")
        ?: if (viewport == "portrait") "portrait" else "raw,source")
        .split(',').map { it.trim() }.toSet()
    private val expectedWidthDp get() = if (viewport == "portrait") 360 else 800
    private val expectedHeightDp get() = if (viewport == "portrait") 800 else 360
    private val expectedDensityDpi = (arguments.getString("fixtureDensityDpi") ?: "320").toInt()
    private var state by mutableStateOf<VideoPlaybackState?>(null)
    private var instance by mutableStateOf(0)
    private var frameSize = IntSize.Zero
    private var frameBounds = Rect.Zero
    private var density = 0f
    private var fontScale = 0f
    private var safeInsets = JSONObject()
    private var activeScene = "setup"
    private val lookupEvents = mutableListOf<JSONObject>()
    private val textMatcher = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)

    @Test fun captureCaptionRevision() {
        require(viewport in setOf("portrait", "landscape"))
        require(variant in setOf("before", "after"))
        require(label.matches(Regex("[A-Za-z0-9_-]+")))
        require(fixtureHash.matches(Regex("[a-f0-9]{64}"))) { "Pass the shared fixture source SHA-256." }
        require(scenes.isNotEmpty() && scenes.all { it in setOf("portrait", "raw", "source", "interaction") })
        require(if (viewport == "portrait") scenes == setOf("portrait") else "portrait" !in scenes)
        assertEquals("Source-cue pieces must preserve the exact user-supplied wording.", LONG_TEXT, SOURCE_TEXTS.joinToString(" "))
        instrumentation.setInTouchMode(true)
        instrumentation.runOnMainSync {
            val window = compose.activity.window
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowInsetsControllerCompat(window, window.decorView).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        compose.setContent {
            val currentDensity = LocalDensity.current
            density = currentDensity.density
            fontScale = currentDensity.fontScale
            val insets = WindowInsets.safeDrawing
            safeInsets = JSONObject().put("top", insets.getTop(currentDensity))
                .put("bottom", insets.getBottom(currentDensity))
                .put("left", insets.getLeft(currentDensity, LayoutDirection.Ltr))
                .put("right", insets.getRight(currentDensity, LayoutDirection.Ltr))
            PeekturnTheme {
                Box(Modifier.fillMaxSize().background(Color.Black)
                    .onSizeChanged { frameSize = it }
                    .onGloballyPositioned { frameBounds = it.boundsInWindow() }) {
                    state?.let { input ->
                        key(instance) {
                            FullscreenCaptions(input, FullscreenCaptionSize.MEDIUM) { cueId, word ->
                                lookupEvents += JSONObject().put("cueId", cueId)
                                    .put("startUtf16", word.start).put("endUtf16Exclusive", word.end)
                                    .put("term", word.term).put("positionMs", input.positionMs)
                            }
                        }
                    }
                }
            }
        }
        verifyViewport()
        compose.mainClock.autoAdvance = false
        try {
            if ("portrait" in scenes) capturePortrait()
            if ("raw" in scenes) captureTimeline("raw", sourceCues = false)
            if ("source" in scenes) captureTimeline("source", sourceCues = true)
            if ("interaction" in scenes) captureInteractions()
        } catch (failure: Throwable) {
            saveUnverifiedDiagnostic(failure)
            throw failure
        } finally {
            instrumentation.runOnMainSync { state = null }
            compose.mainClock.advanceTimeBy(64)
            compose.mainClock.autoAdvance = true
        }
    }

    private fun capturePortrait() {
        activeScene = "portrait"
        val records = JSONArray()
        listOf("A word.", "A word.\nAnother word.",
            "A word.\nAnother word.\nA third line.\nThe last line.").forEach { text ->
            val lines = text.count { it == '\n' } + 1
            setState(VideoPlaybackState(positionMs = 500, aspectRatio = 16f / 9f,
                captions = document(listOf(CaptionCue(1, 0, 5_000, text)))), fresh = true)
            val snapshot = readCaption(text)
            assertEquals("Portrait keeps explicit original line breaks.", lines, snapshot.layout.lineCount)
            assertTrue("Portrait lines must remain visible.", snapshot.allLinesVisible)
            val stem = "captions-$lines-line"
            saveSnapshot(stem, snapshot, JSONObject().put("explicitSourceLineCount", lines)
                .put("positionMs", 500).put("sourceText", text)
                .put("comparison", "Compare paired PNG and geometry with original before_fenced portrait captures."))
            records.put(JSONObject().put("stem", stem).put("explicitSourceLineCount", lines)
                .put("layout", snapshot.json))
        }
        writeJson("summary", baseMetadata().put("captures", records))
    }

    private fun timelineState(sourceCues: Boolean, position: Long = 0, playing: Boolean = true): VideoPlaybackState {
        val merged = CaptionCue(1, 0, DURATION_MS, LONG_TEXT)
        val source = if (sourceCues) SOURCE_TEXTS.mapIndexed { index, text ->
            CaptionCue(index + 1, index * SOURCE_DURATION_MS, (index + 1) * SOURCE_DURATION_MS, text)
        } else listOf(merged)
        return VideoPlaybackState(positionMs = position, durationMs = DURATION_MS,
            aspectRatio = 16f / 9f, isPlaying = playing, toolsVisible = false,
            captions = document(source), mergedCues = if (sourceCues) listOf(merged) else null)
    }

    private fun captureTimeline(name: String, sourceCues: Boolean) {
        activeScene = name
        setState(timelineState(sourceCues), fresh = true)
        val source = checkNotNull(state).captions!!.cues
        val intervals = if (sourceCues) SOURCE_TEXTS.mapIndexed { i, text ->
            val start = SOURCE_TEXTS.take(i).sumOf { it.length + 1 }
            SourceInterval(i + 1, i * SOURCE_DURATION_MS, (i + 1) * SOURCE_DURATION_MS, start, start + text.length)
        } else listOf(SourceInterval(1, 0, DURATION_MS, 0, LONG_TEXT.length))
        val observations = JSONArray()
        val captures = linkedMapOf<String, Pair<String, CaptionSnapshot>>()
        val seenPositions = mutableSetOf<Long>()
        val deadline = SystemClock.uptimeMillis() + 120_000L
        fun observe(position: Long, reason: String) {
            if (!seenPositions.add(position)) return
            check(SystemClock.uptimeMillis() < deadline) { "Timeline capture exceeded its fixed 120s limit." }
            setState(checkNotNull(state).copy(positionMs = position))
            val snapshot = readCaption(LONG_TEXT)
            enforceAfterLayout(snapshot)
            val unique = snapshot.visibleText + "|" + snapshot.visibleRanges.joinToString { "${it.first}:${it.second}" }
            val existing = captures[unique]
            val stem = existing?.first ?: "page-${(captures.size + 1).toString().padStart(2, '0')}"
            val activeSource = intervals.last { it.startMs <= position }
            val details = JSONObject().put("positionMs", position).put("positionFraction", position.toDouble() / DURATION_MS)
                .put("reason", reason).put("activeSourceCueId", activeSource.id)
                .put("inputSourceCues", JSONArray(source.map(::cueJson)))
                .put("displayedMergedCue", sourceCues).put("wordTimingsProvided", false)
                .put("sourceText", LONG_TEXT)
            if (existing == null) {
                saveSnapshot(stem, snapshot, details)
                captures[unique] = stem to snapshot
            } else {
                // Even duplicate text is fenced and captured; it is not assumed to have rendered.
                val stable = takeStableScreenshot()
                val original = checkNotNull(BitmapFactory.decodeFile(File(outputDirectory(), "$stem.png").absolutePath))
                try {
                    assertTrue("Repeated visible text must produce the same untouched pixels.", original.sameAs(stable.bitmap))
                    details.put("synchronization", stable.synchronization)
                } finally { original.recycle(); stable.bitmap.recycle() }
            }
            observations.put(details.put("capture", "$stem.png").put("deduplicated", existing != null)
                .put("layout", snapshot.json))
        }
        listOf(0L, 6_000L, 12_000L, 18_000L, 23_760L).forEach { observe(it, "requested 0/25/50/75/99 percent") }
        // Read the component's actual accessibility part count. If the five timestamps miss a
        // part or source range, sample more real positions inside that source interval. No new
        // product page/segment helper, assumed page text, or word timestamp is used here.
        if (variant == "after") intervals.forEach { interval ->
            var divisions = 0
            while (!intervalCovered(interval, captures.values.map { it.second })) {
                val count = (0 until observations.length()).map { observations.getJSONObject(it) }
                    .filter { it.getLong("positionMs") in interval.startMs until interval.endMs }
                    .maxOfOrNull { it.getJSONObject("layout").optInt("accessibilityPartCount", 1) } ?: 1
                divisions = if (divisions == 0) maxOf(8, count * 4) else divisions * 2
                check(divisions <= 64) { "Not all source characters became visible after 64 subdivisions; refusing incomplete evidence." }
                for (step in 0..divisions) observe(interval.startMs +
                    (interval.endMs - interval.startMs - 1) * step / divisions,
                    "supplement from actual part count=$count and uncovered source range")
            }
        }
        val coverage = coverage(LONG_TEXT, captures.values.map { it.second })
        val orderedCaptures = captures.values.sortedBy { it.second.sourceStart }
        writeJson("summary", baseMetadata().put("sourceText", LONG_TEXT)
            .put("sourceCues", JSONArray(source.map(::cueJson)))
            .put("displayedCue", cueJson(CaptionCue(1, 0, DURATION_MS, LONG_TEXT)))
            .put("requestedPositionFractions", JSONArray(listOf(0, 25, 50, 75, 99)))
            .put("observations", observations).put("uniqueCaptureCount", captures.size)
            .put("capturesInSourceOrder", JSONArray(orderedCaptures.map { it.first + ".png" }))
            .put("coverage", coverage)
            .put("beforePolicy", "Baseline clipping and lack of pages are observations, not harness failures.")
            .put("afterPolicy", "All observed pages must have <=2 lines, no ellipsis, all lines visible; visible source ranges must reconstruct all text."))
        if (variant == "after") assertTrue("Every non-whitespace source character must be visible in captured pages.",
            coverage.getBoolean("complete"))
    }

    private fun captureInteractions() {
        activeScene = "interaction"
        setState(timelineState(sourceCues = false, playing = false), fresh = true)
        lookupEvents.clear()
        val before = readCaption(LONG_TEXT)
        enforceAfterLayout(before)
        saveSnapshot("paused-before-swipe", before, JSONObject().put("positionMs", 0).put("isPlaying", false))
        val gesture = before.visibleBounds
        swipe(Offset(gesture.left + gesture.width * .8f, gesture.center.y),
            Offset(gesture.left + gesture.width * .2f, gesture.center.y))
        pumpFrames()
        val after = readCaption(LONG_TEXT)
        enforceAfterLayout(after)
        if (variant == "after") assertTrue("Paused horizontal swipe must reveal a different part.", before.text != after.text)
        saveSnapshot("paused-after-swipe", after, JSONObject().put("positionMs", 0).put("isPlaying", false)
            .put("input", "UiAutomation injected native horizontal touch gesture"))
        setState(checkNotNull(state).copy(toolsVisible = true))
        val shown = readCaption(LONG_TEXT)
        assertEquals("toolsVisible must not change caption text.", after.text, shown.text)
        assertEquals("toolsVisible must not move caption bounds.", after.visibleBounds, shown.visibleBounds)
        val word = Regex("[A-Za-z]{3,}").findAll(shown.text).first { match ->
            shown.fullyVisibleLocalRanges.any { match.range.first >= it.first && match.range.last < it.second }
        }
        val glyph = shown.layout.getBoundingBox(word.range.first + word.value.length / 2)
        tap(shown.origin + glyph.center)
        pumpFrames()
        val event = lookupEvents.single()
        val expectedStart = shown.sourceStart + word.range.first
        assertEquals("Lookup uses original displayed-cue UTF-16 offsets, even after a page swipe.", expectedStart, event.getInt("startUtf16"))
        assertEquals(expectedStart + word.value.length, event.getInt("endUtf16Exclusive"))
        assertEquals(word.value, event.getString("term"))
        assertEquals(word.value, LONG_TEXT.substring(event.getInt("startUtf16"), event.getInt("endUtf16Exclusive")))
        writeJson("summary", baseMetadata().put("sourceText", LONG_TEXT)
            .put("pausedPositionMs", 0).put("before", before.json).put("afterSwipe", after.json)
            .put("swipeChangedVisibleText", before.text != after.text)
            .put("toolsVisibleFalseBoundsPx", rectJson(after.visibleBounds))
            .put("toolsVisibleTrueBoundsPx", rectJson(shown.visibleBounds))
            .put("toolsVisibleBoundsUnchanged", true)
            .put("lookupInput", JSONObject().put("pageLocalStartUtf16", word.range.first)
                .put("expectedSourceStartUtf16", expectedStart).put("term", word.value))
            .put("lookupCallback", event)
            .put("boundary", "Paused native component gesture and inert lookup callback only. No popup, seek, playback, or actual transport controls rendered. toolsVisible is a component input."))
    }

    private fun setState(next: VideoPlaybackState, fresh: Boolean = false) {
        instrumentation.runOnMainSync { if (fresh) instance++; state = next }
        pumpFrames()
    }

    private fun pumpFrames() {
        compose.mainClock.advanceTimeBy(64)
        awaitCommittedFrame()
    }

    private fun readCaption(sourceText: String): CaptionSnapshot {
        val interaction = compose.onNode(textMatcher, useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        interaction.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val node = interaction.fetchSemanticsNode()
        val text = layout.layoutInput.text.text
        val sourceStart = sourceText.indexOf(text)
        check(sourceStart >= 0) { "Visible layout text is not an exact substring of the fixture input: $text" }
        check(sourceText.indexOf(text, sourceStart + 1) < 0) { "Fixture text does not uniquely determine its source offset." }
        val origin = node.positionInRoot + frameBounds.topLeft
        val clip = node.boundsInRoot.translate(frameBounds.topLeft)
        val ranges = mutableListOf<Pair<Int, Int>>()
        val localRanges = mutableListOf<Pair<Int, Int>>()
        val lines = JSONArray()
        val probes = mutableListOf<CaptionLineProbe>()
        var allVisible = true
        var ellipsized = false
        for (line in 0 until layout.lineCount) {
            val from = layout.getLineStart(line)
            val through = layout.getLineEnd(line, visibleEnd = true)
            val bounds = Rect(origin.x + layout.getLineLeft(line), origin.y + layout.getLineTop(line),
                origin.x + layout.getLineRight(line), origin.y + layout.getLineBottom(line))
            val visible = bounds.top >= clip.top - .5f && bounds.bottom <= clip.bottom + .5f &&
                bounds.left >= clip.left - .5f && bounds.right <= clip.right + .5f
            val hasEllipsis = layout.isLineEllipsized(line)
            allVisible = allVisible && visible
            ellipsized = ellipsized || hasEllipsis
            if (visible && !hasEllipsis) {
                localRanges += from to through
                ranges += sourceStart + from to sourceStart + through
            }
            lines.put(JSONObject().put("index", line).put("startInLayoutUtf16", from)
                .put("endInLayoutUtf16Exclusive", through).put("text", text.substring(from, through))
                .put("boundsPx", rectJson(bounds)).put("fullyVisible", visible).put("ellipsized", hasEllipsis))
            probes += CaptionLineProbe(line, bounds, visible,
                layout.layoutInput.style.fontSize.value * density * fontScale)
        }
        val descriptions = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription),
            useUnmergedTree = true).fetchSemanticsNodes().mapNotNull { it.config.getOrNull(SemanticsProperties.StateDescription) }.distinct()
        val description = descriptions.singleOrNull()
        val parts = description?.let { Regex("\\d+").findAll(it).map { match -> match.value.toInt() }.toList() }
        val part = if (parts?.size == 2) parts[0] else 1
        val count = if (parts?.size == 2) parts[1] else 1
        val visibleText = localRanges.joinToString("\n") { text.substring(it.first, it.second) }
        val json = JSONObject().put("layoutText", text).put("visibleText", visibleText)
            .put("sourceStartUtf16", sourceStart).put("sourceEndUtf16Exclusive", sourceStart + text.length)
            .put("visibleSourceRangesUtf16", rangesJson(ranges))
            .put("textOriginPx", JSONObject().put("x", origin.x).put("y", origin.y))
            .put("visibleTextBoundsPx", rectJson(clip)).put("textLayoutWidthPx", layout.size.width)
            .put("textLayoutHeightPx", layout.size.height).put("actualLayoutLineCount", layout.lineCount)
            .put("allLayoutLinesFullyVisible", allVisible).put("anyLineEllipsized", ellipsized)
            .put("didOverflowHeight", layout.didOverflowHeight).put("didOverflowWidth", layout.didOverflowWidth)
            .put("fontSizeSp", layout.layoutInput.style.fontSize.value).put("lineHeightSp", layout.layoutInput.style.lineHeight.value)
            .put("accessibilityStateDescriptions", JSONArray(descriptions))
            .put("accessibilityPartMetadataAvailable", parts?.size == 2).put("accessibilityPartIndex", part)
            .put("accessibilityPartCount", count).put("lineGeometry", lines)
        return CaptionSnapshot(text, sourceStart, visibleText, ranges, localRanges, layout, origin, clip,
            allVisible, ellipsized, probes, json)
    }

    private fun enforceAfterLayout(snapshot: CaptionSnapshot) {
        if (variant != "after") return
        assertTrue("After landscape must contain at most two actual layout lines.", snapshot.layout.lineCount <= 2)
        assertTrue("After landscape cannot hide text with ellipsis.", !snapshot.ellipsized)
        assertTrue("After landscape must show both complete line boxes.", snapshot.allLinesVisible)
        assertTrue("After landscape text must not overflow its layout.", !snapshot.layout.hasVisualOverflow)
    }

    private fun intervalCovered(interval: SourceInterval, snapshots: List<CaptionSnapshot>): Boolean {
        val covered = coveredCharacters(LONG_TEXT, snapshots)
        return (interval.sourceStart until interval.sourceEnd).all { LONG_TEXT[it].isWhitespace() || covered[it] }
    }

    private fun coveredCharacters(text: String, snapshots: List<CaptionSnapshot>): BooleanArray {
        val covered = BooleanArray(text.length)
        snapshots.flatMap { it.visibleRanges }.forEach { (start, end) ->
            for (index in start until end) covered[index] = true
        }
        return covered
    }

    private fun coverage(text: String, snapshots: List<CaptionSnapshot>): JSONObject {
        val covered = coveredCharacters(text, snapshots)
        val missing = text.indices.filter { !text[it].isWhitespace() && !covered[it] }
        val reconstructed = if (missing.isEmpty()) buildString {
            // Only whitespace gaps may be restored from input. Every other character must have
            // appeared in a fully visible, non-ellipsized line, never merely in Text semantics.
            text.indices.forEach { if (covered[it] || text[it].isWhitespace()) append(text[it]) }
        } else null
        return JSONObject().put("complete", missing.isEmpty())
            .put("missingNonWhitespaceUtf16Offsets", JSONArray(missing))
            .put("reconstructedText", reconstructed ?: JSONObject.NULL)
            .put("exactlyReconstructsInput", reconstructed == text)
            .put("method", "Union fully visible non-ellipsized source ranges in source order; restore whitespace separators only from known input.")
    }

    private fun saveSnapshot(stem: String, snapshot: CaptionSnapshot, details: JSONObject) {
        val capture = takeStableScreenshot()
        val bitmap = capture.bitmap
        try {
            assertEquals((expectedWidthDp * density).roundToInt(), bitmap.width)
            assertEquals((expectedHeightDp * density).roundToInt(), bitmap.height)
            val inspection = if (bitmap.config == Bitmap.Config.HARDWARE)
                checkNotNull(bitmap.copy(Bitmap.Config.ARGB_8888, false)) else bitmap
            val ink = JSONArray()
            var valid = true
            try {
                snapshot.probes.forEach { probe ->
                    val check = inspectCaptionInk(inspection, probe)
                    ink.put(check)
                    if (probe.fullyVisible && !check.getBoolean("hasExpectedInk")) valid = false
                }
            } finally { if (inspection !== bitmap) inspection.recycle() }
            val file = File(outputDirectory(), stem + if (valid) ".png" else "-rejected.png")
            file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            writeJson(file.nameWithoutExtension, baseMetadata().put("validComparisonEvidence", valid)
                .put("screenshotWidthPx", bitmap.width).put("screenshotHeightPx", bitmap.height)
                .put("synchronization", capture.synchronization).put("lineInkChecks", ink)
                .put("layout", snapshot.json).put("details", details))
            reportFile(file)
            assertTrue("A fully visible caption line lacks glyph pixels; raw rejected capture preserved.", valid)
        } finally { bitmap.recycle() }
    }

    private fun verifyViewport() {
        compose.waitUntil(5_000) { density > 0f && abs(frameSize.width / density - expectedWidthDp) <= 1f &&
            abs(frameSize.height / density - expectedHeightDp) <= 1f }
        assertEquals(expectedDensityDpi, compose.activity.resources.displayMetrics.densityDpi)
        assertEquals(1f, fontScale, .01f)
    }

    private fun tap(point: Offset) {
        val start = SystemClock.uptimeMillis()
        injectTouch(start, MotionEvent.ACTION_DOWN, point)
        SystemClock.sleep(40)
        injectTouch(start, MotionEvent.ACTION_UP, point)
    }

    private fun swipe(from: Offset, to: Offset) {
        val start = SystemClock.uptimeMillis()
        injectTouch(start, MotionEvent.ACTION_DOWN, from)
        for (step in 1..8) {
            SystemClock.sleep(30)
            injectTouch(start, MotionEvent.ACTION_MOVE, from + (to - from) * (step / 8f))
        }
        injectTouch(start, MotionEvent.ACTION_UP, to)
    }

    private fun injectTouch(start: Long, action: Int, point: Offset) {
        val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, point.x, point.y, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        try { check(instrumentation.uiAutomation.injectInputEvent(event, true)) }
        finally { event.recycle() }
    }

    private fun baseMetadata() = JSONObject()
        .put("evidenceType", "real-emulator component-layout fixture").put("isPlaybackE2E", false)
        .put("captureApi", "UiAutomation.takeScreenshot").put("fixtureProtocol", "caption-revision-native-fence-v1")
        .put("fixtureLabel", label).put("fixtureVariant", variant).put("scene", activeScene)
        .put("fixtureScenes", scenes.sorted().joinToString(","))
        .put("fixtureSourceSha256ProvidedByOperator", fixtureHash).put("sourceRevisionProvidedByOperator", revision)
        .put("apiLevel", Build.VERSION.SDK_INT).put("deviceFingerprint", Build.FINGERPRINT)
        .put("targetPackage", instrumentation.targetContext.packageName).put("viewport", viewport)
        .put("widthDp", frameSize.width / density).put("heightDp", frameSize.height / density)
        .put("density", density).put("densityDpi", compose.activity.resources.displayMetrics.densityDpi)
        .put("fontScale", fontScale).put("localeTags", compose.activity.resources.configuration.locales.toLanguageTags())
        .put("hostRootBoundsPx", rectJson(frameBounds)).put("hostSafeDrawingInsetsPx", safeInsets)
        .put("captionSize", "MEDIUM").put("aspectRatio", 16.0 / 9.0)
        .put("clock", "Manual Compose clock. Playback position is a supplied input, not a running media clock.")
        .put("humanVisualReviewStillRequired", true)
        .put("boundary", "Real FullscreenCaptions on black; no video frame, player, network, audio, or source-video playback.")

    private fun outputDirectory(): File {
        val context = instrumentation.targetContext
        val directory = File(context.filesDir,
            "caption-revision-fixtures/$label/$viewport/$activeScene")
        check(directory.isDirectory || directory.mkdirs())
        return directory
    }

    private fun writeJson(stem: String, value: JSONObject) {
        val file = File(outputDirectory(), "$stem.json")
        file.writeText(value.toString(2))
        reportFile(file)
    }

    private fun reportFile(file: File) {
        Log.i("PeekturnFixture", file.absolutePath)
        instrumentation.sendStatus(0, android.os.Bundle().apply { putString("fixtureFile", file.absolutePath) })
    }

    private fun saveUnverifiedDiagnostic(failure: Throwable) {
        runCatching {
            val screenshot = instrumentation.uiAutomation.takeScreenshot() ?: return@runCatching
            try {
                File(outputDirectory(), "failure-unverified.png").outputStream().use {
                    screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                writeJson("failure-unverified", baseMetadata().put("validComparisonEvidence", false)
                    .put("failure", failure.toString()).put("reason", "Unfenced failure diagnostic. Not before/after evidence."))
            } finally { screenshot.recycle() }
        }
    }

    private fun document(cues: List<CaptionCue>) = CaptionDocument("controlled-caption-fixture", "en", "en",
        false, "controlled-input-no-source-video", cues)

    private fun cueJson(cue: CaptionCue) = JSONObject().put("id", cue.id).put("startMs", cue.startMs)
        .put("endMs", cue.endMs).put("text", cue.text).put("wordTimings", JSONObject.NULL)

    private fun rangesJson(ranges: List<Pair<Int, Int>>) = JSONArray(ranges.map { (start, end) ->
        JSONObject().put("start", start).put("endExclusive", end)
    })

    private fun rectJson(rect: Rect) = JSONObject().put("left", rect.left).put("top", rect.top)
        .put("right", rect.right).put("bottom", rect.bottom).put("width", rect.width).put("height", rect.height)

    private data class SourceInterval(val id: Int, val startMs: Long, val endMs: Long,
        val sourceStart: Int, val sourceEnd: Int)
    private data class CaptionSnapshot(val text: String, val sourceStart: Int, val visibleText: String,
        val visibleRanges: List<Pair<Int, Int>>, val fullyVisibleLocalRanges: List<Pair<Int, Int>>,
        val layout: TextLayoutResult, val origin: Offset, val visibleBounds: Rect, val allLinesVisible: Boolean,
        val ellipsized: Boolean, val probes: List<CaptionLineProbe>, val json: JSONObject)
    private data class StableCapture(val bitmap: Bitmap, val synchronization: JSONObject)
    private data class CaptionLineProbe(val index: Int, val bounds: Rect, val fullyVisible: Boolean, val fontSizePx: Float)

    // Native frame/pixel synchronization from the previously executed f0966214 caption harness.
    private fun takeStableScreenshot(): StableCapture {
        val deadline = SystemClock.uptimeMillis() + 15_000L
        val frameEvents = JSONArray()
        var previous: Bitmap? = null
        var identicalTransitions = 0
        var delivered = false
        try {
            repeat(8) { attempt ->
                val remaining = deadline - SystemClock.uptimeMillis()
                check(remaining > 0) { "Native capture did not stabilize within 15s." }
                if (!compose.mainClock.autoAdvance) compose.mainClock.advanceTimeBy(64)
                frameEvents.put(awaitCommittedFrame(remaining.coerceAtMost(5_000L)))
                val current = checkNotNull(instrumentation.uiAutomation.takeScreenshot()) {
                    "UiAutomation.takeScreenshot returned no image."
                }
                identicalTransitions = if (previous?.sameAs(current) == true) identicalTransitions + 1 else 0
                previous?.recycle()
                previous = current
                if (identicalTransitions >= 2) {
                    delivered = true
                    return StableCapture(current, JSONObject()
                        .put("composeClock", if (compose.mainClock.autoAdvance) "automatic" else "manual")
                        .put("nativeDrawFence", "Full View-tree invalidation before each capture")
                        .put("stableConsecutiveScreenshots", 3)
                        .put("totalScreenshotsObserved", attempt + 1)
                        .put("pixelComparison", "Bitmap.sameAs over unmodified full-display screenshots")
                        .put("maximumStabilityWaitMs", 15_000)
                        .put("frames", frameEvents))
                }
            }
            error("Native capture did not produce three identical committed screenshots in eight attempts.")
        } finally {
            if (!delivered) previous?.recycle()
        }
    }

    private fun awaitCommittedFrame(timeoutMs: Long = 5_000L): JSONObject {
        check(Build.VERSION.SDK_INT >= 29) { "Native fixture frame fencing requires API 29+." }
        val latch = CountDownLatch(1)
        val started = SystemClock.uptimeMillis()
        var observer: ViewTreeObserver? = null
        var drawListener: ViewTreeObserver.OnDrawListener? = null
        val committed = Runnable { latch.countDown() }
        val metadata = JSONObject()
        instrumentation.runOnMainSync {
            val roots = WindowInspector.getGlobalWindowViews()
                .filter { it.isAttachedToWindow && it.isShown && it.width > 0 && it.height > 0 }
            val window = roots.lastOrNull { it.hasWindowFocus() } ?: roots.lastOrNull()
                ?: error("No attached visible native window to fence.")
            val tree = window.viewTreeObserver
            check(tree.isAlive)
            observer = tree
            metadata.put("visibleWindowCount", roots.size)
                .put("fencedWindow", window.javaClass.name)
                .put("fencedWindowHasFocus", window.hasWindowFocus())
                .put("hardwareAccelerated", window.isHardwareAccelerated)
            if (window.isHardwareAccelerated) {
                metadata.put("fence", "ViewTreeObserver.registerFrameCommitCallback")
                tree.registerFrameCommitCallback(committed)
            } else {
                metadata.put("fence", "OnDraw followed by two Choreographer frames (software window)")
                var scheduled = false
                val listener = object : ViewTreeObserver.OnDrawListener {
                    override fun onDraw() {
                        if (scheduled) return
                        scheduled = true
                        window.post {
                            if (tree.isAlive) tree.removeOnDrawListener(this)
                            window.postOnAnimation {
                                window.postOnAnimation { latch.countDown() }
                            }
                        }
                    }
                }
                drawListener = listener
                tree.addOnDrawListener(listener)
            }
            roots.forEach { invalidateTree(it); it.postInvalidateOnAnimation() }
        }
        try {
            check(latch.await(timeoutMs, TimeUnit.MILLISECONDS)) {
                "Native window did not commit a forced redraw within " + timeoutMs + "ms: " + metadata
            }
            metadata.put("waitMs", SystemClock.uptimeMillis() - started)
            return metadata
        } finally {
            instrumentation.runOnMainSync {
                observer?.takeIf { it.isAlive }?.let { tree ->
                    tree.unregisterFrameCommitCallback(committed)
                    drawListener?.let { tree.removeOnDrawListener(it) }
                }
            }
        }
    }

    private fun invalidateTree(view: View) {
        if (view is ViewGroup) for (index in 0 until view.childCount) invalidateTree(view.getChildAt(index))
        view.invalidate()
    }

    private fun inspectCaptionInk(bitmap: Bitmap, probe: CaptionLineProbe): JSONObject {
        val bounds = probe.bounds
        val left = floor(bounds.left).toInt().coerceIn(0, bitmap.width)
        val right = ceil(bounds.right).toInt().coerceIn(left, bitmap.width)
        val top = floor(bounds.top).toInt().coerceIn(0, bitmap.height)
        val bottom = ceil(bounds.bottom).toInt().coerceIn(top, bitmap.height)
        var inkPixels = 0
        var inkRows = 0
        for (y in top until bottom) {
            var rowHasInk = false
            for (x in left until right) {
                val pixel = bitmap.getPixel(x, y)
                if (android.graphics.Color.red(pixel) >= 160 &&
                    android.graphics.Color.green(pixel) >= 160 && android.graphics.Color.blue(pixel) >= 160) {
                    inkPixels++
                    rowHasInk = true
                }
            }
            if (rowHasInk) inkRows++
        }
        val minimumInkRows = maxOf(3, (probe.fontSizePx * 0.15f).roundToInt())
        val minimumInkPixels = maxOf(8, (probe.fontSizePx * 0.5f).roundToInt())
        return JSONObject().put("lineIndex", probe.index)
            .put("lineBoundsPx", rectJson(bounds)).put("fullyVisibleByLayout", probe.fullyVisible)
            .put("inkPixels", inkPixels).put("inkRows", inkRows)
            .put("minimumInkRows", minimumInkRows).put("minimumInkPixels", minimumInkPixels)
            .put("hasExpectedInk", inkRows >= minimumInkRows && inkPixels >= minimumInkPixels)
    }


    private companion object {
        const val SOURCE_DURATION_MS = 6_000L
        const val DURATION_MS = 24_000L
        const val LONG_TEXT = "So, CLI agents, but I often use Z as a yeah code editor whenever I need to jump into files and need to edit something manually or just visualize a markdown file and all of the great things that VS Code actually does better than a terminal program."
        val SOURCE_TEXTS = listOf(
            "So, CLI agents, but I often use Z as a yeah code editor",
            "whenever I need to jump into files and need to edit something manually",
            "or just visualize a markdown file and all of the great things",
            "that VS Code actually does better than a terminal program."
        )
    }
}
