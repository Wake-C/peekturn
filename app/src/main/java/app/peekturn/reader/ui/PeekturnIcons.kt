package app.peekturn.reader.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Peekturn's shared icon family, redrawn in an Apple-inspired layered duotone Liquid Glass style:
 * soft 20% translucent inner glass fills paired with crisp 1.75dp rounded optical outlines on a 24dp grid.
 * Directional navigation mirrors in RTL; media transport retains playback direction.
 */
internal object PeekturnIcons {
    val BookOpen: ImageVector by lazy {
        duotone(
            name = "BookOpen",
            fills = arrayOf(
                "M 19.5,19 A 1.5,1.5 0 0,0 21,17.5 V 5.5 A 2.5,2.5 0 0,0 18.5,3 H 15 a 4,4 0 0,0 -3,1.5 A 4,4 0 0,0 9,3 H 5.5 A 2.5,2.5 0 0,0 3,5.5 v 12 A 1.5,1.5 0 0,0 4.5,19 H 9 a 4,4 0 0,1 3,1.5 a 4,4 0 0,1 3,-1.5 Z"
            ),
            strokes = arrayOf(
                "M 12,4.5 v 15",
                "M 19.5,19 A 1.5,1.5 0 0,0 21,17.5 V 5.5 A 2.5,2.5 0 0,0 18.5,3 H 15 a 4,4 0 0,0 -3,1.5 A 4,4 0 0,0 9,3 H 5.5 A 2.5,2.5 0 0,0 3,5.5 v 12 A 1.5,1.5 0 0,0 4.5,19 H 9 a 4,4 0 0,1 3,1.5 a 4,4 0 0,1 3,-1.5 Z"
            )
        )
    }

    val Video: ImageVector by lazy {
        duotone(
            name = "Video",
            fills = arrayOf(
                "M 2.5,7 A 2.5,2.5 0 0,1 5,4.5 h 9.5 A 2.5,2.5 0 0,1 17,7 v 10 a 2.5,2.5 0 0,1 -2.5,2.5 H 5 A 2.5,2.5 0 0,1 2.5,17 Z",
                "M 17,10.2 L 21.2,7.5 v 9 L 17,13.8 Z"
            ),
            strokes = arrayOf(
                "M 5,4.5 h 9.5 A 2.5,2.5 0 0,1 17,7 v 10 a 2.5,2.5 0 0,1 -2.5,2.5 H 5 A 2.5,2.5 0 0,1 2.5,17 V 7 A 2.5,2.5 0 0,1 5,4.5 Z",
                "M 17,10.2 L 21.2,7.5 v 9 L 17,13.8",
                "M 8.5,9.6 L 12.6,12 L 8.5,14.4 Z"
            )
        )
    }

    val Statistics: ImageVector by lazy {
        duotone(
            name = "Statistics",
            fills = arrayOf(
                "M 3.5,13.5 A 1.5,1.5 0 0,1 5,12 h 1 a 1.5,1.5 0 0,1 1.5,1.5 V 20 h -4 Z",
                "M 10,9.5 A 1.5,1.5 0 0,1 11.5,8 h 1 A 1.5,1.5 0 0,1 14,9.5 V 20 h -4 Z",
                "M 16.5,5.5 A 1.5,1.5 0 0,1 18,4 h 1 a 1.5,1.5 0 0,1 1.5,1.5 V 20 h -4 Z"
            ),
            strokes = arrayOf(
                "M 3.5,13.5 A 1.5,1.5 0 0,1 5,12 h 1 a 1.5,1.5 0 0,1 1.5,1.5 V 20 h -4 Z",
                "M 10,9.5 A 1.5,1.5 0 0,1 11.5,8 h 1 A 1.5,1.5 0 0,1 14,9.5 V 20 h -4 Z",
                "M 16.5,5.5 A 1.5,1.5 0 0,1 18,4 h 1 a 1.5,1.5 0 0,1 1.5,1.5 V 20 h -4 Z"
            )
        )
    }

