package com.proxioid.app.plugins.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val AdbEnhanceIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "AdbEnhance",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 1024f,
        viewportHeight = 1024f,
    ).apply {
        group(scaleY = -1f, translationY = 1024f) {
            // All subpaths in one path — rounded rect + arrow + line, EvenOdd fill
            path(
                fill = SolidColor(Color(0xFF5EC064)),
                pathFillType = PathFillType.EvenOdd,
            ) {
                // --- Subpath 1: rounded rectangle ---
                moveTo(716.8f, 51.2f)
                arcTo(256f, 256f, 0f, false, true, 972.8f, 307.2f)
                verticalLineTo(716.8f)
                arcTo(256f, 256f, 0f, false, true, 716.8f, 972.8f)
                horizontalLineTo(307.2f)
                arcTo(256f, 256f, 0f, false, true, 51.2f, 716.8f)
                verticalLineTo(307.2f)
                arcTo(256f, 256f, 0f, false, true, 307.2f, 51.2f)
                horizontalLineTo(716.8f)
                close()

                // --- Subpath 2: arrow shape ---
                moveTo(299.264f, 266.24f)
                arcTo(57.6f, 57.6f, 0f, false, false, 217.856f, 266.24f)
                lineTo(213.8624f, 270.592f)
                arcTo(57.6f, 57.6f, 0f, false, false, 217.856f, 347.6992f)
                lineTo(405.1968f, 535.04f)
                lineTo(217.8048f, 722.432f)
                arcTo(57.6f, 57.6f, 0f, false, false, 299.264f, 803.84f)
                lineTo(527.36f, 575.744f)
                // c22.528-22.4768 22.528-58.9312 0-81.408
                curveTo(549.888f, 553.2672f, 549.888f, 516.8128f, 527.36f, 494.336f)
                lineTo(299.264f, 266.24f)
                close()

                // --- Subpath 3: horizontal line ---
                // SVG: m489.216 418.56 => from prev close point (299.264,266.24) => (788.48, 684.8)
                moveTo(788.48f, 684.8f)
                // h-230.4
                horizontalLineTo(558.08f)
                // a57.6 57.6 0 0 0 0 115.2
                arcTo(57.6f, 57.6f, 0f, false, false, 558.08f, 800f)
                // h230.4
                horizontalLineTo(788.48f)
                // a57.6 57.6 0 0 0 0-115.2
                arcTo(57.6f, 57.6f, 0f, false, false, 788.48f, 684.8f)
                close()
            }
        }
    }.build()
}
