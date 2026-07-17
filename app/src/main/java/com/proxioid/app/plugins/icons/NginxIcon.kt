package com.proxioid.app.plugins.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val NginxIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Nginx",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 1024f,
        viewportHeight = 1024f,
    ).apply {
        group(scaleY = -1f, translationY = 1024f) {
            path(
                fill = SolidColor(Color(0xFF5EC064)),
                pathFillType = PathFillType.NonZero,
            ) {
                moveTo(512f, 0f)
                lineTo(68.48f, 256f)
                verticalLineTo(768f)
                lineTo(512f, 1024f)
                lineTo(955.52f, 768f)
                verticalLineTo(256f)
                lineTo(512f, 0f)
                close()
                moveTo(768f, 707.84f)
                curveTo(768f, 737.92f, 740.448f, 762.88f, 702.752f, 762.88f)
                curveTo(675.84f, 762.88f, 645.12f, 752f, 625.92f, 728.32f)
                lineTo(369.92f, 423.648f)
                verticalLineTo(707.808f)
                curveTo(369.92f, 738.56f, 345.6f, 762.88f, 315.552f, 762.88f)
                horizontalLineTo(312.32f)
                curveTo(281.568f, 762.88f, 256f, 737.28f, 256f, 707.84f)
                verticalLineTo(316.16f)
                curveTo(256f, 286.08f, 282.88f, 261.12f, 320f, 261.12f)
                curveTo(347.552f, 261.12f, 378.88f, 272f, 398.08f, 295.68f)
                lineTo(652.8f, 600.352f)
                verticalLineTo(316.16f)
                curveTo(652.8f, 285.408f, 678.4f, 261.12f, 708.16f, 261.12f)
                horizontalLineTo(711.36f)
                curveTo(742.08f, 261.12f, 768f, 286.72f, 768f, 316.16f)
                verticalLineTo(707.84f)
                close()
            }
        }
    }.build()
}