    val Settings: ImageVector by lazy {
        duotone(
            name = "Settings",
            fills = arrayOf(
                "M 3,8.5 A 4.5,4.5 0 0,1 7.5,4 h 9 A 4.5,4.5 0 0,1 21,8.5 v 7 A 4.5,4.5 0 0,1 16.5,20 h -9 A 4.5,4.5 0 0,1 3,15.5 Z",
                "M 7,9 a 2.3,2.3 0 1,0 4.6,0 a 2.3,2.3 0 1,0 -4.6,0 Z",
                "M 12.4,15 a 2.3,2.3 0 1,0 4.6,0 a 2.3,2.3 0 1,0 -4.6,0 Z"
            ),
            strokes = arrayOf(
                "M 5,9 h 2",
                "M 11.6,9 H 19",
                "M 5,15 h 7.4",
                "M 17,15 h 2",
                "M 7,9 a 2.3,2.3 0 1,0 4.6,0 a 2.3,2.3 0 1,0 -4.6,0 Z",
                "M 12.4,15 a 2.3,2.3 0 1,0 4.6,0 a 2.3,2.3 0 1,0 -4.6,0 Z"
            )
        )
    }

    val Add: ImageVector by lazy {
        duotone(
            name = "Add",
            fills = emptyArray(),
            strokes = arrayOf("M 6,12 h 12", "M 12,6 v 12")
        )
    }

    val Search: ImageVector by lazy {
        duotone(
            name = "Search",
            fills = arrayOf("M 3.8,10.8 a 7,7 0 1,0 14,0 a 7,7 0 1,0 -14,0 Z"),
            strokes = arrayOf(
                "M 3.8,10.8 a 7,7 0 1,0 14,0 a 7,7 0 1,0 -14,0 Z",
                "m 16.2,16.2 l 4.2,4.2"
            )
        )
    }

    val More: ImageVector by lazy {
        duotone(
            name = "More",
            fills = arrayOf(
                "M 10.7,12 a 1.3,1.3 0 1,0 2.6,0 a 1.3,1.3 0 1,0 -2.6,0 Z",
                "M 17.7,12 a 1.3,1.3 0 1,0 2.6,0 a 1.3,1.3 0 1,0 -2.6,0 Z",
                "M 3.7,12 a 1.3,1.3 0 1,0 2.6,0 a 1.3,1.3 0 1,0 -2.6,0 Z"
            ),
            strokes = arrayOf(
                "M 11,12 a 1,1 0 1,0 2,0 a 1,1 0 1,0 -2,0 Z",
                "M 18,12 a 1,1 0 1,0 2,0 a 1,1 0 1,0 -2,0 Z",
                "M 4,12 a 1,1 0 1,0 2,0 a 1,1 0 1,0 -2,0 Z"
            )
        )
    }

    val ChevronRight: ImageVector by lazy {
        duotone("ChevronRight", fills = emptyArray(), strokes = arrayOf("m 9.5,18 l 6,-6 l -6,-6"), autoMirror = true)
    }

    val ChevronUp: ImageVector by lazy {
        duotone("ChevronUp", fills = emptyArray(), strokes = arrayOf("m 18,15 l -6,-6 l -6,6"))
    }

    val ChevronDown: ImageVector by lazy {
        duotone("ChevronDown", fills = emptyArray(), strokes = arrayOf("m 6,9 l 6,6 l 6,-6"))
    }

