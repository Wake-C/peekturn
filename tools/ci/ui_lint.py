"""Check the source conventions that protect Peekturn's UI layout."""

from pathlib import Path
import re


ROOT = Path(__file__).resolve().parents[2]
VIDEO_SCREEN = Path('app/src/main/java/app/peekturn/reader/video/VideoScreen.kt')
READER_CHROME = Path('app/src/main/java/app/peekturn/reader/reader/ReaderChrome.kt')
CAPTION_DECLARATION = re.compile(
    r'^(?:internal|private) fun (?P<name>FullscreenCaptions|LandscapeFullscreenCaption)\s*\(',
    re.MULTILINE,
)
READER_POSITION_DECLARATION = re.compile(
    r'^(?:@\w+(?:\([^)]*\))?\s+)*(?:(?:internal|private|public)\s+)?fun\s+ReaderPosition\s*\(',
    re.MULTILINE,
)
TOP_LEVEL_END = re.compile(r'^}', re.MULTILINE)
NON_CODE = re.compile(
    r'"""[\s\S]*?"""|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|//[^\n]*|/\*[\s\S]*?\*/'
)
CHROME_VISIBILITY = re.compile(r'\btoolsVisible\b')
PASSIVE_GESTURE_MODIFIER = re.compile(
    r'\.\s*(?P<name>clickable|combinedClickable|selectable|toggleable|pointerInput|pointerInteropFilter)\b'
)
PERSISTENT_MENU_CONTROL = re.compile(
    r'\b(?P<name>IconButton|PeekturnIconButton|Button|TextButton|OutlinedButton|'
    r'FilledTonalButton|ElevatedButton|FloatingActionButton|ExtendedFloatingActionButton|'
    r'DropdownMenu|ReaderMenuBar|ReaderToolbarAction)\s*[\(\{]|\b(?P<onclick>onClick)\s*='
)


def fullscreen_caption_errors(source):
    """The same cue needs identical width, typography and wrapping regardless of controller visibility."""
    code = NON_CODE.sub(lambda match: re.sub(r'[^\n]', ' ', match[0]), source)
    declarations = list(CAPTION_DECLARATION.finditer(code))
    if not any(start['name'] == 'FullscreenCaptions' for start in declarations):
        return ['[CaptionChromeCoupling] FullscreenCaptions could not be located. Update the lint target if it moved.']
    errors = []
    for start in declarations:
        name = start['name']
        end = TOP_LEVEL_END.search(code, start.end())
        if end is None:
            errors.append(f'[CaptionChromeCoupling] {name} could not be located. Update the lint target if it moved.')
            continue
        offset = start.start()
        for match in CHROME_VISIBILITY.finditer(code[offset:end.start()]):
            line = code.count('\n', 0, offset + match.start()) + 1
            errors.append(
                f'{line}: [CaptionChromeCoupling] {name} reads toolsVisible. '
                'Keep caption width, typography and wrapping independent of playback controls; '
                'pass vertical bottomClearance from the overlay.'
            )
    return errors


def _function_body_span(code, declaration_match):
    """Locate the balanced brace body following a function declaration's parameter list."""
    paren_depth = 0
    idx = declaration_match.end() - 1
    while idx < len(code):
        if code[idx] == '(':
            paren_depth += 1
        elif code[idx] == ')':
            paren_depth -= 1
            if paren_depth == 0:
                idx += 1
                break
        idx += 1
    else:
        return None

    brace_start = code.find('{', idx)
    if brace_start == -1:
        return None
    brace_depth = 0
    for pos in range(brace_start, len(code)):
        if code[pos] == '{':
            brace_depth += 1
        elif code[pos] == '}':
            brace_depth -= 1
            if brace_depth == 0:
                return brace_start, pos + 1
    return None


def immersive_reader_position_errors(source):
    """ReaderPosition must stay passive so Readium owns page gestures during immersive reading."""
    code = NON_CODE.sub(lambda match: re.sub(r'[^\n]', ' ', match[0]), source)
    declarations = list(READER_POSITION_DECLARATION.finditer(code))
    if not declarations:
        return ['[PassiveReaderPosition] ReaderPosition could not be located. Update the lint target if it moved.']
    errors = []
    for start in declarations:
        span = _function_body_span(code, start)
        if span is None:
            errors.append('[PassiveReaderPosition] ReaderPosition could not be located. Update the lint target if it moved.')
            continue
        body_start, body_end = span
        body = code[body_start:body_end]
        for match in PASSIVE_GESTURE_MODIFIER.finditer(body):
            line = code.count('\n', 0, body_start + match.start()) + 1
            token = match.group('name')
            errors.append(
                f'{line}: [PassiveReaderPosition] ReaderPosition uses .{token}. '
                'Keep immersive position labels passive so Readium owns page gestures.'
            )
        for match in PERSISTENT_MENU_CONTROL.finditer(body):
            line = code.count('\n', 0, body_start + match.start()) + 1
            token = match.group('name') or match.group('onclick')
            errors.append(
                f'{line}: [PassiveReaderPosition] ReaderPosition renders interactive control {token}. '
                'Keep immersive reading free of persistent corner menu buttons.'
            )
    return errors


def main():
    checks = (
        (VIDEO_SCREEN, fullscreen_caption_errors),
        (READER_CHROME, immersive_reader_position_errors),
    )
    has_errors = False
    for path, check in checks:
        for error in check((ROOT / path).read_text(encoding='utf-8')):
            print(f'{path}:{error}')
            has_errors = True
    if not has_errors:
        print('UI lint passed.')
    return has_errors


if __name__ == '__main__':
    raise SystemExit(main())
