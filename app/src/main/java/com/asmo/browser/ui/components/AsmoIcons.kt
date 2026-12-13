package com.asmo.browser.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.asmo.browser.engine.ProfileIconKey

object AsmoIcons {

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("AsmoChevronLeft") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15f, 5.5f)
                lineTo(8.5f, 12f)
                lineTo(15f, 18.5f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("AsmoChevronRight") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 5.5f)
                lineTo(15.5f, 12f)
                lineTo(9f, 18.5f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("AsmoChevronDown") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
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
                strokeLineWidth = 2.4f,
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

    val Person: ImageVector by lazy {
        strokeIcon("AsmoProfilePerson") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 5f)
                arcToRelative(3.2f, 3.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 6.4f)
                arcToRelative(3.2f, 3.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, -6.4f)
                moveTo(5.5f, 19.5f)
                curveTo(5.5f, 15.8f, 8.4f, 13.8f, 12f, 13.8f)
                curveTo(15.6f, 13.8f, 18.5f, 15.8f, 18.5f, 19.5f)
            }
        }
    }

    val Briefcase: ImageVector by lazy {
        strokeIcon("AsmoProfileBriefcase") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 8f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                horizontalLineTo(4f)
                close()
                moveTo(9f, 8f)
                verticalLineTo(5.5f)
                horizontalLineTo(15f)
                verticalLineTo(8f)
                moveTo(4f, 12.5f)
                horizontalLineTo(20f)
            }
        }
    }

    val Phone: ImageVector by lazy {
        strokeIcon("AsmoProfilePhone") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(7.5f, 3.5f)
                horizontalLineTo(16.5f)
                verticalLineTo(20.5f)
                horizontalLineTo(7.5f)
                close()
                moveTo(10.8f, 17.5f)
                horizontalLineTo(13.2f)
            }
        }
    }

    val Building: ImageVector by lazy {
        strokeIcon("AsmoProfileBuilding") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 20f)
                verticalLineTo(4.5f)
                horizontalLineTo(14.5f)
                verticalLineTo(20f)
                moveTo(14.5f, 9.5f)
                horizontalLineTo(18.5f)
                verticalLineTo(20f)
                moveTo(3.5f, 20f)
                horizontalLineTo(20.5f)
                moveTo(8.5f, 8.5f)
                horizontalLineTo(11.5f)
                moveTo(8.5f, 12.5f)
                horizontalLineTo(11.5f)
            }
        }
    }

    val Rocket: ImageVector by lazy {
        strokeIcon("AsmoProfileRocket") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(14.5f, 4f)
                curveTo(17.5f, 4f, 19.5f, 6f, 19.5f, 9f)
                curveTo(19.5f, 13.5f, 15.5f, 16.5f, 12f, 17f)
                lineTo(7f, 12f)
                curveTo(7.5f, 8.5f, 10.5f, 4f, 14.5f, 4f)
                close()
                moveTo(7f, 12f)
                lineTo(4.5f, 13.5f)
                lineTo(10.5f, 19.5f)
                lineTo(12f, 17f)
                moveTo(14.5f, 9.5f)
                arcToRelative(1f, 1f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 0.01f)
            }
        }
    }

    val Star: ImageVector by lazy {
        strokeIcon("AsmoProfileStar") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 4f)
                lineTo(14.4f, 9.1f)
                lineTo(20f, 9.8f)
                lineTo(15.9f, 13.6f)
                lineTo(17f, 19.2f)
                lineTo(12f, 16.5f)
                lineTo(7f, 19.2f)
                lineTo(8.1f, 13.6f)
                lineTo(4f, 9.8f)
                lineTo(9.6f, 9.1f)
                close()
            }
        }
    }

    val Book: ImageVector by lazy {
        strokeIcon("AsmoProfileBook") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 5.5f)
                curveTo(7.5f, 5.5f, 10f, 6.2f, 12f, 7.5f)
                curveTo(14f, 6.2f, 16.5f, 5.5f, 19.5f, 5.5f)
                verticalLineTo(18.5f)
                curveTo(16.5f, 18.5f, 14f, 19.2f, 12f, 20f)
                curveTo(10f, 19.2f, 7.5f, 18.5f, 4.5f, 18.5f)
                close()
                moveTo(12f, 7.5f)
                verticalLineTo(20f)
            }
        }
    }

    val Code: ImageVector by lazy {
        strokeIcon("AsmoProfileCode") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8.5f, 7.5f)
                lineTo(4f, 12f)
                lineTo(8.5f, 16.5f)
                moveTo(15.5f, 7.5f)
                lineTo(20f, 12f)
                lineTo(15.5f, 16.5f)
                moveTo(13.2f, 5.5f)
                lineTo(10.8f, 18.5f)
            }
        }
    }

    fun forProfile(iconKey: ProfileIconKey): ImageVector = when (iconKey) {
        ProfileIconKey.PERSON -> Person
        ProfileIconKey.BRIEFCASE -> Briefcase
        ProfileIconKey.PHONE -> Phone
        ProfileIconKey.BUILDING -> Building
        ProfileIconKey.ROCKET -> Rocket
        ProfileIconKey.STAR -> Star
        ProfileIconKey.BOOK -> Book
        ProfileIconKey.CODE -> Code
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