    val Appearance: ImageVector by lazy {
        duotone(
            name = "Appearance",
            fills = arrayOf(
                "M 12,3.5 a 8.5,8.5 0 0,0 0,17 c 1.4,0 2.4,-1 2.4,-2.3 c 0,-0.6 -0.2,-1.1 -0.6,-1.5 c -0.3,-0.4 -0.5,-0.9 -0.5,-1.4 c 0,-1.2 1,-2.1 2.2,-2.1 h 1.5 a 3.5,3.5 0 0,0 3.5,-3.5 C 20.5,6 16.7,3.5 12,3.5 Z"
            ),
            strokes = arrayOf(
                "M 12,3.5 a 8.5,8.5 0 0,0 0,17 c 1.4,0 2.4,-1 2.4,-2.3 c 0,-0.6 -0.2,-1.1 -0.6,-1.5 c -0.3,-0.4 -0.5,-0.9 -0.5,-1.4 c 0,-1.2 1,-2.1 2.2,-2.1 h 1.5 a 3.5,3.5 0 0,0 3.5,-3.5 C 20.5,6 16.7,3.5 12,3.5 Z",
                "M 8,10.2 h 0.02",
                "M 11.4,7.6 h 0.02",
                "M 15.2,9.2 h 0.02"
            )
        )
    }

    val Language: ImageVector by lazy {
        duotone(
            name = "Language",
            fills = arrayOf("M 3.2,12 a 8.8,8.8 0 1,0 17.6,0 a 8.8,8.8 0 1,0 -17.6,0 Z"),
            strokes = arrayOf(
                "M 3.2,12 a 8.8,8.8 0 1,0 17.6,0 a 8.8,8.8 0 1,0 -17.6,0 Z",
                "M 3.6,12 h 16.8",
                "M 12,3.3 c 2.3,2.3 3.6,5.4 3.6,8.7 s -1.3,6.4 -3.6,8.7 c -2.3,-2.3 -3.6,-5.4 -3.6,-8.7 s 1.3,-6.4 3.6,-8.7 Z"
            )
        )
    }

    val Headphones: ImageVector by lazy {
        duotone(
            name = "Headphones",
            fills = arrayOf(
                "M 3,14 h 3 a 2,2 0 0,1 2,2 v 3 a 2,2 0 0,1 -2,2 H 5 a 2,2 0 0,1 -2,-2 Z",
                "M 18,14 h 3 v 5 a 2,2 0 0,1 -2,2 h -1 a 2,2 0 0,1 -2,-2 v -3 a 2,2 0 0,1 2,-2 Z"
            ),
            strokes = arrayOf(
                "M 3,14 h 3 a 2,2 0 0,1 2,2 v 3 a 2,2 0 0,1 -2,2 H 5 a 2,2 0 0,1 -2,-2 v -7 a 9,9 0 0,1 18,0 v 7 a 2,2 0 0,1 -2,2 h -1 a 2,2 0 0,1 -2,-2 v -3 a 2,2 0 0,1 2,-2 h 3"
            )
        )
    }

    val Storage: ImageVector by lazy {
        duotone(
            name = "Storage",
            fills = arrayOf("M 3,7.5 A 3,3 0 0,1 6,4.5 h 12 a 3,3 0 0,1 3,3 v 9 a 3,3 0 0,1 -3,3 H 6 a 3,3 0 0,1 -3,-3 Z"),
            strokes = arrayOf(
                "M 3,7.5 A 3,3 0 0,1 6,4.5 h 12 a 3,3 0 0,1 3,3 v 9 a 3,3 0 0,1 -3,3 H 6 a 3,3 0 0,1 -3,-3 Z",
                "M 3,12 h 18",
                "M 7,15.8 h 2.2"
            )
        )
    }

    val Audio: ImageVector by lazy {
        duotone(
            name = "Audio",
            fills = emptyArray(),
            strokes = arrayOf(
                "M 4,10.5 v 3",
                "M 8,7 v 10",
                "M 12,4.5 v 15",
                "M 16,8.5 v 7",
                "M 20,9.5 v 5"
            )
        )
    }

    val FloatingLens: ImageVector by lazy {
        duotone(
            name = "FloatingLens",
            fills = arrayOf(
                "M 6,4 h 8 a 3,3 0 0,1 3,3 v 8 a 3,3 0 0,1 -3,3 H 6 a 3,3 0 0,1 -3,-3 V 7 a 3,3 0 0,1 3,-3 Z",
                "M 10.5,14.5 a 4,4 0 1,0 8,0 a 4,4 0 1,0 -8,0 Z"
            ),
            strokes = arrayOf(
                "M 17,9.5 V 7 a 3,3 0 0,0 -3,-3 H 6 a 3,3 0 0,0 -3,3 v 8 a 3,3 0 0,0 3,3 h 3.5",
                "M 10.5,14.5 a 4,4 0 1,0 8,0 a 4,4 0 1,0 -8,0 Z",
                "m 17.4,17.4 l 3.1,3.1"
            )
        )
    }

