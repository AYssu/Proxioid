package com.proxioid.app.plugins.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val FrpIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Frp",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 1024f,
        viewportHeight = 1024f,
    ).apply {
        group(scaleY = -1f, translationY = 1024f) {
            // All subpaths in one path — circle + inner cutouts, EvenOdd fill
            path(
                fill = SolidColor(Color(0xFF5EC064)),
                pathFillType = PathFillType.EvenOdd,
            ) {
                // --- Subpath 1: circle ---
                moveTo(512f, 1024f)
                arcTo(512f, 512f, 0f, true, false, 0f, 512f)
                arcTo(512f, 512f, 0f, false, false, 512f, 1024f)
                close()

                // --- Subpath 2: inner abstract shape (relative moveto from circle start) ---
                // SVG: m131.2-719.36 => from (512,1024) => (643.2, 304.64)
                moveTo(643.2f, 304.64f)
                // c-31.147-50.347 -133.547-59.093 -194.347-64
                curveTo(612.053f, 254.293f, 509.653f, 245.547f, 448.853f, 240.64f)
                // l-15.573-1.493
                lineTo(433.28f, 239.147f)
                // h22.827
                horizontalLineTo(456.107f)
                // c87.68-3.414 357.76-13.654 378.88 85.333
                curveTo(543.787f, 235.733f, 813.867f, 225.493f, 834.987f, 324.48f)
                // a142.72 142.72 0 0 1 -10.454 86.613
                arcTo(142.72f, 142.72f, 0f, false, true, 824.533f, 411.093f)
                // H638.08
                horizontalLineTo(638.08f)
                // c0-4.053 2.133-8.533 3.413-13.653
                curveTo(638.08f, 407.04f, 640.213f, 402.56f, 641.493f, 397.44f)
                // 7.467-28.587 17.707-66.987 1.707-92.8
                curveTo(648.96f, 368.853f, 659.2f, 330.453f, 643.2f, 304.64f)
                close()

                // --- Subpath 3: person shape ---
                // SVG: M178.56 792.96
                moveTo(178.56f, 792.96f)
                // l236.373-527.573
                lineTo(414.933f, 265.387f)
                // s54.614 2.773 89.174 7.893  (smooth cubic, prev=non-cubic => cp1=current)
                curveTo(414.933f, 265.387f, 469.547f, 268.16f, 504.107f, 273.28f)
                // a197.973 197.973 0 0 1 81.493 25.387
                arcTo(197.973f, 197.973f, 0f, false, true, 585.6f, 298.667f)
                // l-68.267 152.106
                lineTo(517.333f, 450.773f)
                // h104.96
                horizontalLineTo(622.293f)
                // l-55.253 126.08
                lineTo(567.04f, 576.853f)
                // h-102.4
                horizontalLineTo(464.64f)
                // L367.573 792.96
                lineTo(367.573f, 792.96f)
                close()
            }
        }
    }.build()
}
