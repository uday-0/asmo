package com.asmo.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.asmo.browser.engine.ProfileIconKey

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

    val LockClosed: ImageVector by lazy {
        strokeIcon("AsmoLockClosed") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 11f)
                horizontalLineTo(17.5f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, 1.8f, 1.8f)
                verticalLineTo(19f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, -1.8f, 1.8f)
                horizontalLineTo(6.5f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, -1.8f, -1.8f)
                verticalLineTo(12.8f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, 1.8f, -1.8f)
                close()
                moveTo(8.5f, 11f)
                verticalLineTo(7.8f)
                arcToRelative(3.5f, 3.5f, 0f, false, true, 7f, 0f)
                verticalLineTo(11f)
            }
        }
    }

    val ShieldAlert: ImageVector by lazy {
        strokeIcon("AsmoShieldAlert") {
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
                moveTo(12f, 8.5f)
                verticalLineTo(12.5f)
                moveTo(12f, 15.8f)
                verticalLineTo(16f)
            }
        }
    }

    val VideoPlay: ImageVector by lazy {
        strokeIcon("AsmoVideoPlay") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 6.2f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, 2.2f, -2.2f)
                horizontalLineTo(17.8f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, 2.2f, 2.2f)
                verticalLineTo(17.8f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, 2.2f)
                horizontalLineTo(6.2f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, -2.2f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(10f, 8.6f)
                lineTo(16f, 12f)
                lineTo(10f, 15.4f)
                close()
            }
        }
    }

    val Play: ImageVector by lazy {
        ImageVector.Builder(
            name = "AsmoPlay",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.5f, 5.2f)
                lineTo(19f, 12f)
                lineTo(7.5f, 18.8f)
                close()
            }
        }.build()
    }

    val Pause: ImageVector by lazy {
        ImageVector.Builder(
            name = "AsmoPause",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7f, 5.5f)
                horizontalLineTo(10.2f)
                verticalLineTo(18.5f)
                horizontalLineTo(7f)
                close()
                moveTo(13.8f, 5.5f)
                horizontalLineTo(17f)
                verticalLineTo(18.5f)
                horizontalLineTo(13.8f)
                close()
            }
        }.build()
    }

    val PipWindow: ImageVector by lazy {
        strokeIcon("AsmoPip") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.5f, 6.2f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, 1.8f, -1.8f)
                horizontalLineTo(18.7f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, 1.8f, 1.8f)
                verticalLineTo(17.8f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, -1.8f, 1.8f)
                horizontalLineTo(5.3f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, -1.8f, -1.8f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(11.5f, 11.5f)
                horizontalLineTo(18f)
                verticalLineTo(16.8f)
                horizontalLineTo(11.5f)
                close()
            }
        }
    }

    val RotateScreen: ImageVector by lazy {
        strokeIcon("AsmoRotateScreen") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(17f, 15.5f)
                arcToRelative(6.5f, 6.5f, 0f, true, true, -1.6f, -8.3f)
                moveTo(17.5f, 4.5f)
                verticalLineTo(8.5f)
                horizontalLineTo(13.5f)
            }
        }
    }

    val AspectExpand: ImageVector by lazy {
        strokeIcon("AsmoAspectExpand") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 9f)
                verticalLineTo(5.5f)
                horizontalLineTo(8f)
                moveTo(16f, 5.5f)
                horizontalLineTo(19.5f)
                verticalLineTo(9f)
                moveTo(19.5f, 15f)
                verticalLineTo(18.5f)
                horizontalLineTo(16f)
                moveTo(8f, 18.5f)
                horizontalLineTo(4.5f)
                verticalLineTo(15f)
            }
        }
    }

    val VolumeHigh: ImageVector by lazy {
        strokeIcon("AsmoVolumeHigh") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 9.5f)
                horizontalLineTo(8f)
                lineTo(12.5f, 6f)
                verticalLineTo(18f)
                lineTo(8f, 14.5f)
                horizontalLineTo(4.5f)
                close()
                moveTo(16f, 9f)
                arcToRelative(4.2f, 4.2f, 0f, false, true, 0f, 6f)
                moveTo(18.5f, 6.8f)
                arcToRelative(7.2f, 7.2f, 0f, false, true, 0f, 10.4f)
            }
        }
    }

    val VolumeMuted: ImageVector by lazy {
        strokeIcon("AsmoVolumeMuted") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 9.5f)
                horizontalLineTo(8f)
                lineTo(12.5f, 6f)
                verticalLineTo(18f)
                lineTo(8f, 14.5f)
                horizontalLineTo(4.5f)
                close()
                moveTo(15.5f, 9.5f)
                lineTo(20f, 14.5f)
                moveTo(20f, 9.5f)
                lineTo(15.5f, 14.5f)
            }
        }
    }

    val BrightnessSun: ImageVector by lazy {
        strokeIcon("AsmoSun") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(16f, 12f)
                arcToRelative(4f, 4f, 0f, true, false, -8f, 0f)
                arcToRelative(4f, 4f, 0f, true, false, 8f, 0f)
                moveTo(12f, 3.5f)
                verticalLineTo(5.2f)
                moveTo(12f, 18.8f)
                verticalLineTo(20.5f)
                moveTo(3.5f, 12f)
                horizontalLineTo(5.2f)
                moveTo(18.8f, 12f)
                horizontalLineTo(20.5f)
                moveTo(6f, 6f)
                lineTo(7.2f, 7.2f)
                moveTo(16.8f, 16.8f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(16.8f, 7.2f)
                moveTo(7.2f, 16.8f)
                lineTo(6f, 18f)
            }
        }
    }

    val ExternalLink: ImageVector by lazy {
        strokeIcon("AsmoExternalLink") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(14f, 5f)
                horizontalLineTo(19f)
                verticalLineTo(10f)
                moveTo(19f, 5f)
                lineTo(11.5f, 12.5f)
                moveTo(10f, 6.5f)
                horizontalLineTo(6.8f)
                arcToRelative(2f, 2f, 0f, false, false, -2f, 2f)
                verticalLineTo(17.2f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
                horizontalLineTo(15.5f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, -2f)
                verticalLineTo(14f)
            }
        }
    }

    // 10 iOS / SF-Symbols-inspired profile icons
    val ProfilePerson: ImageVector by lazy {
        strokeIcon("ProfilePerson") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 11.2f)
                arcToRelative(3.4f, 3.4f, 0f, true, false, 0f, -6.8f)
                arcToRelative(3.4f, 3.4f, 0f, true, false, 0f, 6.8f)
                close()
                moveTo(5.6f, 19.2f)
                curveTo(5.6f, 15.6f, 8.4f, 13.4f, 12f, 13.4f)
                curveTo(15.6f, 13.4f, 18.4f, 15.6f, 18.4f, 19.2f)
                close()
            }
        }
    }

    val ProfileBriefcase: ImageVector by lazy {
        strokeIcon("ProfileBriefcase") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 8.5f)
                horizontalLineTo(20f)
                verticalLineTo(18.5f)
                horizontalLineTo(4f)
                close()
                moveTo(9f, 8.5f)
                verticalLineTo(6f)
                horizontalLineTo(15f)
                verticalLineTo(8.5f)
                moveTo(4f, 12.5f)
                horizontalLineTo(20f)
            }
        }
    }

    val ProfileGradCap: ImageVector by lazy {
        strokeIcon("ProfileGradCap") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 5.5f)
                lineTo(21f, 10f)
                lineTo(12f, 14.5f)
                lineTo(3f, 10f)
                close()
                moveTo(6.5f, 12f)
                verticalLineTo(16.5f)
                curveTo(8.2f, 18.2f, 15.8f, 18.2f, 17.5f, 16.5f)
                verticalLineTo(12f)
                moveTo(20.5f, 10.5f)
                verticalLineTo(15.5f)
            }
        }
    }

    val ProfileRocket: ImageVector by lazy {
        strokeIcon("ProfileRocket") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(14.5f, 4.5f)
                curveTo(17.5f, 4.5f, 19.5f, 6.5f, 19.5f, 9.5f)
                curveTo(19.5f, 13.5f, 15f, 16.5f, 11.5f, 17.5f)
                lineTo(6.5f, 12.5f)
                curveTo(7.5f, 9f, 10.5f, 4.5f, 14.5f, 4.5f)
                close()
                moveTo(7.5f, 16.5f)
                lineTo(5f, 19f)
            }
        }
    }

    val ProfileSparkles: ImageVector by lazy {
        strokeIcon("ProfileSparkles") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11f, 4f)
                lineTo(12.8f, 9.2f)
                lineTo(18f, 11f)
                lineTo(12.8f, 12.8f)
                lineTo(11f, 18f)
                lineTo(9.2f, 12.8f)
                lineTo(4f, 11f)
                lineTo(9.2f, 9.2f)
                close()
                moveTo(17.5f, 15f)
                lineTo(18.3f, 17.2f)
                lineTo(20.5f, 18f)
                lineTo(18.3f, 18.8f)
                lineTo(17.5f, 21f)
                lineTo(16.7f, 18.8f)
                lineTo(14.5f, 18f)
                lineTo(16.7f, 17.2f)
                close()
            }
        }
    }

    val ProfileGamepad: ImageVector by lazy {
        strokeIcon("ProfileGamepad") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 8.5f)
                horizontalLineTo(17.5f)
                curveTo(19.8f, 8.5f, 21f, 11f, 20.5f, 14.5f)
                curveTo(20f, 17f, 18f, 17.5f, 16.5f, 15.8f)
                lineTo(15f, 14.2f)
                horizontalLineTo(9f)
                lineTo(7.5f, 15.8f)
                curveTo(6f, 17.5f, 4f, 17f, 3.5f, 14.5f)
                curveTo(3f, 11f, 4.2f, 8.5f, 6.5f, 8.5f)
                close()
                moveTo(7.5f, 10.5f)
                verticalLineTo(13f)
                moveTo(6.2f, 11.7f)
                horizontalLineTo(8.8f)
                moveTo(15.5f, 11.4f)
                horizontalLineTo(15.7f)
                moveTo(17.2f, 12.5f)
                horizontalLineTo(17.4f)
            }
        }
    }

    val ProfileCode: ImageVector by lazy {
        strokeIcon("ProfileCode") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8.5f, 7.5f)
                lineTo(4f, 12f)
                lineTo(8.5f, 16.5f)
                moveTo(15.5f, 7.5f)
                lineTo(20f, 12f)
                lineTo(15.5f, 16.5f)
                moveTo(13.2f, 6.5f)
                lineTo(10.8f, 17.5f)
            }
        }
    }

    val ProfileHeart: ImageVector by lazy {
        ImageVector.Builder(
            name = "ProfileHeart",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 19.6f)
                curveTo(12f, 19.6f, 4.5f, 14.8f, 4.5f, 9.6f)
                curveTo(4.5f, 7f, 6.6f, 5f, 9.1f, 5f)
                curveTo(10.6f, 5f, 11.5f, 5.8f, 12f, 6.7f)
                curveTo(12.5f, 5.8f, 13.4f, 5f, 14.9f, 5f)
                curveTo(17.4f, 5f, 19.5f, 7f, 19.5f, 9.6f)
                curveTo(19.5f, 14.8f, 12f, 19.6f, 12f, 19.6f)
                close()
            }
        }.build()
    }

    val History: ImageVector by lazy {
        strokeIcon("AsmoHistory") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 12f)
                arcToRelative(7.5f, 7.5f, 0f, true, false, 2.2f, -5.3f)
                moveTo(4.5f, 5.2f)
                verticalLineTo(9f)
                horizontalLineTo(8.3f)
                moveTo(12f, 8f)
                verticalLineTo(12.2f)
                lineTo(14.8f, 13.8f)
            }
        }
    }

    val Download: ImageVector by lazy {
        strokeIcon("AsmoDownload") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 4.5f)
                verticalLineTo(14.5f)
                moveTo(8f, 10.8f)
                lineTo(12f, 14.8f)
                lineTo(16f, 10.8f)
                moveTo(5f, 18.5f)
                horizontalLineTo(19f)
            }
        }
    }

    val FindInPage: ImageVector by lazy {
        strokeIcon("AsmoFindInPage") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 3.8f)
                horizontalLineTo(13.8f)
                lineTo(17.5f, 7.5f)
                verticalLineTo(19.5f)
                arcToRelative(1f, 1f, 0f, false, true, -1f, 1f)
                horizontalLineTo(6.5f)
                arcToRelative(1f, 1f, 0f, false, true, -1f, -1f)
                verticalLineTo(4.8f)
                arcToRelative(1f, 1f, 0f, false, true, 1f, -1f)
                close()
                moveTo(11f, 10.8f)
                arcToRelative(2.6f, 2.6f, 0f, true, false, 0f, 5.2f)
                arcToRelative(2.6f, 2.6f, 0f, true, false, 0f, -5.2f)
                moveTo(13f, 15.4f)
                lineTo(15.2f, 17.6f)
            }
        }
    }

    val OpenInNewTab: ImageVector by lazy {
        strokeIcon("AsmoOpenInNewTab") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 5f)
                horizontalLineTo(5.8f)
                arcToRelative(1.3f, 1.3f, 0f, false, false, -1.3f, 1.3f)
                verticalLineTo(18.2f)
                arcToRelative(1.3f, 1.3f, 0f, false, false, 1.3f, 1.3f)
                horizontalLineTo(17.7f)
                arcToRelative(1.3f, 1.3f, 0f, false, false, 1.3f, -1.3f)
                verticalLineTo(15f)
                moveTo(13.5f, 4.5f)
                horizontalLineTo(19.5f)
                verticalLineTo(10.5f)
                moveTo(19.2f, 4.8f)
                lineTo(11f, 13f)
            }
        }
    }

    val Pencil: ImageVector by lazy {
        strokeIcon("AsmoPencil") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15.2f, 4.8f)
                lineTo(19.2f, 8.8f)
                lineTo(8.6f, 19.4f)
                horizontalLineTo(4.6f)
                verticalLineTo(15.4f)
                close()
                moveTo(13.1f, 6.9f)
                lineTo(17.1f, 10.9f)
            }
        }
    }

    val CopyLink: ImageVector by lazy {
        strokeIcon("AsmoCopyLink") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 9f)
                horizontalLineTo(18.2f)
                arcToRelative(1.3f, 1.3f, 0f, false, true, 1.3f, 1.3f)
                verticalLineTo(18.7f)
                arcToRelative(1.3f, 1.3f, 0f, false, true, -1.3f, 1.3f)
                horizontalLineTo(9f)
                arcToRelative(1.3f, 1.3f, 0f, false, true, -1.3f, -1.3f)
                verticalLineTo(10.3f)
                arcToRelative(1.3f, 1.3f, 0f, false, true, 1.3f, -1.3f)
                close()
                moveTo(15f, 6f)
                verticalLineTo(5.3f)
                arcToRelative(1.3f, 1.3f, 0f, false, false, -1.3f, -1.3f)
                horizontalLineTo(5.8f)
                arcToRelative(1.3f, 1.3f, 0f, false, false, -1.3f, 1.3f)
                verticalLineTo(13.7f)
                arcToRelative(1.3f, 1.3f, 0f, false, false, 1.3f, 1.3f)
                horizontalLineTo(6.5f)
            }
        }
    }

    fun profileVector(iconKey: ProfileIconKey): ImageVector = when (iconKey) {
        ProfileIconKey.PERSON -> ProfilePerson
        ProfileIconKey.BRIEFCASE -> ProfileBriefcase
        ProfileIconKey.GRAD_CAP -> ProfileGradCap
        ProfileIconKey.GLOBE -> Globe
        ProfileIconKey.ROCKET -> ProfileRocket
        ProfileIconKey.STAR -> StarFilled
        ProfileIconKey.SPARKLES -> ProfileSparkles
        ProfileIconKey.GAMEPAD -> ProfileGamepad
        ProfileIconKey.CODE -> ProfileCode
        ProfileIconKey.HEART -> ProfileHeart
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
fun ProfileBadgeIcon(
    iconKey: ProfileIconKey,
    accentTint: Long,
    badgeSize: Dp = 28.dp,
    iconSize: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    // Cohesive Monochrome Asmo neutral charcoal/slate badge for clean visual harmony.
    val baseColor = Color(accentTint)
    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        baseColor.copy(alpha = 0.90f),
                        baseColor,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = AsmoIcons.profileVector(iconKey),
            contentDescription = iconKey.label,
            tint = Color.White,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun GeometricProfileIcon(
    iconKey: ProfileIconKey,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = AsmoIcons.profileVector(iconKey),
        contentDescription = iconKey.label,
        tint = tint,
        modifier = modifier,
    )
}