    val Diagnostics: ImageVector by lazy {
        duotone(
            name = "Diagnostics",
            fills = arrayOf("M 10,7 h 4 a 4,4 0 0,1 4,4 v 3 a 6,6 0 0,1 -12,0 v -3 a 4,4 0 0,1 4,-4 Z"),
            strokes = arrayOf(
                "M 12,20 v -9",
                "M 14,7 a 4,4 0 0,1 4,4 v 3 a 6,6 0 0,1 -12,0 v -3 a 4,4 0 0,1 4,-4 z",
                "M 21,13 h -3",
                "M 6,13 H 3",
                "M 9,7.1 V 6 a 3,3 0 1,1 6,0 v 1.1"
            )
        )
    }

    val Check: ImageVector by lazy {
        duotone("Check", fills = emptyArray(), strokes = arrayOf("M 20,6 L 9,17 l -5,-5"))
    }

    val Close: ImageVector by lazy {
        duotone("Close", fills = emptyArray(), strokes = arrayOf("M 17.5,6.5 L 6.5,17.5", "m 6.5,6.5 l 11,11"))
    }

    val Contents: ImageVector by lazy {
        duotone(
            name = "Contents",
            fills = arrayOf("M 2.8,6.5 A 3,3 0 0,1 5.8,3.5 h 12.4 a 3,3 0 0,1 3,3 v 11 a 3,3 0 0,1 -3,3 H 5.8 a 3,3 0 0,1 -3,-3 Z"),
            strokes = arrayOf(
                "M 5.8,8 h 0.02",
                "M 5.8,12 h 0.02",
                "M 5.8,16 h 0.02",
                "M 9.2,8 h 8.8",
                "M 9.2,12 h 8.8",
                "M 9.2,16 h 6"
            )
        )
    }

    val Back: ImageVector by lazy {
        duotone("Back", fills = emptyArray(), strokes = arrayOf("m 12,19 l -7,-7 l 7,-7", "M 19,12 H 5"), autoMirror = true)
    }

    val Fullscreen: ImageVector by lazy {
        duotone(
            name = "Fullscreen",
            fills = emptyArray(),
            strokes = arrayOf(
                "M 8,3.5 H 5.5 a 2,2 0 0,0 -2,2 V 8",
                "M 20.5,8 V 5.5 a 2,2 0 0,0 -2,-2 H 16",
                "M 3.5,16 v 2.5 a 2,2 0 0,0 2,2 H 8",
                "M 16,20.5 h 2.5 a 2,2 0 0,0 2,-2 V 16"
            )
        )
    }

    val ExitFullscreen: ImageVector by lazy {
        duotone(
            name = "ExitFullscreen",
            fills = emptyArray(),
            strokes = arrayOf(
                "M 8,3.5 V 6 a 2,2 0 0,1 -2,2 H 3.5",
                "M 20.5,8 H 18 a 2,2 0 0,1 -2,-2 V 3.5",
                "M 3.5,16 H 6 a 2,2 0 0,1 2,2 v 2.5",
                "M 16,20.5 V 18 a 2,2 0 0,1 2,-2 h 2.5"
            )
        )
    }

    val Watch: ImageVector by lazy {
        duotone(
            name = "Watch",
            fills = arrayOf("M 2.5,5.5 A 2.5,2.5 0 0,1 5,3 h 14 a 2.5,2.5 0 0,1 2.5,2.5 v 9 A 2.5,2.5 0 0,1 19,17 H 5 A 2.5,2.5 0 0,1 2.5,14.5 Z"),
            strokes = arrayOf(
                "M 15,10 l -4.2,2.4 V 7.6 Z",
                "M 12,17 v 3.5",
                "M 8,20.5 h 8",
                "M 5,3 h 14 a 2.5,2.5 0 0,1 2.5,2.5 v 9 A 2.5,2.5 0 0,1 19,17 H 5 A 2.5,2.5 0 0,1 2.5,14.5 v -9 A 2.5,2.5 0 0,1 5,3 Z"
            )
        )
    }

