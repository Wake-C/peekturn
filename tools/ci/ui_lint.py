"""Check the source conventions that protect Peekturn's UI layout."""

from pathlib import Path
import re


ROOT = Path(__file__).resolve().parents[2]
VIDEO_SCREEN = Path('app/src/main/java/app/peekturn/reader/video/VideoScreen.kt')
CAPTION_DECLARATION = re.compile(r'^internal fun FullscreenCaptions\s*\(', re.MULTILINE)
TOP_LEVEL_END = re.compile(r'^}', re.MULTILINE)
NON_CODE = re.compile(
    r'"""[\s\S]*?"""|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|//[^\n]*|/\*[\s\S]*?\*/'
)
CHROME_VISIBILITY = re.compile(r'\btoolsVisible\b')


def fullscreen_caption_errors(source):
    """The same cue needs the same width and anchor with either controller state."""
    code = NON_CODE.sub(lambda match: re.sub(r'[^\n]', ' ', match[0]), source)
    start = CAPTION_DECLARATION.search(code)
    end = TOP_LEVEL_END.search(code, start.end()) if start else None
    if end is None:
        return ['[CaptionChromeCoupling] FullscreenCaptions could not be located. Update the lint target if it moved.']
    offset = start.start()
    errors = []
    for match in CHROME_VISIBILITY.finditer(code[offset:end.start()]):
        line = code.count('\n', 0, offset + match.start()) + 1
        errors.append(
            f'{line}: [CaptionChromeCoupling] FullscreenCaptions reads toolsVisible. '
            'Keep the caption width and anchor independent of playback controls.'
        )
    return errors


def main():
    errors = fullscreen_caption_errors((ROOT / VIDEO_SCREEN).read_text(encoding='utf-8'))
    for error in errors:
        print(f'{VIDEO_SCREEN}:{error}')
    if not errors:
        print('UI lint passed.')
    return bool(errors)


if __name__ == '__main__':
    raise SystemExit(main())
