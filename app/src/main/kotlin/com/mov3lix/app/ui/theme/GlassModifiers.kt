package com.mov3lix.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

data class GlassConfig(
    val enabled: Boolean = true,
    val isDark: Boolean = true
)

val LocalGlassConfig = compositionLocalOf { GlassConfig() }

@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    alphaTop: Float = 0.68f,
    alphaBottom: Float = 0.46f
): Modifier {
    val glass = LocalGlassConfig.current
    if (!glass.enabled) {
        return this
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
    }

    val topFill = if (glass.isDark) {
        Color(0xFF282D3D).copy(alpha = alphaTop)
    } else {
        Color.White.copy(alpha = 0.78f)
    }
    val bottomFill = if (glass.isDark) {
        Color(0xFF171A24).copy(alpha = alphaBottom)
    } else {
        Color(0xFFF2F5FA).copy(alpha = 0.62f)
    }

    val borderBrush = if (glass.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.16f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                Color.White.copy(alpha = 0.35f)
            )
        )
    }

    return this
        .clip(shape)
        .background(Brush.verticalGradient(colors = listOf(topFill, bottomFill)))
        .border(width = 0.85.dp, brush = borderBrush, shape = shape)
}

@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassConfig.current
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val background = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
    ) {
        if (glass.enabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = if (glass.isDark) 0.18f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.12f),
                        radius = size.maxDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.12f),
                    radius = size.maxDimension * 0.55f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tertiary.copy(alpha = if (glass.isDark) 0.14f else 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.78f),
                        radius = size.maxDimension * 0.52f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.78f),
                    radius = size.maxDimension * 0.52f
                )
            }
        }
        content()
    }
}