    val Previous: ImageVector by lazy {
        duotone(
            name = "Previous",
            fills = arrayOf("M 18,5.2 A 1.5,1.5 0 0,1 20.2,6.5 v 11 A 1.5,1.5 0 0,1 18,18.8 L 8.8,13.3 a 1.5,1.5 0 0,1 0,-2.6 Z"),
            strokes = arrayOf(
                "M 18,5.2 A 1.5,1.5 0 0,1 20.2,6.5 v 11 A 1.5,1.5 0 0,1 18,18.8 L 8.8,13.3 a 1.5,1.5 0 0,1 0,-2.6 Z",
                "M 4.2,19 V 5"
            )
        )
    }

    val Next: ImageVector by lazy {
        duotone(
            name = "Next",
            fills = arrayOf("M 6,5.2 A 1.5,1.5 0 0,0 3.8,6.5 v 11 A 1.5,1.5 0 0,0 6,18.8 l 9.2,-5.5 a 1.5,1.5 0 0,0 0,-2.6 Z"),
            strokes = arrayOf(
                "M 19.8,5 v 14",
                "M 6,5.2 A 1.5,1.5 0 0,0 3.8,6.5 v 11 A 1.5,1.5 0 0,0 6,18.8 l 9.2,-5.5 a 1.5,1.5 0 0,0 0,-2.6 Z"
            )
        )
    }

    val Replay: ImageVector by lazy {
        duotone(
            name = "RotateCcw",
            fills = arrayOf("M 4,12 a 8,8 0 1,0 16,0 a 8,8 0 1,0 -16,0 Z"),
            strokes = arrayOf(
                "M 3,12 a 9,9 0 1,0 9,-9 9.75,9.75 0 0,0 -6.74,2.74 L 3,8",
                "M 3,3 v 5 h 5"
            )
        )
    }

    val Play: ImageVector by lazy {
        duotone(
            name = "Play",
            fills = arrayOf("M 6,5.2 A 1.8,1.8 0 0,1 8.7,3.6 l 11,6.8 a 1.8,1.8 0 0,1 0,3.2 l -11,6.8 A 1.8,1.8 0 0,1 6,18.8 Z"),
            strokes = arrayOf("M 6,5.2 A 1.8,1.8 0 0,1 8.7,3.6 l 11,6.8 a 1.8,1.8 0 0,1 0,3.2 l -11,6.8 A 1.8,1.8 0 0,1 6,18.8 Z")
        )
    }

    val Pause: ImageVector by lazy {
        duotone(
            name = "Pause",
            fills = arrayOf(
                "M 6,4 h 3.5 a 1,1 0 0,1 1,1 v 14 a 1,1 0 0,1 -1,1 H 6 a 1,1 0 0,1 -1,-1 V 5 a 1,1 0 0,1 1,-1 Z",
                "M 14.5,4 H 18 a 1,1 0 0,1 1,1 v 14 a 1,1 0 0,1 -1,1 h -3.5 a 1,1 0 0,1 -1,-1 V 5 a 1,1 0 0,1 1,-1 Z"
            ),
            strokes = arrayOf(
                "M 6,4 h 3.5 a 1,1 0 0,1 1,1 v 14 a 1,1 0 0,1 -1,1 H 6 a 1,1 0 0,1 -1,-1 V 5 a 1,1 0 0,1 1,-1 Z",
                "M 14.5,4 H 18 a 1,1 0 0,1 1,1 v 14 a 1,1 0 0,1 -1,1 h -3.5 a 1,1 0 0,1 -1,-1 V 5 a 1,1 0 0,1 1,-1 Z"
            )
        )
    }

