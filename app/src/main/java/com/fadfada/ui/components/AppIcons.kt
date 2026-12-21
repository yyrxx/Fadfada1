package com.fadfada.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Cohesive modern vector icon library (Lucide / Solar-inspired geometry).
 * Uniform 24dp viewport, balanced 1.85 stroke weight, rounded caps & joins,
 * and automatic RTL mirroring for directional icons.
 */
object AppIcons {
    private val ink = SolidColor(Color.Black)
    private const val STROKE = 1.85f

    private fun line(
        name: String,
        autoMirror: Boolean = false,
        strokeWidth: Float = STROKE,
        block: PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    ).path(
        fill = null,
        stroke = ink,
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
    ).build()

    private fun filled(
        name: String,
        autoMirror: Boolean = false,
        fillType: PathFillType = PathFillType.NonZero,
        block: PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    ).path(
        fill = ink,
        stroke = null,
        pathFillType = fillType,
        pathBuilder = block,
    ).build()

    private fun mixed(
        name: String,
        autoMirror: Boolean = false,
        build: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    ).apply(build).build()

    private fun ImageVector.Builder.strokePath(
        width: Float = STROKE,
        block: PathBuilder.() -> Unit,
    ) {
        path(
            fill = null,
            stroke = ink,
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }

    private fun ImageVector.Builder.fillPath(
        fillType: PathFillType = PathFillType.NonZero,
        block: PathBuilder.() -> Unit,
    ) {
        path(
            fill = ink,
            stroke = null,
            pathFillType = fillType,
            pathBuilder = block,
        )
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx + r, cy)
        close()
    }

    private fun PathBuilder.roundRect(l: Float, t: Float, r: Float, b: Float, rx: Float) {
        val cr = rx.coerceAtMost((r - l) / 2f).coerceAtMost((b - t) / 2f)
        moveTo(l + cr, t)
        lineTo(r - cr, t)
        quadTo(r, t, r, t + cr)
        lineTo(r, b - cr)
        quadTo(r, b, r - cr, b)
        lineTo(l + cr, b)
        quadTo(l, b, l, b - cr)
        lineTo(l, t + cr)
        quadTo(l, t, l + cr, t)
        close()
    }

    // ─── Navigation ─────────────────────────────────────────────────────────────

    val Home: ImageVector by lazy {
        line("home") {
            moveTo(3.5f, 10.6f)
            lineTo(10.6f, 4.1f)
            quadTo(12f, 2.9f, 13.4f, 4.1f)
            lineTo(20.5f, 10.6f)
            moveTo(5.5f, 9.2f)
            lineTo(5.5f, 18.2f)
            quadTo(5.5f, 20.5f, 7.8f, 20.5f)
            lineTo(16.2f, 20.5f)
            quadTo(18.5f, 20.5f, 18.5f, 18.2f)
            lineTo(18.5f, 9.2f)
            moveTo(9.8f, 20.5f)
            lineTo(9.8f, 15.2f)
            quadTo(9.8f, 13.8f, 11.2f, 13.8f)
            lineTo(12.8f, 13.8f)
            quadTo(14.2f, 13.8f, 14.2f, 15.2f)
            lineTo(14.2f, 20.5f)
        }
    }

    val HomeFilled: ImageVector by lazy {
        filled("home_filled", fillType = PathFillType.EvenOdd) {
            moveTo(10.6f, 3.6f)
            quadTo(12f, 2.4f, 13.4f, 3.6f)
            lineTo(20.4f, 9.8f)
            quadTo(21.4f, 10.7f, 20.6f, 11.7f)
            quadTo(20f, 12.4f, 19.2f, 11.8f)
            lineTo(19.2f, 18.1f)
            quadTo(19.2f, 20.8f, 16.5f, 20.8f)
            lineTo(7.5f, 20.8f)
            quadTo(4.8f, 20.8f, 4.8f, 18.1f)
            lineTo(4.8f, 11.8f)
            quadTo(4f, 12.4f, 3.4f, 11.7f)
            quadTo(2.6f, 10.7f, 3.6f, 9.8f)
            close()
            moveTo(10.1f, 15.6f)
            quadTo(10.1f, 14.2f, 11.5f, 14.2f)
            lineTo(12.5f, 14.2f)
            quadTo(13.9f, 14.2f, 13.9f, 15.6f)
            lineTo(13.9f, 18.6f)
            lineTo(10.1f, 18.6f)
            close()
        }
    }

    val Explore: ImageVector by lazy {
        line("explore") {
            circle(12f, 12f, 8.8f)
            moveTo(15.6f, 8.4f)
            lineTo(13.6f, 13.6f)
            lineTo(8.4f, 15.6f)
            lineTo(10.4f, 10.4f)
            close()
        }
    }

    val ExploreFilled: ImageVector by lazy {
        filled("explore_filled", fillType = PathFillType.EvenOdd) {
            circle(12f, 12f, 9.2f)
            moveTo(16.1f, 7.9f)
            lineTo(13.8f, 13.8f)
            lineTo(7.9f, 16.1f)
            lineTo(10.2f, 10.2f)
            close()
        }
    }

    val Groups: ImageVector by lazy {
        line("groups") {
            circle(9.2f, 8.4f, 3.1f)
            moveTo(3.5f, 18.8f)
            quadTo(3.5f, 14.2f, 9.2f, 14.2f)
            quadTo(14.9f, 14.2f, 14.9f, 18.8f)
            circle(16.6f, 9.3f, 2.3f)
            moveTo(15.8f, 14.4f)
            quadTo(20.5f, 14.6f, 20.5f, 18.5f)
        }
    }

