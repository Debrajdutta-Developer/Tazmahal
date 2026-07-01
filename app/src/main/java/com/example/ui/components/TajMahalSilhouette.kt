package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun TajMahalSilhouette(
    modifier: Modifier = Modifier,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
    ) {
        val w = size.width
        val h = size.height

        // Background sunset glow gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    secondaryColor.copy(alpha = 0.12f),
                    primaryColor.copy(alpha = 0.01f)
                )
            )
        )

        val silhouettePath = Path().apply {
            val groundY = h * 0.85f
            val baseW = w * 0.55f
            val baseX = (w - baseW) / 2f
            val baseH = h * 0.32f
            val baseTopY = groundY - baseH

            // 1. Left Minaret
            val minX1 = w * 0.12f
            val minW = w * 0.025f
            moveTo(minX1, groundY)
            lineTo(minX1, groundY - h * 0.62f) // Shaft
            lineTo(minX1 - minW * 0.3f, groundY - h * 0.62f) // Cap base
            lineTo(minX1 + minW * 0.5f, groundY - h * 0.68f) // Cap top point
            lineTo(minX1 + minW * 1.3f, groundY - h * 0.62f) // Cap right base
            lineTo(minX1 + minW, groundY - h * 0.62f)
            lineTo(minX1 + minW, groundY)

            // 2. Connector to main building
            lineTo(baseX, groundY)

            // 3. Main building base
            lineTo(baseX, baseTopY)

            // Left small dome (Chhatri)
            val leftChhatriX = baseX + baseW * 0.16f
            val chhatriW = baseW * 0.10f
            lineTo(leftChhatriX, baseTopY)
            lineTo(leftChhatriX, baseTopY - h * 0.10f)
            // Dome curve
            quadraticTo(
                leftChhatriX + chhatriW / 2f, baseTopY - h * 0.18f,
                leftChhatriX + chhatriW, baseTopY - h * 0.10f
            )
            lineTo(leftChhatriX + chhatriW, baseTopY)

            // 4. Center main onion dome
            val domeStartX = baseX + baseW * 0.38f
            val domeEndX = baseX + baseW * 0.62f
            val domeW = domeEndX - domeStartX
            val domeBaseY = baseTopY - h * 0.04f
            
            lineTo(domeStartX, baseTopY)
            lineTo(domeStartX, domeBaseY)
            
            // Onion curve: flares out slightly, then rounds up to a sharp peak
            val domePeakX = w / 2f
            val domePeakY = baseTopY - h * 0.40f
            
            // Left onion flare
            cubicTo(
                domeStartX - domeW * 0.10f, domeBaseY - h * 0.13f,
                domeStartX + domeW * 0.08f, domeBaseY - h * 0.30f,
                domePeakX, domePeakY
            )
            // Right onion flare
            cubicTo(
                domeEndX - domeW * 0.08f, domeBaseY - h * 0.30f,
                domeEndX + domeW * 0.10f, domeBaseY - h * 0.13f,
                domeEndX, domeBaseY
            )
            
            lineTo(domeEndX, baseTopY)

            // Right small dome (Chhatri)
            val rightChhatriX = baseX + baseW * 0.74f
            lineTo(rightChhatriX, baseTopY)
            lineTo(rightChhatriX, baseTopY - h * 0.10f)
            quadraticTo(
                rightChhatriX + chhatriW / 2f, baseTopY - h * 0.18f,
                rightChhatriX + chhatriW, baseTopY - h * 0.10f
            )
            lineTo(rightChhatriX + chhatriW, baseTopY)

            // Main Building right edge
            lineTo(baseX + baseW, baseTopY)
            lineTo(baseX + baseW, groundY)

            // 5. Right Minaret
            val minX2 = w * 0.85f
            lineTo(minX2, groundY)
            lineTo(minX2, groundY - h * 0.62f)
            lineTo(minX2 - minW * 0.3f, groundY - h * 0.62f)
            lineTo(minX2 + minW * 0.5f, groundY - h * 0.68f)
            lineTo(minX2 + minW * 1.3f, groundY - h * 0.62f)
            lineTo(minX2 + minW, groundY - h * 0.62f)
            lineTo(minX2 + minW, groundY)

            close()
        }

        // Draw filled silhouette
        drawPath(
            path = silhouettePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.35f),
                    primaryColor.copy(alpha = 0.05f)
                )
            )
        )

        // Draw outline path
        drawPath(
            path = silhouettePath,
            color = primaryColor.copy(alpha = 0.5f),
            style = Stroke(width = 2.dp.toPx())
        )

        // Draw main portal iwan arch in the center
        val baseW = w * 0.55f
        val archW = baseW * 0.25f
        val archX = w / 2f - archW / 2f
        val archH = h * 0.20f
        val archY = h * 0.85f - archH

        val archPath = Path().apply {
            moveTo(archX, h * 0.85f)
            lineTo(archX, archY)
            // Mughal arch top
            cubicTo(
                archX, archY - archH * 0.15f,
                archX + archW, archY - archH * 0.15f,
                archX + archW, archY
            )
            lineTo(archX + archW, h * 0.85f)
        }

        drawPath(
            path = archPath,
            color = primaryColor.copy(alpha = 0.45f),
            style = Stroke(width = 1.5f.dp.toPx())
        )

        // Reflecting pool line
        drawLine(
            color = secondaryColor.copy(alpha = 0.4f),
            start = Offset(0f, h * 0.85f),
            end = Offset(w, h * 0.85f),
            strokeWidth = 2.dp.toPx()
        )

        // Decorative reflection ripples in foreground
        drawLine(
            color = primaryColor.copy(alpha = 0.12f),
            start = Offset(w * 0.35f, h * 0.90f),
            end = Offset(w * 0.65f, h * 0.90f),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = primaryColor.copy(alpha = 0.08f),
            start = Offset(w * 0.42f, h * 0.94f),
            end = Offset(w * 0.58f, h * 0.94f),
            strokeWidth = 1.dp.toPx()
        )
    }
}