    val Stop: ImageVector by lazy {
        duotone(
            name = "Stop",
            fills = arrayOf("M 5.5,4 h 13 A 1.5,1.5 0 0,1 20,5.5 v 13 A 1.5,1.5 0 0,1 18.5,20 h -13 A 1.5,1.5 0 0,1 4,18.5 v -13 A 1.5,1.5 0 0,1 5.5,4 Z"),
            strokes = arrayOf("M 5.5,4 h 13 A 1.5,1.5 0 0,1 20,5.5 v 13 A 1.5,1.5 0 0,1 18.5,20 h -13 A 1.5,1.5 0 0,1 4,18.5 v -13 A 1.5,1.5 0 0,1 5.5,4 Z")
        )
    }

    val Speaker: ImageVector by lazy {
        duotone(
            name = "Speaker",
            fills = arrayOf("M 11,5 L 6.4,8.6 H 3.5 A 1,1 0 0,0 2.5,9.6 v 4.8 a 1,1 0 0,0 1,1 h 2.9 L 11,19 Z"),
            strokes = arrayOf(
                "M 11,5 L 6.4,8.6 H 3.5 A 1,1 0 0,0 2.5,9.6 v 4.8 a 1,1 0 0,0 1,1 h 2.9 L 11,19 Z",
                "M 15.5,9 a 4.8,4.8 0 0,1 0,6",
                "M 18.8,6.3 a 8.5,8.5 0 0,1 0,11.4"
            )
        )
    }

    val NextParagraph: ImageVector by lazy {
        duotone(
            name = "NextParagraph",
            fills = arrayOf("M 5.5,7 v 10 L 11.5,12 Z", "M 13,7 v 10 L 19,12 Z"),
            strokes = arrayOf("m 5.5,17 l 6,-5 l -6,-5", "m 13,17 l 6,-5 l -6,-5"),
            autoMirror = true
        )
    }

    val Typography: ImageVector by lazy {
        duotone(
            name = "Typography",
            fills = arrayOf("M 2.5,6.5 A 3,3 0 0,1 5.5,3.5 h 13 a 3,3 0 0,1 3,3 v 11 a 3,3 0 0,1 -3,3 h -13 a 3,3 0 0,1 -3,-3 Z"),
            strokes = arrayOf(
                "m 4.5,16.5 l 3.5,-9 l 3.5,9",
                "M 5.6,14 h 4.8",
                "M 19.5,10.5 v 6",
                "M 14.3,13.5 a 2.6,2.6 0 1,0 5.2,0 a 2.6,2.6 0 1,0 -5.2,0 Z"
            )
        )
    }

    val Follow: ImageVector by lazy {
        duotone(
            name = "Follow",
            fills = arrayOf("M 9,12 a 3,3 0 1,0 6,0 a 3,3 0 1,0 -6,0 Z"),
            strokes = arrayOf(
                "M 9,12 a 3,3 0 1,0 6,0 a 3,3 0 1,0 -6,0 Z",
                "M 3.5,7.5 V 5.5 a 2,2 0 0,1 2,-2 h 2",
                "M 16.5,3.5 h 2 a 2,2 0 0,1 2,2 v 2",
                "M 20.5,16.5 v 2 a 2,2 0 0,1 -2,2 h -2",
                "M 7.5,20.5 h -2 a 2,2 0 0,1 -2,-2 v -2"
            )
        )
    }
}

private fun duotone(
    name: String,
    fills: Array<String>,
    strokes: Array<String>,
    autoMirror: Boolean = false
): ImageVector = ImageVector.Builder(
    name = "Peekturn$name",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror
).apply {
    fills.forEach { data ->
        addPath(
            pathData = PathParser().parsePathString(data).toNodes(),
            fill = SolidColor(Color.Black),
            fillAlpha = 0.20f,
            stroke = null
        )
    }
    strokes.forEach { data ->
        addPath(
            pathData = PathParser().parsePathString(data).toNodes(),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }
}.build()