    val GroupsFilled: ImageVector by lazy {
        filled("groups_filled") {
            circle(9.2f, 8.2f, 3.3f)
            moveTo(3.2f, 18.8f)
            curveTo(3.2f, 14.4f, 6f, 13.2f, 9.2f, 13.2f)
            curveTo(12.4f, 13.2f, 15.2f, 14.4f, 15.2f, 18.8f)
            quadTo(15.2f, 19.8f, 14.2f, 19.8f)
            lineTo(4.2f, 19.8f)
            quadTo(3.2f, 19.8f, 3.2f, 18.8f)
            close()
            circle(16.8f, 9.1f, 2.5f)
            moveTo(15.4f, 13.7f)
            curveTo(18.6f, 13.7f, 21f, 15.1f, 21f, 18.5f)
            quadTo(21f, 19.4f, 20f, 19.4f)
            lineTo(16.8f, 19.4f)
            curveTo(16.8f, 16.9f, 16.3f, 15f, 15.4f, 13.7f)
            close()
        }
    }

    val Profile: ImageVector by lazy {
        line("profile") {
            circle(12f, 8.2f, 3.7f)
            moveTo(4.8f, 19.4f)
            curveTo(4.8f, 15.2f, 8f, 13.8f, 12f, 13.8f)
            curveTo(16f, 13.8f, 19.2f, 15.2f, 19.2f, 19.4f)
        }
    }

    val ProfileFilled: ImageVector by lazy {
        filled("profile_filled") {
            circle(12f, 8f, 4f)
            moveTo(4.5f, 19.2f)
            curveTo(4.5f, 15f, 7.8f, 13.4f, 12f, 13.4f)
            curveTo(16.2f, 13.4f, 19.5f, 15f, 19.5f, 19.2f)
            quadTo(19.5f, 20.4f, 18.2f, 20.4f)
            lineTo(5.8f, 20.4f)
            quadTo(4.5f, 20.4f, 4.5f, 19.2f)
            close()
        }
    }

    val Plus: ImageVector by lazy {
        line("plus", strokeWidth = 2.15f) {
            moveTo(12f, 5.2f)
            lineTo(12f, 18.8f)
            moveTo(5.2f, 12f)
            lineTo(18.8f, 12f)
        }
    }

    // ─── Brand & Header ─────────────────────────────────────────────────────────

    val BrandMark: ImageVector by lazy {
        mixed("brand_mark") {
            fillPath {
                moveTo(12f, 2.8f)
                lineTo(14.1f, 8.8f)
                quadTo(14.4f, 9.6f, 15.2f, 9.9f)
                lineTo(21.2f, 12f)
                lineTo(15.2f, 14.1f)
                quadTo(14.4f, 14.4f, 14.1f, 15.2f)
                lineTo(12f, 21.2f)
                lineTo(9.9f, 15.2f)
                quadTo(9.6f, 14.4f, 8.8f, 14.1f)
                lineTo(2.8f, 12f)
                lineTo(8.8f, 9.9f)
                quadTo(9.6f, 9.6f, 9.9f, 8.8f)
                close()
            }
        }
    }

    val Messages: ImageVector by lazy {
        line("messages") {
            moveTo(12f, 3.8f)
            curveTo(16.8f, 3.8f, 20.4f, 7.1f, 20.4f, 11.4f)
            curveTo(20.4f, 15.7f, 16.8f, 19f, 12f, 19f)
            curveTo(10.6f, 19f, 9.3f, 18.7f, 8.1f, 18.2f)
            lineTo(4f, 19.6f)
            lineTo(5.2f, 15.9f)
            curveTo(4.2f, 14.6f, 3.6f, 13.1f, 3.6f, 11.4f)
            curveTo(3.6f, 7.1f, 7.2f, 3.8f, 12f, 3.8f)
            close()
            moveTo(8.8f, 11.4f)
            horizontalLineTo(8.85f)
            moveTo(12f, 11.4f)
            horizontalLineTo(12.05f)
            moveTo(15.2f, 11.4f)
            horizontalLineTo(15.25f)
        }
    }

    val MessagesFilled: ImageVector by lazy {
        filled("messages_filled", fillType = PathFillType.EvenOdd) {
            moveTo(12f, 3.5f)
            curveTo(17f, 3.5f, 20.6f, 6.9f, 20.6f, 11.3f)
            curveTo(20.6f, 15.7f, 17f, 19.1f, 12f, 19.1f)
            curveTo(10.6f, 19.1f, 9.2f, 18.8f, 8f, 18.3f)
            lineTo(3.8f, 19.8f)
            lineTo(5.1f, 15.8f)
            curveTo(4f, 14.5f, 3.4f, 13f, 3.4f, 11.3f)
            curveTo(3.4f, 6.9f, 7f, 3.5f, 12f, 3.5f)
            close()
            circle(8.6f, 11.4f, 1.05f)
            circle(12f, 11.4f, 1.05f)
            circle(15.4f, 11.4f, 1.05f)
        }
    }

    val Bell: ImageVector by lazy {
        line("bell") {
            moveTo(18f, 15.8f)
            lineTo(18f, 10.2f)
            curveTo(18f, 6.7f, 15.3f, 4f, 12f, 4f)
            curveTo(8.7f, 4f, 6f, 6.7f, 6f, 10.2f)
            lineTo(6f, 15.8f)
            lineTo(4.2f, 17.6f)
            lineTo(19.8f, 17.6f)
            close()
            moveTo(9.8f, 17.6f)
            arcTo(2.2f, 2.2f, 0f, false, false, 14.2f, 17.6f)
        }
    }

