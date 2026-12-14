package com.asmo.browser.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.asmo.browser.engine.ProfileIconKey
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object AsmoIcons {

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("AsmoChevronLeft") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15f, 5f)
                lineTo(8f, 12f)
                lineTo(15f, 19f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("AsmoChevronRight") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 5f)
                lineTo(16f, 12f)
                lineTo(9f, 19f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("AsmoChevronDown") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 9.5f)
                lineTo(12f, 15f)
                lineTo(17.5f, 9.5f)
            }
        }
    }

    val MoreHoriz: ImageVector by lazy {
        ImageVector.Builder(
            name = "AsmoMoreHoriz",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            listOf(6f, 12f, 18f).forEach { cx ->
                path(fill = SolidColor(Color.Black)) {
                    moveTo(cx + 1.65f, 12f)
                    arcToRelative(1.65f, 1.65f, 0f, isMoreThanHalf = true, isPositiveArc = false, -3.3f, 0f)
                    arcToRelative(1.65f, 1.65f, 0f, isMoreThanHalf = true, isPositiveArc = false, 3.3f, 0f)
                    close()
                }
            }
        }.build()
    }

    val Reload: ImageVector by lazy {
        strokeIcon("AsmoReload") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19f, 12f)
                arcToRelative(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, -2.05f, -4.95f)
                lineTo(19f, 9f)
                moveTo(19f, 4.5f)
                lineTo(19f, 9f)
                lineTo(14.5f, 9f)
            }
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("AsmoClose") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6.5f, 6.5f)
                lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f)
                lineTo(6.5f, 17.5f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        strokeIcon("AsmoPlus") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("AsmoCheck") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 12.5f)
                lineTo(10f, 17f)
                lineTo(18.5f, 7.5f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("AsmoLock") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(7f, 11f)
                horizontalLineTo(17f)
                verticalLineTo(19.5f)
                horizontalLineTo(7f)
                close()
                moveTo(8.8f, 11f)
                verticalLineTo(8.2f)
                arcToRelative(3.2f, 3.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6.4f, 0f)
                verticalLineTo(11f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        strokeIcon("AsmoGlobe") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3.5f)
                arcToRelative(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 17f)
                arcToRelative(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, -17f)
                moveTo(3.8f, 12f)
                horizontalLineTo(20.2f)
                moveTo(12f, 3.5f)
                curveTo(14.5f, 6f, 15.5f, 9f, 15.5f, 12f)
                curveTo(15.5f, 15f, 14.5f, 18f, 12f, 20.5f)
                moveTo(12f, 3.5f)
                curveTo(9.5f, 6f, 8.5f, 9f, 8.5f, 12f)
                curveTo(8.5f, 15f, 9.5f, 18f, 12f, 20.5f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("AsmoSearch") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(10.8f, 4.5f)
                arcToRelative(6.3f, 6.3f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 12.6f)
                arcToRelative(6.3f, 6.3f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, -12.6f)
                moveTo(15.4f, 15.4f)
                lineTo(19.5f, 19.5f)
            }
        }
    }

    val Tabs: ImageVector by lazy {
        strokeIcon("AsmoTabs") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 8.5f)
                horizontalLineTo(15.5f)
                verticalLineTo(18.5f)
                horizontalLineTo(5.5f)
                close()
                moveTo(9f, 5.5f)
                horizontalLineTo(18.5f)
                verticalLineTo(15f)
            }
        }
    }

    val PrivateMask: ImageVector by lazy {
        strokeIcon("AsmoPrivateMask") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.5f, 11f)
                horizontalLineTo(20.5f)
                moveTo(6.5f, 11f)
                lineTo(8.2f, 5.5f)
                horizontalLineTo(15.8f)
                lineTo(17.5f, 11f)
                moveTo(7.5f, 14f)
                arcToRelative(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 5f)
                arcToRelative(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, -5f)
                moveTo(16.5f, 14f)
                arcToRelative(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 5f)
                arcToRelative(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, -5f)
                moveTo(10f, 16.5f)
                horizontalLineTo(14f)
            }
        }
    }

    val Desktop: ImageVector by lazy {
        strokeIcon("AsmoDesktop") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.5f, 5f)
                horizontalLineTo(20.5f)
                verticalLineTo(16f)
                horizontalLineTo(3.5f)
                close()
                moveTo(8.5f, 19.5f)
                horizontalLineTo(15.5f)
                moveTo(12f, 16f)
                verticalLineTo(19.5f)
            }
        }
    }

    val Share: ImageVector by lazy {
        strokeIcon("AsmoShare") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 4f)
                verticalLineTo(14.5f)
                moveTo(8.5f, 7.5f)
                lineTo(12f, 4f)
                lineTo(15.5f, 7.5f)
                moveTo(6f, 11.5f)
                verticalLineTo(19.5f)
                horizontalLineTo(18f)
                verticalLineTo(11.5f)
            }
        }
    }

    val Update: ImageVector by lazy {
        strokeIcon("AsmoUpdate") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 4f)
                verticalLineTo(14.5f)
                moveTo(8.5f, 11f)
                lineTo(12f, 14.5f)
                lineTo(15.5f, 11f)
                moveTo(5.5f, 18.5f)
                horizontalLineTo(18.5f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        strokeIcon("AsmoTrash") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 7f)
                horizontalLineTo(19.5f)
                moveTo(9f, 7f)
                verticalLineTo(4.5f)
                horizontalLineTo(15f)
                verticalLineTo(7f)
                moveTo(7f, 7f)
                verticalLineTo(19.5f)
                horizontalLineTo(17f)
                verticalLineTo(7f)
                moveTo(10f, 10.5f)
                verticalLineTo(16.5f)
                moveTo(14f, 10.5f)
                verticalLineTo(16.5f)
            }
        }
    }

    val ProfilesGrid: ImageVector by lazy {
        strokeIcon("AsmoProfilesGrid") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 4.5f)
                horizontalLineTo(10f)
                verticalLineTo(10f)
                horizontalLineTo(4.5f)
                close()
                moveTo(14f, 4.5f)
                horizontalLineTo(19.5f)
                verticalLineTo(10f)
                horizontalLineTo(14f)
                close()
                moveTo(4.5f, 14f)
                horizontalLineTo(10f)
                verticalLineTo(19.5f)
                horizontalLineTo(4.5f)
                close()
                moveTo(16.75f, 14f)
                arcToRelative(2.75f, 2.75f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 5.5f)
                arcToRelative(2.75f, 2.75f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, -5.5f)
            }
        }
    }

    val LinkedDevices: ImageVector by lazy {
        strokeIcon("AsmoLinkedDevices") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Desktop / laptop screen outline behind on left/top
                moveTo(14f, 15.5f)
                horizontalLineTo(4f)
                arcToRelative(1.3f, 1.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, -1.3f, -1.3f)
                verticalLineTo(6.3f)
                arcToRelative(1.3f, 1.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 1.3f, -1.3f)
                horizontalLineTo(17.5f)
                arcToRelative(1.3f, 1.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 1.3f, 1.3f)
                verticalLineTo(8.8f)
                // Laptop base line
                moveTo(2f, 18.2f)
                horizontalLineTo(12.2f)
                // Overlapping smartphone outline on right
                moveTo(15.5f, 10.5f)
                horizontalLineTo(20f)
                arcToRelative(1.2f, 1.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 1.2f, 1.2f)
                verticalLineTo(19f)
                arcToRelative(1.2f, 1.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -1.2f, 1.2f)
                horizontalLineTo(15.5f)
                arcToRelative(1.2f, 1.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, -1.2f, -1.2f)
                verticalLineTo(11.7f)
                arcToRelative(1.2f, 1.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 1.2f, -1.2f)
                close()
                moveTo(17.2f, 18f)
                horizontalLineTo(18.3f)
            }
        }
    }

    val StarOutline: ImageVector by lazy {
        strokeIcon("AsmoStarOutline") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3.6f)
                lineTo(14.5f, 8.8f)
                lineTo(20.2f, 9.6f)
                lineTo(16f, 13.6f)
                lineTo(17f, 19.3f)
                lineTo(12f, 16.6f)
                lineTo(7f, 19.3f)
                lineTo(8f, 13.6f)
                lineTo(3.8f, 9.6f)
                lineTo(9.5f, 8.8f)
                close()
            }
        }
    }

    val StarFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "AsmoStarFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3.3f)
                lineTo(14.7f, 8.7f)
                lineTo(20.6f, 9.5f)
                lineTo(16.3f, 13.7f)
                lineTo(17.3f, 19.6f)
                lineTo(12f, 16.8f)
                lineTo(6.7f, 19.6f)
                lineTo(7.7f, 13.7f)
                lineTo(3.4f, 9.5f)
                lineTo(9.3f, 8.7f)
                close()
            }
        }.build()
    }

    val BookmarksList: ImageVector by lazy {
        strokeIcon("AsmoBookmarksList") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 4.5f)
                horizontalLineTo(17.5f)
                arcToRelative(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 1f, 1f)
                verticalLineTo(19.5f)
                lineTo(12f, 15.2f)
                lineTo(5.5f, 19.5f)
                verticalLineTo(5.5f)
                arcToRelative(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 1f, -1f)
                close()
            }
        }
    }

    val SettingsGear: ImageVector by lazy {
        strokeIcon("AsmoSettingsGear") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 8.8f)
                arcToRelative(3.2f, 3.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 6.4f)
                arcToRelative(3.2f, 3.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, -6.4f)
                moveTo(12f, 3.5f)
                verticalLineTo(5.3f)
                moveTo(12f, 18.7f)
                verticalLineTo(20.5f)
                moveTo(3.5f, 12f)
                horizontalLineTo(5.3f)
                moveTo(18.7f, 12f)
                horizontalLineTo(20.5f)
                moveTo(6f, 6f)
                lineTo(7.3f, 7.3f)
                moveTo(16.7f, 16.7f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(16.7f, 7.3f)
                moveTo(7.3f, 16.7f)
                lineTo(6f, 18f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        strokeIcon("AsmoMinus") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6f, 12f)
                horizontalLineTo(18f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("AsmoShield") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(11.5f)
                curveTo(19f, 16.2f, 16f, 19.6f, 12f, 21f)
                curveTo(8f, 19.6f, 5f, 16.2f, 5f, 11.5f)
                verticalLineTo(6f)
                close()
                moveTo(9.5f, 12.2f)
                lineTo(11.3f, 14f)
                lineTo(14.8f, 10f)
            }
        }
    }

    private inline fun strokeIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()
    }
}

