package com.samyukthayoga.studio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StatusGoldFallback = StatusWarning

private val SamyukthaLightColorScheme = lightColorScheme(
    primary = SagePrimary,
    onPrimary = WarmSurface,
    primaryContainer = SageSoft,
    onPrimaryContainer = SageDeep,
    secondary = TerracottaPrimary,
    onSecondary = WarmSurface,
    secondaryContainer = TerracottaSoft,
    onSecondaryContainer = TerracottaBurnt,
    tertiary = StatusGoldFallback,
    background = WarmCreamBg,
    onBackground = InkPrimary,
    surface = WarmSurface,
    onSurface = InkPrimary,
    surfaceVariant = WarmSurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    outline = WarmBorder,
    error = StatusDanger,
    onError = WarmSurface,
    errorContainer = StatusDangerBg,
    onErrorContainer = StatusDanger
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun SamyukthaYogaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SamyukthaLightColorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