    val BellFilled: ImageVector by lazy {
        filled("bell_filled") {
            moveTo(12f, 3.2f)
            curveTo(8.3f, 3.2f, 5.4f, 6.2f, 5.4f, 10f)
            lineTo(5.4f, 14.8f)
            lineTo(3.6f, 16.9f)
            quadTo(3.1f, 17.5f, 3.9f, 18f)
            lineTo(20.1f, 18f)
            quadTo(20.9f, 17.5f, 20.4f, 16.9f)
            lineTo(18.6f, 14.8f)
            lineTo(18.6f, 10f)
            curveTo(18.6f, 6.2f, 15.7f, 3.2f, 12f, 3.2f)
            close()
            moveTo(9.6f, 19.1f)
            arcTo(2.5f, 2.5f, 0f, false, false, 14.4f, 19.1f)
            close()
        }
    }

    // ─── Social Interactions ────────────────────────────────────────────────────

    val Heart: ImageVector by lazy {
        line("heart") {
            moveTo(12f, 20.2f)
            curveTo(11.6f, 20.2f, 3.6f, 15.1f, 3.6f, 9.2f)
            curveTo(3.6f, 6.2f, 5.9f, 4f, 8.6f, 4f)
            curveTo(10.3f, 4f, 11.4f, 4.9f, 12f, 6.1f)
            curveTo(12.6f, 4.9f, 13.7f, 4f, 15.4f, 4f)
            curveTo(18.1f, 4f, 20.4f, 6.2f, 20.4f, 9.2f)
            curveTo(20.4f, 15.1f, 12.4f, 20.2f, 12f, 20.2f)
            close()
        }
    }

    val HeartFilled: ImageVector by lazy {
        filled("heart_filled") {
            moveTo(12f, 20.6f)
            curveTo(11.4f, 20.6f, 3.1f, 15.3f, 3.1f, 9.1f)
            curveTo(3.1f, 5.9f, 5.6f, 3.5f, 8.5f, 3.5f)
            curveTo(10.3f, 3.5f, 11.4f, 4.4f, 12f, 5.7f)
            curveTo(12.6f, 4.4f, 13.7f, 3.5f, 15.5f, 3.5f)
            curveTo(18.4f, 3.5f, 20.9f, 5.9f, 20.9f, 9.1f)
            curveTo(20.9f, 15.3f, 12.6f, 20.6f, 12f, 20.6f)
            close()
        }
    }

    val Comment: ImageVector by lazy {
        line("comment") {
            moveTo(6.2f, 17.8f)
            lineTo(3.8f, 20.2f)
            lineTo(3.8f, 7.6f)
            quadTo(3.8f, 4.2f, 7.2f, 4.2f)
            lineTo(16.8f, 4.2f)
            quadTo(20.2f, 4.2f, 20.2f, 7.6f)
            lineTo(20.2f, 14.4f)
            quadTo(20.2f, 17.8f, 16.8f, 17.8f)
            close()
        }
    }

    val CommentFilled: ImageVector by lazy {
        filled("comment_filled") {
            moveTo(6.4f, 18f)
            lineTo(3.5f, 20.6f)
            lineTo(3.5f, 7.5f)
            quadTo(3.5f, 3.8f, 7.2f, 3.8f)
            lineTo(16.8f, 3.8f)
            quadTo(20.5f, 3.8f, 20.5f, 7.5f)
            lineTo(20.5f, 14.3f)
            quadTo(20.5f, 18f, 16.8f, 18f)
            close()
        }
    }

    val Bookmark: ImageVector by lazy {
        line("bookmark") {
            moveTo(6.2f, 4.5f)
            quadTo(6.2f, 3.4f, 7.3f, 3.4f)
            lineTo(16.7f, 3.4f)
            quadTo(17.8f, 3.4f, 17.8f, 4.5f)
            lineTo(17.8f, 20.2f)
            lineTo(12f, 16.4f)
            lineTo(6.2f, 20.2f)
            close()
        }
    }

    val BookmarkFilled: ImageVector by lazy {
        filled("bookmark_filled") {
            moveTo(5.8f, 4.6f)
            quadTo(5.8f, 3.2f, 7.2f, 3.2f)
            lineTo(16.8f, 3.2f)
            quadTo(18.2f, 3.2f, 18.2f, 4.6f)
            lineTo(18.2f, 20.5f)
            lineTo(12f, 16.4f)
            lineTo(5.8f, 20.5f)
            close()
        }
    }

    val Share: ImageVector by lazy {
        line("share") {
            moveTo(12f, 15.2f)
            lineTo(12f, 4f)
            moveTo(7.8f, 8f)
            lineTo(12f, 3.8f)
            lineTo(16.2f, 8f)
            moveTo(5f, 13.4f)
            lineTo(5f, 17.8f)
            quadTo(5f, 20f, 7.2f, 20f)
            lineTo(16.8f, 20f)
            quadTo(19f, 20f, 19f, 17.8f)
            lineTo(19f, 13.4f)
        }
    }

    val Send: ImageVector by lazy {
        line("send", autoMirror = true) {
            moveTo(3.8f, 11.4f)
            lineTo(20.1f, 4.1f)
            lineTo(14.8f, 20.2f)
            lineTo(11.3f, 13.1f)
            close()
            moveTo(11.3f, 13.1f)
            lineTo(20.1f, 4.1f)
        }
    }

    val Reply: ImageVector by lazy {
        line("reply", autoMirror = true) {
            moveTo(9.2f, 7.2f)
            lineTo(4.2f, 12f)
            lineTo(9.2f, 16.8f)
            moveTo(4.6f, 12f)
            lineTo(14.6f, 12f)
            quadTo(19.8f, 12f, 19.8f, 17.2f)
        }
    }

