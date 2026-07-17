package com.proxioid.app.plugins.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val AddIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Add",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 1024f,
        viewportHeight = 1024f,
    ).apply {
        path(
            fill = SolidColor(Color(0xFF39B54A)),
            pathFillType = PathFillType.EvenOdd,
        ) {
            // Circle
            moveTo(522.8f, 113.2f)
            curveTo(296.6f, 113.2f, 113.2f, 296.6f, 113.2f, 522.8f)
            curveTo(113.2f, 749.0f, 296.6f, 932.4f, 522.8f, 932.4f)
            curveTo(749.0f, 932.4f, 932.4f, 749.0f, 932.4f, 522.8f)
            curveTo(932.3f, 296.6f, 749.0f, 113.2f, 522.8f, 113.2f)
            close()

            // Plus shape
            moveTo(671.2f, 625.2f)
            curveTo(671.2f, 637.4f, 666.3f, 649.1f, 657.7f, 657.8f)
            curveTo(649.1f, 666.4f, 637.3f, 671.3f, 625.1f, 671.3f)
            horizontalLineTo(420.3f)
            curveTo(408.1f, 671.3f, 396.4f, 666.4f, 387.7f, 657.8f)
            curveTo(379.1f, 649.2f, 374.2f, 637.4f, 374.2f, 625.2f)
            verticalLineTo(420.4f)
            curveTo(374.2f, 408.2f, 379.1f, 396.5f, 387.7f, 387.8f)
            curveTo(396.3f, 379.2f, 408.1f, 374.3f, 420.3f, 374.3f)
            horizontalLineTo(625.1f)
            curveTo(637.3f, 374.3f, 649f, 379.2f, 657.6f, 387.8f)
            curveTo(666.2f, 396.4f, 671.1f, 408.2f, 671.1f, 420.4f)
            verticalLineTo(625.2f)
            close()
        }
    }.build()
}
