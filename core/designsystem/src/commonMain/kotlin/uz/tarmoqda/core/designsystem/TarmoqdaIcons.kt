package uz.tarmoqda.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The app's own stroked icon set.
 *
 * `material-icons-core` has no briefcase or chat-bubble glyph, and its available icons are filled —
 * mixing filled and stroked marks in one navigation bar reads as inconsistent. Pulling in
 * `material-icons-extended` would add roughly ten megabytes to the APK for a handful of glyphs, so
 * the few marks the product actually needs are drawn here instead, on a shared 24dp grid with a
 * uniform 1.9 stroke. Tinting works normally: [androidx.compose.material3.Icon] applies a colour
 * filter over the rendered result, which covers stroked paths as well as filled ones.
 */
object TarmoqdaIcons {

    /** Bottom navigation — dashboard. */
    val Home: ImageVector by lazy {
        stroked("Home", "M3.6 10.4 12 3.6l8.4 6.8", "M6 9.6V20h12V9.6", "M10 20v-5.4h4V20")
    }

    /** Bottom navigation — job search. */
    val Briefcase: ImageVector by lazy {
        stroked(
            "Briefcase",
            "M5.8 7.4h12.4a3 3 0 0 1 3 3v6.6a3 3 0 0 1-3 3H5.8a3 3 0 0 1-3-3v-6.6a3 3 0 0 1 3-3Z",
            "M8.6 7.4V5.8a2.2 2.2 0 0 1 2.2-2.2h2.4a2.2 2.2 0 0 1 2.2 2.2v1.6",
            "M2.8 12.6h18.4",
        )
    }

    /** Bottom navigation — applications. */
    val Checklist: ImageVector by lazy {
        stroked(
            "Checklist",
            "M7 3.2h10a3 3 0 0 1 3 3v11.6a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V6.2a3 3 0 0 1 3-3Z",
            "m8.2 9.4 1.9 1.9 3.4-3.7",
            "M8.2 15.4h7.6",
        )
    }

    /** Bottom navigation — messages. */
    val Chat: ImageVector by lazy {
        stroked(
            "Chat",
            "M6 3.6h12a2.6 2.6 0 0 1 2.6 2.6v7.6a2.6 2.6 0 0 1-2.6 2.6H9.4l-4.4 3.8v-3.8H6a2.6 2.6 0 0 1-2.6-2.6V6.2A2.6 2.6 0 0 1 6 3.6Z",
        )
    }

    /** Bottom navigation — settings. */
    val Gear: ImageVector by lazy {
        stroked(
            "Gear",
            "M12 8.9a3.1 3.1 0 1 1 0 6.2 3.1 3.1 0 0 1 0-6.2Z",
            "M12 2.8v2.4M12 18.8v2.4M4.5 6.6l2.1 1.2M17.4 16.2l2.1 1.2M2.8 12h2.4M18.8 12h2.4M4.5 17.4l2.1-1.2M17.4 7.8l2.1-1.2",
        )
    }

    /** Top bar — notification centre entry point. */
    val Bell: ImageVector by lazy {
        stroked(
            "Bell",
            "M5.8 10a6.2 6.2 0 0 1 12.4 0c0 4.2 1.6 5.7 1.6 5.7H4.2S5.8 14.2 5.8 10Z",
            "M9.6 18.8a2.5 2.5 0 0 0 4.8 0",
        )
    }

    /** Jobs — opens the filter sheet. */
    val Sliders: ImageVector by lazy {
        stroked(
            "Sliders",
            "M4 7.5h9.9M18.9 7.5H20M4 16.5h2.1M10.9 16.5H20",
            "M16.4 5.2a2.3 2.3 0 1 1 0 4.6 2.3 2.3 0 0 1 0-4.6Z",
            "M8.4 14.2a2.3 2.3 0 1 1 0 4.6 2.3 2.3 0 0 1 0-4.6Z",
        )
    }

    /** Interviews — video meeting. */
    val Video: ImageVector by lazy {
        stroked(
            "Video",
            "M5.8 6h6.6a3 3 0 0 1 3 3v6a3 3 0 0 1-3 3H5.8a3 3 0 0 1-3-3V9a3 3 0 0 1 3-3Z",
            "m15.4 10.6 5.8-3v8.8l-5.8-3Z",
        )
    }

    /** Interviews — phone screen. */
    val Phone: ImageVector by lazy {
        stroked(
            "Phone",
            "M5.6 3.6h3l1.5 4-2 1.5a12.4 12.4 0 0 0 6.4 6.4l1.5-2 4 1.5v3a2.1 2.1 0 0 1-2.3 2.1C11.3 20.9 3 12.6 3.6 5.9a2.1 2.1 0 0 1 2-2.3Z",
        )
    }

    /** Interviews — calendar action. */
    val Calendar: ImageVector by lazy {
        stroked(
            "Calendar",
            "M6.2 4.8h11.6a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H6.2a3 3 0 0 1-3-3v-10a3 3 0 0 1 3-3Z",
            "M3.2 9.6h17.6M8 2.8v4M16 2.8v4",
        )
    }

    /** Profile / recruiter preview. */
    val User: ImageVector by lazy {
        stroked("User", "M12 4.2a3.8 3.8 0 1 1 0 7.6 3.8 3.8 0 0 1 0-7.6Z", "M4.6 20c1.3-3.9 4-5.7 7.4-5.7s6.1 1.8 7.4 5.7")
    }

    /** Resume / document. */
    val Document: ImageVector by lazy {
        stroked(
            "Document",
            "M6.8 3.4h6.6l4.2 4.2v13a1.4 1.4 0 0 1-1.4 1.4H6.8a1.4 1.4 0 0 1-1.4-1.4V4.8a1.4 1.4 0 0 1 1.4-1.4Z",
            "M13.4 3.4v4.2h4.2",
        )
    }

    /** Location marker. */
    val Pin: ImageVector by lazy {
        stroked(
            "Pin",
            "M12 21s6.8-6.1 6.8-11.1A6.8 6.8 0 0 0 5.2 9.9C5.2 14.9 12 21 12 21Z",
            "M12 7.3a2.3 2.3 0 1 1 0 4.6 2.3 2.3 0 0 1 0-4.6Z",
        )
    }

    /** Send a message. */
    val Send: ImageVector by lazy { stroked("Send", "M4 11.6 20.2 4l-7.4 16.2-2.5-6.4Z") }

    /** Saved / bookmarked job, outline state. */
    val Star: ImageVector by lazy {
        stroked("Star", "m12 3.6 2.66 5.5 6 .84-4.36 4.2 1.05 5.98L12 17.3l-5.35 2.82 1.05-5.98L3.34 9.94l6-.84Z")
    }

    /** Saved / bookmarked job, selected state. */
    val StarFilled: ImageVector by lazy {
        filled("StarFilled", "m12 3.6 2.66 5.5 6 .84-4.36 4.2 1.05 5.98L12 17.3l-5.35 2.82 1.05-5.98L3.34 9.94l6-.84Z")
    }

    private fun stroked(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            paths.forEach { data ->
                addPath(
                    pathData = addPathNodes(data),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.9f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    private fun filled(name: String, path: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black))
        }.build()
}