@Composable
fun GeometricProfileIcon(
    iconKey: ProfileIconKey,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val minDim = size.minDimension
        val center = Offset(size.width / 2f, size.height / 2f)
        val strokePx = (minDim * 0.14f).coerceAtLeast(1.8f)

        when (iconKey) {
            ProfileIconKey.CIRCLE -> {
                drawCircle(
                    color = tint,
                    radius = minDim * 0.34f,
                    center = center,
                )
            }

            ProfileIconKey.RING -> {
                drawCircle(
                    color = tint,
                    radius = minDim * 0.36f,
                    center = center,
                    style = Stroke(width = strokePx),
                )
                drawCircle(
                    color = tint,
                    radius = minDim * 0.14f,
                    center = center,
                )
            }

            ProfileIconKey.DIAMOND -> {
                val r = minDim * 0.40f
                val path = Path().apply {
                    moveTo(center.x, center.y - r)
                    lineTo(center.x + r, center.y)
                    lineTo(center.x, center.y + r)
                    lineTo(center.x - r, center.y)
                    close()
                }
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(width = strokePx, join = StrokeJoin.Round),
                )
            }

            ProfileIconKey.SQUARE -> {
                val side = minDim * 0.66f
                val topLeft = Offset(center.x - side / 2f, center.y - side / 2f)
                val corner = CornerRadius(minDim * 0.16f, minDim * 0.16f)
                drawRoundRect(
                    color = tint,
                    topLeft = topLeft,
                    size = Size(side, side),
                    cornerRadius = corner,
                    style = Stroke(width = strokePx),
                )
            }

            ProfileIconKey.TRIANGLE -> {
                val r = minDim * 0.41f
                val path = Path().apply {
                    moveTo(center.x, center.y - r * 0.92f)
                    lineTo(center.x + r * 0.92f, center.y + r * 0.78f)
                    lineTo(center.x - r * 0.92f, center.y + r * 0.78f)
                    close()
                }
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(width = strokePx, join = StrokeJoin.Round),
                )
            }

            ProfileIconKey.HEXAGON -> {
                val r = minDim * 0.41f
                val path = Path()
                for (i in 0 until 6) {
                    val angle = (-90.0 + i * 60.0) * PI / 180.0
                    val x = center.x + (r * cos(angle)).toFloat()
                    val y = center.y + (r * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(width = strokePx, join = StrokeJoin.Round),
                )
            }

            ProfileIconKey.CROSS -> {
                val arm = minDim * 0.36f
                drawLine(
                    color = tint,
                    start = Offset(center.x, center.y - arm),
                    end = Offset(center.x, center.y + arm),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(center.x - arm, center.y),
                    end = Offset(center.x + arm, center.y),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
            }

            ProfileIconKey.ORBIT -> {
                val outerR = minDim * 0.37f
                drawArc(
                    color = tint,
                    startAngle = 25f,
                    sweepAngle = 225f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
                drawCircle(
                    color = tint,
                    radius = minDim * 0.14f,
                    center = center,
                )
                val dotAngle = -42.0 * PI / 180.0
                drawCircle(
                    color = tint,
                    radius = minDim * 0.095f,
                    center = Offset(
                        center.x + (outerR * cos(dotAngle)).toFloat(),
                        center.y + (outerR * sin(dotAngle)).toFloat(),
                    ),
                )
            }
        }
    }
}
