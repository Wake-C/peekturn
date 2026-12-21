import importlib.util
from pathlib import Path
import unittest


ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location('ui_lint', ROOT / 'tools/ci/ui_lint.py')
ui_lint = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(ui_lint)


class UiLintTest(unittest.TestCase):
    def test_caption_renderer_cannot_use_chrome_visibility_to_measure_text(self):
        source = """internal fun FullscreenCaptions(state: VideoPlaybackState) {
    if (state.toolsVisible) Spacer(Modifier.width(40.dp))
}
"""
        errors = ui_lint.fullscreen_caption_errors(source)

        self.assertEqual(len(errors), 1)
        self.assertTrue(errors[0].startswith('2: [CaptionChromeCoupling]'))

    def test_comments_strings_and_other_renderers_are_outside_the_rule(self):
        source = '''internal fun FullscreenCaptions(state: VideoPlaybackState) {
    // toolsVisible belongs to the playback chrome.
    /* Keep layout stable across state.toolsVisible changes. */
    Text("toolsVisible")
}

private fun FullscreenChrome(state: VideoPlaybackState) {
    if (state.toolsVisible) ShowControls()
}
'''
        self.assertEqual(ui_lint.fullscreen_caption_errors(source), [])

    def test_extracted_landscape_caption_cannot_read_tools_visible_directly(self):
        source = '''internal fun FullscreenCaptions(state: VideoPlaybackState) {
    LandscapeFullscreenCaption(state)
}

private fun LandscapeFullscreenCaption(state: VideoPlaybackState) {
    val bottom = if (state.toolsVisible) 48.dp else 0.dp
    Surface(Modifier.padding(bottom = bottom)) { CaptionText(state) }
}
'''
        errors = ui_lint.fullscreen_caption_errors(source)

        self.assertEqual(len(errors), 1)
        self.assertTrue(errors[0].startswith('6: [CaptionChromeCoupling]'))
        self.assertIn('LandscapeFullscreenCaption reads toolsVisible', errors[0])

    def test_caption_renderer_allows_pure_bottom_clearance_from_overlay(self):
        source = '''internal fun FullscreenOverlay(state: VideoPlaybackState) {
    val clearance = if (state.toolsVisible) 72.dp else 26.dp
    FullscreenCaptions(state, landscapeBottomClearance = clearance)
}

internal fun FullscreenCaptions(state: VideoPlaybackState, landscapeBottomClearance: Dp) {
    LandscapeFullscreenCaption(state, bottomClearance = landscapeBottomClearance)
}

private fun LandscapeFullscreenCaption(state: VideoPlaybackState, bottomClearance: Dp) {
    Surface(Modifier.padding(bottom = bottomClearance)) { CaptionText(state) }
}
'''
        self.assertEqual(ui_lint.fullscreen_caption_errors(source), [])

    def test_reader_position_cannot_capture_clickable_or_pointer_input(self):
        clickable_source = """@Composable internal fun ReaderPosition(chapter: String, progress: String) {
    Box(Modifier.fillMaxSize().clickable { openMenu() }) {
        Text(chapter)
    }
}
"""
        pointer_source = """@Composable
internal fun ReaderPosition(chapter: String, progress: String) {
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Text(progress)
    }
}
"""
        clickable_errors = ui_lint.immersive_reader_position_errors(clickable_source)
        pointer_errors = ui_lint.immersive_reader_position_errors(pointer_source)

        self.assertEqual(len(clickable_errors), 1)
        self.assertTrue(clickable_errors[0].startswith('2: [PassiveReaderPosition]'))
        self.assertIn('uses .clickable', clickable_errors[0])

        self.assertEqual(len(pointer_errors), 1)
        self.assertTrue(pointer_errors[0].startswith('6: [PassiveReaderPosition]'))
        self.assertIn('uses .pointerInput', pointer_errors[0])

    def test_reader_position_cannot_render_persistent_corner_menu_buttons(self):
        source = """@Composable internal fun ReaderPosition(chapter: String, progress: String) {
    Box(Modifier.fillMaxSize()) {
        Text(chapter)
        PeekturnIconButton(icon = PeekturnIcons.More, description = "Menu", onClick = {})
    }
}
"""
        errors = ui_lint.immersive_reader_position_errors(source)

        self.assertGreaterEqual(len(errors), 1)
        self.assertTrue(any(e.startswith('4: [PassiveReaderPosition]') and 'PeekturnIconButton' in e for e in errors))

    def test_reader_position_missing_target_fails_closed(self):
        source = """@Composable internal fun ReaderChrome() {
    Box(Modifier.fillMaxSize())
}
"""
        errors = ui_lint.immersive_reader_position_errors(source)

        self.assertEqual(
            errors,
            ['[PassiveReaderPosition] ReaderPosition could not be located. Update the lint target if it moved.'],
        )

    def test_reader_position_comments_strings_and_sibling_chrome_are_allowed(self):
        source = '''@Composable internal fun ReaderPosition(chapter: String, progress: String) {
    // Passive overlay: never add .clickable, .pointerInput, or IconButton here.
    /* Summoned controls belong in ReaderChrome. */
    Box(Modifier.fillMaxSize()) {
        Text(chapter)
        Text(".clickable .pointerInput IconButton")
    }
}

@Composable private fun ReaderMenuBar(onOptions: () -> Unit) {
    Surface(Modifier.pointerInput(Unit) { detectTapGestures { } }) {
        IconButton(onClick = onOptions) {}
        Box(Modifier.clickable(onClick = onOptions))
    }
}
'''
        self.assertEqual(ui_lint.immersive_reader_position_errors(source), [])

    def test_repository_ui_lint(self):
        video_source = (ROOT / ui_lint.VIDEO_SCREEN).read_text(encoding='utf-8')
        reader_source = (ROOT / ui_lint.READER_CHROME).read_text(encoding='utf-8')
        self.assertEqual(ui_lint.fullscreen_caption_errors(video_source), [])
        self.assertEqual(ui_lint.immersive_reader_position_errors(reader_source), [])