    val Verified: ImageVector by lazy {
        mixed("verified") {
            fillPath {
                moveTo(12f, 2.2f)
                lineTo(14.6f, 4f)
                lineTo(17.8f, 3.9f)
                lineTo(18.8f, 6.9f)
                lineTo(21.4f, 8.8f)
                lineTo(20.5f, 12f)
                lineTo(21.4f, 15.2f)
                lineTo(18.8f, 17.1f)
                lineTo(17.8f, 20.1f)
                lineTo(14.6f, 20f)
                lineTo(12f, 21.8f)
                lineTo(9.4f, 20f)
                lineTo(6.2f, 20.1f)
                lineTo(5.2f, 17.1f)
                lineTo(2.6f, 15.2f)
                lineTo(3.5f, 12f)
                lineTo(2.6f, 8.8f)
                lineTo(5.2f, 6.9f)
                lineTo(6.2f, 3.9f)
                lineTo(9.4f, 4f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8.4f, 12.2f)
                lineTo(10.9f, 14.7f)
                lineTo(15.8f, 9.6f)
            }
        }
    }

    // ─── Navigation & Chevrons ──────────────────────────────────────────────────

    val Back: ImageVector by lazy {
        line("back", autoMirror = true, strokeWidth = 2f) {
            moveTo(14.8f, 5.4f)
            lineTo(8.2f, 12f)
            lineTo(14.8f, 18.6f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        line("chevron_right", autoMirror = true) {
            moveTo(9.4f, 6f)
            lineTo(15.4f, 12f)
            lineTo(9.4f, 18f)
        }
    }

    val ChevronDown: ImageVector by lazy {
        line("chevron_down") {
            moveTo(6.4f, 9.4f)
            lineTo(12f, 15f)
            lineTo(17.6f, 9.4f)
        }
    }

    val ChevronUp: ImageVector by lazy {
        line("chevron_up") {
            moveTo(6.4f, 14.6f)
            lineTo(12f, 9f)
            lineTo(17.6f, 14.6f)
        }
    }

    val Close: ImageVector by lazy {
        line("close", strokeWidth = 2f) {
            moveTo(6.2f, 6.2f)
            lineTo(17.8f, 17.8f)
            moveTo(17.8f, 6.2f)
            lineTo(6.2f, 17.8f)
        }
    }

    val More: ImageVector by lazy {
        filled("more") {
            circle(5.5f, 12f, 1.75f)
            circle(12f, 12f, 1.75f)
            circle(18.5f, 12f, 1.75f)
        }
    }

    val MoreVert: ImageVector by lazy {
        filled("more_vert") {
            circle(12f, 5.5f, 1.75f)
            circle(12f, 12f, 1.75f)
            circle(12f, 18.5f, 1.75f)
        }
    }

    // ─── Create & Media ─────────────────────────────────────────────────────────

    val WritePost: ImageVector by lazy {
        line("write_post") {
            moveTo(11f, 4.5f)
            lineTo(6.6f, 4.5f)
            quadTo(4f, 4.5f, 4f, 7.1f)
            lineTo(4f, 17.4f)
            quadTo(4f, 20f, 6.6f, 20f)
            lineTo(16.9f, 20f)
            quadTo(19.5f, 20f, 19.5f, 17.4f)
            lineTo(19.5f, 13f)
            moveTo(17.6f, 3.8f)
            quadTo(19.1f, 2.3f, 20.6f, 3.8f)
            quadTo(22f, 5.2f, 20.6f, 6.7f)
            lineTo(12.2f, 15.1f)
            lineTo(8.5f, 16f)
            lineTo(9.4f, 12.3f)
            close()
        }
    }

    val Edit: ImageVector by lazy {
        line("edit") {
            moveTo(16.7f, 4.1f)
            quadTo(18.2f, 2.6f, 19.8f, 4.2f)
            quadTo(21.4f, 5.8f, 19.9f, 7.3f)
            lineTo(9.4f, 17.8f)
            lineTo(4.6f, 19.2f)
            lineTo(6f, 14.4f)
            close()
            moveTo(14.7f, 6.2f)
            lineTo(17.8f, 9.3f)
        }
    }

    val Image: ImageVector by lazy {
        line("image") {
            roundRect(3.5f, 4.5f, 20.5f, 19.5f, 3.4f)
            circle(8.9f, 9.6f, 1.55f)
            moveTo(4.8f, 17.8f)
            lineTo(9.6f, 13.4f)
            lineTo(13.2f, 16.5f)
            lineTo(16.2f, 13.9f)
            lineTo(19.8f, 17.6f)
        }
    }

    val Video: ImageVector by lazy {
        line("video") {
            roundRect(3.2f, 6f, 15.6f, 18f, 3f)
            moveTo(15.6f, 10.6f)
            lineTo(20.1f, 7.8f)
            quadTo(21f, 7.3f, 21f, 8.3f)
            lineTo(21f, 15.7f)
            quadTo(21f, 16.7f, 20.1f, 16.2f)
            lineTo(15.6f, 13.4f)
        }
    }

    val Media: ImageVector by lazy {
        line("media") {
            roundRect(6.2f, 3.6f, 20.6f, 17.4f, 3f)
            circle(11f, 8.4f, 1.3f)
            moveTo(7.4f, 15.4f)
            lineTo(12f, 11.4f)
            lineTo(15.4f, 14.4f)
            lineTo(18f, 12.2f)
            lineTo(20.2f, 14.5f)
            moveTo(3.4f, 8f)
            lineTo(3.4f, 17.6f)
            quadTo(3.4f, 20.6f, 6.4f, 20.6f)
            lineTo(16.4f, 20.6f)
        }
    }

    val CameraPlus: ImageVector by lazy {
        line("camera_plus") {
            moveTo(4f, 9.4f)
            quadTo(4f, 7f, 6.4f, 7f)
            lineTo(8.3f, 7f)
            lineTo(9.8f, 4.6f)
            lineTo(14.2f, 4.6f)
            lineTo(15.7f, 7f)
            lineTo(17.6f, 7f)
            quadTo(20f, 7f, 20f, 9.4f)
            lineTo(20f, 17f)
            quadTo(20f, 19.4f, 17.6f, 19.4f)
            lineTo(6.4f, 19.4f)
            quadTo(4f, 19.4f, 4f, 17f)
            close()
            circle(12f, 13.1f, 3.3f)
        }
    }

    val BrokenImage: ImageVector by lazy {
        line("broken_image") {
            roundRect(3.5f, 4.5f, 20.5f, 19.5f, 3.2f)
            moveTo(4.2f, 14.2f)
            lineTo(8.5f, 11.5f)
            lineTo(12f, 14.8f)
            lineTo(15.5f, 11.2f)
            lineTo(19.8f, 14.2f)
            moveTo(5f, 5f)
            lineTo(19f, 19f)
        }
    }

    val Poll: ImageVector by lazy {
        line("poll", strokeWidth = 2.05f) {
            moveTo(5.6f, 19f)
            lineTo(5.6f, 12.6f)
            moveTo(12f, 19f)
            lineTo(12f, 5.4f)
            moveTo(18.4f, 19f)
            lineTo(18.4f, 9.6f)
            moveTo(3.4f, 19f)
            lineTo(20.6f, 19f)
        }
    }

    val Anonymous: ImageVector by lazy {
        line("anonymous") {
            moveTo(3.2f, 12f)
            curveTo(5.6f, 7.6f, 8.6f, 5.6f, 12f, 5.6f)
            curveTo(15.4f, 5.6f, 18.4f, 7.6f, 20.8f, 12f)
            curveTo(18.4f, 16.4f, 15.4f, 18.4f, 12f, 18.4f)
            curveTo(8.6f, 18.4f, 5.6f, 16.4f, 3.2f, 12f)
            close()
            circle(12f, 12f, 2.7f)
            moveTo(4.2f, 4.2f)
            lineTo(19.8f, 19.8f)
        }
    }

    val Eye: ImageVector by lazy {
        line("eye") {
            moveTo(3.2f, 12f)
            curveTo(5.6f, 7.6f, 8.6f, 5.6f, 12f, 5.6f)
            curveTo(15.4f, 5.6f, 18.4f, 7.6f, 20.8f, 12f)
            curveTo(18.4f, 16.4f, 15.4f, 18.4f, 12f, 18.4f)
            curveTo(8.6f, 18.4f, 5.6f, 16.4f, 3.2f, 12f)
            close()
            circle(12f, 12f, 2.7f)
        }
    }

    val Play: ImageVector by lazy {
        filled("play") {
            moveTo(7.4f, 5.2f)
            quadTo(7.4f, 3.8f, 8.7f, 4.5f)
            lineTo(19.1f, 10.7f)
            quadTo(20.4f, 11.5f, 19.1f, 12.4f)
            lineTo(8.7f, 18.8f)
            quadTo(7.4f, 19.5f, 7.4f, 18.1f)
            close()
        }
    }

    // ─── Discovery, Utility & Status ────────────────────────────────────────────

    val Search: ImageVector by lazy {
        line("search") {
            circle(10.8f, 10.8f, 6.6f)
            moveTo(15.8f, 15.8f)
            lineTo(20.2f, 20.2f)
        }
    }

    val Trending: ImageVector by lazy {
        line("trending") {
            moveTo(3.5f, 17f)
            lineTo(9.4f, 11.1f)
            lineTo(13.3f, 14.9f)
            lineTo(20.4f, 7.4f)
            moveTo(15f, 7.4f)
            lineTo(20.4f, 7.4f)
            lineTo(20.4f, 12.8f)
        }
    }

    val Tag: ImageVector by lazy {
        line("tag") {
            moveTo(5.2f, 9.2f)
            lineTo(19.6f, 9.2f)
            moveTo(4.4f, 14.8f)
            lineTo(18.8f, 14.8f)
            moveTo(9.8f, 4.2f)
            lineTo(7.8f, 19.8f)
            moveTo(16.2f, 4.2f)
            lineTo(14.2f, 19.8f)
        }
    }

    val Settings: ImageVector by lazy {
        line("settings") {
            circle(12f, 12f, 3f)
            moveTo(19.4f, 15f)
            arcTo(1.65f, 1.65f, 0f, false, false, 19.7f, 16.8f)
            lineTo(19.8f, 16.9f)
            arcTo(2f, 2f, 0f, false, true, 17f, 19.7f)
            lineTo(16.9f, 19.6f)
            arcTo(1.65f, 1.65f, 0f, false, false, 15.1f, 19.3f)
            arcTo(1.65f, 1.65f, 0f, false, false, 14f, 20.8f)
            lineTo(14f, 21f)
            arcTo(2f, 2f, 0f, false, true, 10f, 21f)
            lineTo(10f, 20.9f)
            arcTo(1.65f, 1.65f, 0f, false, false, 8.9f, 19.4f)
            arcTo(1.65f, 1.65f, 0f, false, false, 7.1f, 19.7f)
            lineTo(7f, 19.8f)
            arcTo(2f, 2f, 0f, false, true, 4.2f, 17f)
            lineTo(4.3f, 16.9f)
            arcTo(1.65f, 1.65f, 0f, false, false, 4.6f, 15.1f)
            arcTo(1.65f, 1.65f, 0f, false, false, 3.1f, 14f)
            lineTo(3f, 14f)
            arcTo(2f, 2f, 0f, false, true, 3f, 10f)
            lineTo(3.1f, 10f)
            arcTo(1.65f, 1.65f, 0f, false, false, 4.6f, 8.9f)
            arcTo(1.65f, 1.65f, 0f, false, false, 4.3f, 7.1f)
            lineTo(4.2f, 7f)
            arcTo(2f, 2f, 0f, false, true, 7f, 4.2f)
            lineTo(7.1f, 4.3f)
            arcTo(1.65f, 1.65f, 0f, false, false, 8.9f, 4.6f)
            arcTo(1.65f, 1.65f, 0f, false, false, 10f, 3.1f)
            lineTo(10f, 3f)
            arcTo(2f, 2f, 0f, false, true, 14f, 3f)
            lineTo(14f, 3.1f)
            arcTo(1.65f, 1.65f, 0f, false, false, 15.1f, 4.6f)
            arcTo(1.65f, 1.65f, 0f, false, false, 16.9f, 4.3f)
            lineTo(17f, 4.2f)
            arcTo(2f, 2f, 0f, false, true, 19.8f, 7f)
            lineTo(19.7f, 7.1f)
            arcTo(1.65f, 1.65f, 0f, false, false, 19.4f, 8.9f)
            arcTo(1.65f, 1.65f, 0f, false, false, 20.9f, 10f)
            lineTo(21f, 10f)
            arcTo(2f, 2f, 0f, false, true, 21f, 14f)
            lineTo(20.9f, 14f)
            arcTo(1.65f, 1.65f, 0f, false, false, 19.4f, 15f)
            close()
        }
    }

    val Trash: ImageVector by lazy {
        line("trash") {
            moveTo(4.6f, 6.8f)
            lineTo(19.4f, 6.8f)
            moveTo(9.2f, 6.8f)
            lineTo(9.2f, 4.8f)
            quadTo(9.2f, 3.8f, 10.2f, 3.8f)
            lineTo(13.8f, 3.8f)
            quadTo(14.8f, 3.8f, 14.8f, 4.8f)
            lineTo(14.8f, 6.8f)
            moveTo(6.6f, 6.8f)
            lineTo(7.4f, 18.2f)
            quadTo(7.6f, 20.2f, 9.6f, 20.2f)
            lineTo(14.4f, 20.2f)
            quadTo(16.4f, 20.2f, 16.6f, 18.2f)
            lineTo(17.4f, 6.8f)
            moveTo(10.3f, 11f)
            lineTo(10.3f, 16f)
            moveTo(13.7f, 11f)
            lineTo(13.7f, 16f)
        }
    }

    val Flag: ImageVector by lazy {
        line("flag") {
            moveTo(5.5f, 20.5f)
            lineTo(5.5f, 4.2f)
            moveTo(5.5f, 5.2f)
            curveTo(9.2f, 3.5f, 12.8f, 7.2f, 18.5f, 5f)
            lineTo(18.5f, 13.8f)
            curveTo(12.8f, 16f, 9.2f, 12.3f, 5.5f, 14f)
        }
    }

    val Link: ImageVector by lazy {
        line("link") {
            moveTo(10.2f, 13.8f)
            curveTo(12f, 15.6f, 14.8f, 15.6f, 16.6f, 13.8f)
            lineTo(18.6f, 11.8f)
            curveTo(20.4f, 10f, 20.4f, 7.2f, 18.6f, 5.4f)
            curveTo(16.8f, 3.6f, 14f, 3.6f, 12.2f, 5.4f)
            lineTo(10.9f, 6.7f)
            moveTo(13.8f, 10.2f)
            curveTo(12f, 8.4f, 9.2f, 8.4f, 7.4f, 10.2f)
            lineTo(5.4f, 12.2f)
            curveTo(3.6f, 14f, 3.6f, 16.8f, 5.4f, 18.6f)
            curveTo(7.2f, 20.4f, 10f, 20.4f, 11.8f, 18.6f)
            lineTo(13.1f, 17.3f)
        }
    }

    val Lock: ImageVector by lazy {
        line("lock") {
            roundRect(4.8f, 10.4f, 19.2f, 20.2f, 3f)
            moveTo(8.1f, 10.4f)
            lineTo(8.1f, 7.5f)
            arcTo(3.9f, 3.9f, 0f, false, true, 15.9f, 7.5f)
            lineTo(15.9f, 10.4f)
            circle(12f, 15.2f, 1.15f)
        }
    }

    val LockOpen: ImageVector by lazy {
        line("lock_open") {
            roundRect(4.8f, 10.4f, 19.2f, 20.2f, 3f)
            moveTo(8.1f, 10.4f)
            lineTo(8.1f, 7.5f)
            arcTo(3.9f, 3.9f, 0f, false, true, 15.4f, 5.8f)
            circle(12f, 15.2f, 1.15f)
        }
    }

    val Key: ImageVector by lazy {
        line("key") {
            circle(8.4f, 14.8f, 4.2f)
            moveTo(11.4f, 11.8f)
            lineTo(19.6f, 3.6f)
            moveTo(16.6f, 6.6f)
            lineTo(19.4f, 9.4f)
            moveTo(14.3f, 8.9f)
            lineTo(16.5f, 11.1f)
        }
    }

    val Shield: ImageVector by lazy {
        line("shield") {
            moveTo(12f, 3.2f)
            lineTo(19.2f, 6.1f)
            lineTo(19.2f, 11.4f)
            curveTo(19.2f, 16.3f, 15.9f, 19.4f, 12f, 21f)
            curveTo(8.1f, 19.4f, 4.8f, 16.3f, 4.8f, 11.4f)
            lineTo(4.8f, 6.1f)
            close()
            moveTo(9.2f, 12f)
            lineTo(11.2f, 14f)
            lineTo(15f, 9.8f)
        }
    }

    val ShieldAlert: ImageVector by lazy {
        line("shield_alert") {
            moveTo(12f, 3.2f)
            lineTo(19.2f, 6.1f)
            lineTo(19.2f, 11.4f)
            curveTo(19.2f, 16.3f, 15.9f, 19.4f, 12f, 21f)
            curveTo(8.1f, 19.4f, 4.8f, 16.3f, 4.8f, 11.4f)
            lineTo(4.8f, 6.1f)
            close()
            moveTo(12f, 8.4f)
            lineTo(12f, 12.6f)
            moveTo(12f, 15.8f)
            horizontalLineTo(12.05f)
        }
    }

    val Globe: ImageVector by lazy {
        line("globe") {
            circle(12f, 12f, 8.8f)
            moveTo(3.4f, 12f)
            lineTo(20.6f, 12f)
            moveTo(12f, 3.2f)
            curveTo(14.8f, 6.2f, 16f, 9f, 16f, 12f)
            curveTo(16f, 15f, 14.8f, 17.8f, 12f, 20.8f)
            curveTo(9.2f, 17.8f, 8f, 15f, 8f, 12f)
            curveTo(8f, 9f, 9.2f, 6.2f, 12f, 3.2f)
            close()
        }
    }

    val Calendar: ImageVector by lazy {
        line("calendar") {
            roundRect(3.8f, 5.4f, 20.2f, 20f, 3f)
            moveTo(3.8f, 10.2f)
            lineTo(20.2f, 10.2f)
            moveTo(8.4f, 3.4f)
            lineTo(8.4f, 7f)
            moveTo(15.6f, 3.4f)
            lineTo(15.6f, 7f)
        }
    }

    val Check: ImageVector by lazy {
        line("check", strokeWidth = 2.1f) {
            moveTo(4.8f, 12.6f)
            lineTo(9.8f, 17.4f)
            lineTo(19.2f, 7.2f)
        }
    }

    val CheckCircle: ImageVector by lazy {
        line("check_circle") {
            circle(12f, 12f, 8.8f)
            moveTo(8.3f, 12.2f)
            lineTo(10.8f, 14.7f)
            lineTo(15.8f, 9.5f)
        }
    }

    val CheckDouble: ImageVector by lazy {
        line("check_double") {
            moveTo(2.8f, 12.8f)
            lineTo(6.8f, 16.8f)
            lineTo(14.8f, 8f)
            moveTo(9.2f, 16.8f)
            lineTo(13.2f, 16.8f)
            moveTo(12.2f, 15.8f)
            lineTo(21f, 8f)
        }
    }

    val Info: ImageVector by lazy {
        line("info") {
            circle(12f, 12f, 8.8f)
            moveTo(12f, 11.2f)
            lineTo(12f, 16.2f)
            moveTo(12f, 7.8f)
            horizontalLineTo(12.05f)
        }
    }

    val Warning: ImageVector by lazy {
        line("warning") {
            moveTo(10.4f, 4.8f)
            quadTo(12f, 2.2f, 13.6f, 4.8f)
            lineTo(20.4f, 16.8f)
            quadTo(21.7f, 19.2f, 18.8f, 19.2f)
            lineTo(5.2f, 19.2f)
            quadTo(2.3f, 19.2f, 3.6f, 16.8f)
            close()
            moveTo(12f, 9.4f)
            lineTo(12f, 13.4f)
            moveTo(12f, 16.2f)
            horizontalLineTo(12.05f)
        }
    }

    val Block: ImageVector by lazy {
        line("block") {
            circle(12f, 12f, 8.8f)
            moveTo(6f, 18f)
            lineTo(18f, 6f)
        }
    }

    val CloudOff: ImageVector by lazy {
        line("cloud_off") {
            moveTo(4.2f, 4.2f)
            lineTo(19.8f, 19.8f)
            moveTo(9.2f, 6.2f)
            curveTo(10f, 5.8f, 11f, 5.6f, 12f, 5.6f)
            curveTo(15.6f, 5.6f, 18.5f, 8.3f, 18.6f, 11.8f)
            curveTo(20.5f, 12.4f, 21.3f, 14.5f, 20.4f, 16.4f)
            moveTo(6.2f, 9.6f)
            curveTo(3.8f, 10.6f, 2.6f, 13f, 3.6f, 15.6f)
            curveTo(4.3f, 17.4f, 6f, 18.4f, 8f, 18.4f)
            lineTo(15.6f, 18.4f)
        }
    }

    val Inbox: ImageVector by lazy {
        line("inbox") {
            moveTo(4.2f, 13f)
            lineTo(6.4f, 5.8f)
            quadTo(6.9f, 4.2f, 8.6f, 4.2f)
            lineTo(15.4f, 4.2f)
            quadTo(17.1f, 4.2f, 17.6f, 5.8f)
            lineTo(19.8f, 13f)
            lineTo(19.8f, 17.2f)
            quadTo(19.8f, 19.8f, 17.2f, 19.8f)
            lineTo(6.8f, 19.8f)
            quadTo(4.2f, 19.8f, 4.2f, 17.2f)
            close()
            moveTo(4.2f, 13f)
            lineTo(8.5f, 13f)
            lineTo(10f, 15.2f)
            lineTo(14f, 15.2f)
            lineTo(15.5f, 13f)
            lineTo(19.8f, 13f)
        }
    }

    val Logout: ImageVector by lazy {
        line("logout", autoMirror = true) {
            moveTo(14.6f, 4.4f)
            lineTo(7.2f, 4.4f)
            quadTo(4.4f, 4.4f, 4.4f, 7.2f)
            lineTo(4.4f, 16.8f)
            quadTo(4.4f, 19.6f, 7.2f, 19.6f)
            lineTo(14.6f, 19.6f)
            moveTo(16.6f, 8.2f)
            lineTo(20.4f, 12f)
            lineTo(16.6f, 15.8f)
            moveTo(20f, 12f)
            lineTo(10f, 12f)
        }
    }

    val Mail: ImageVector by lazy {
        line("mail") {
            roundRect(3.4f, 5.2f, 20.6f, 18.8f, 3f)
            moveTo(4.2f, 7f)
            lineTo(12f, 12.8f)
            lineTo(19.8f, 7f)
        }
    }

    val MailCheck: ImageVector by lazy {
        line("mail_check") {
            moveTo(20.4f, 11.4f)
            lineTo(20.4f, 8f)
            quadTo(20.4f, 5.2f, 17.6f, 5.2f)
            lineTo(6.2f, 5.2f)
            quadTo(3.4f, 5.2f, 3.4f, 8f)
            lineTo(3.4f, 16f)
            quadTo(3.4f, 18.8f, 6.2f, 18.8f)
            lineTo(12.2f, 18.8f)
            moveTo(4.2f, 7f)
            lineTo(11.9f, 12.6f)
            lineTo(19.6f, 7f)
            moveTo(15f, 16.8f)
            lineTo(17.1f, 18.9f)
            lineTo(21f, 14.8f)
        }
    }

    val AtSign: ImageVector by lazy {
        line("at_sign") {
            circle(12f, 12f, 3.6f)
            moveTo(15.6f, 12f)
            lineTo(15.6f, 13.4f)
            arcTo(2.4f, 2.4f, 0f, false, false, 20.4f, 13.4f)
            lineTo(20.4f, 12f)
            arcTo(8.4f, 8.4f, 0f, true, false, 16.4f, 19.1f)
        }
    }

    val Badge: ImageVector by lazy {
        line("badge") {
            roundRect(3.4f, 5f, 20.6f, 19f, 3f)
            circle(9.2f, 11.4f, 2f)
            moveTo(6.2f, 16.4f)
            curveTo(6.2f, 14.4f, 12.2f, 14.4f, 12.2f, 16.4f)
            moveTo(14.6f, 10.6f)
            lineTo(17.8f, 10.6f)
            moveTo(14.6f, 14.2f)
            lineTo(17.2f, 14.2f)
        }
    }

    val Article: ImageVector by lazy {
        line("article") {
            roundRect(4.4f, 3.6f, 19.6f, 20.4f, 3f)
            moveTo(8.4f, 8.6f)
            lineTo(15.6f, 8.6f)
            moveTo(8.4f, 12.4f)
            lineTo(15.6f, 12.4f)
            moveTo(8.4f, 16.2f)
            lineTo(12.6f, 16.2f)
        }
    }

    val Sun: ImageVector by lazy {
        line("sun") {
            circle(12f, 12f, 4f)
            moveTo(12f, 3.2f)
            lineTo(12f, 5.1f)
            moveTo(12f, 18.9f)
            lineTo(12f, 20.8f)
            moveTo(3.2f, 12f)
            lineTo(5.1f, 12f)
            moveTo(18.9f, 12f)
            lineTo(20.8f, 12f)
            moveTo(5.8f, 5.8f)
            lineTo(7.1f, 7.1f)
            moveTo(16.9f, 16.9f)
            lineTo(18.2f, 18.2f)
            moveTo(18.2f, 5.8f)
            lineTo(16.9f, 7.1f)
            moveTo(7.1f, 16.9f)
            lineTo(5.8f, 18.2f)
        }
    }

    val Moon: ImageVector by lazy {
        line("moon") {
            moveTo(20.1f, 14.8f)
            arcTo(8.3f, 8.3f, 0f, true, true, 9.2f, 3.9f)
            arcTo(6.5f, 6.5f, 0f, false, false, 20.1f, 14.8f)
            close()
        }
    }

    val AutoTheme: ImageVector by lazy {
        mixed("auto_theme") {
            strokePath { circle(12f, 12f, 8.4f) }
            fillPath {
                moveTo(12f, 4.2f)
                arcTo(7.8f, 7.8f, 0f, false, true, 12f, 19.8f)
                close()
            }
        }
    }

    val UserPlus: ImageVector by lazy {
        line("user_plus") {
            circle(9.5f, 8.2f, 3.4f)
            moveTo(3.6f, 19f)
            curveTo(3.6f, 14.8f, 6.3f, 13.6f, 9.5f, 13.6f)
            curveTo(12.7f, 13.6f, 15.4f, 14.8f, 15.4f, 19f)
            moveTo(18.2f, 9f)
            lineTo(18.2f, 14.6f)
            moveTo(15.4f, 11.8f)
            lineTo(21f, 11.8f)
        }
    }

    val UserMinus: ImageVector by lazy {
        line("user_minus") {
            circle(9.5f, 8.2f, 3.4f)
            moveTo(3.6f, 19f)
            curveTo(3.6f, 14.8f, 6.3f, 13.6f, 9.5f, 13.6f)
            curveTo(12.7f, 13.6f, 15.4f, 14.8f, 15.4f, 19f)
            moveTo(15.8f, 11.8f)
            lineTo(20.8f, 11.8f)
        }
    }

    val Clock: ImageVector by lazy {
        line("clock") {
            circle(12f, 12f, 8.8f)
            moveTo(12f, 7.2f)
            lineTo(12f, 12.2f)
            lineTo(15.6f, 14.2f)
        }
    }

    val Sparkles: ImageVector by lazy {
        line("sparkles") {
            moveTo(10.2f, 3.8f)
            lineTo(11.9f, 8.4f)
            lineTo(16.4f, 10.1f)
            lineTo(11.9f, 11.8f)
            lineTo(10.2f, 16.4f)
            lineTo(8.5f, 11.8f)
            lineTo(4f, 10.1f)
            lineTo(8.5f, 8.4f)
            close()
            moveTo(18.2f, 15f)
            lineTo(18.9f, 17f)
            lineTo(20.8f, 17.7f)
            lineTo(18.9f, 18.4f)
            lineTo(18.2f, 20.4f)
            lineTo(17.5f, 18.4f)
            lineTo(15.6f, 17.7f)
            lineTo(17.5f, 17f)
            close()
        }
    }
}
