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

    def test_extracted_landscape_caption_cannot_restore_a_control_dependent_gap(self):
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

    def test_repository_ui_lint(self):
        source = (ROOT / ui_lint.VIDEO_SCREEN).read_text(encoding='utf-8')
        self.assertEqual(ui_lint.fullscreen_caption_errors(source), [])
