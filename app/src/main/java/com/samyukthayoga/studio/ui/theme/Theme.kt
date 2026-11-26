package com.samyukthayoga.studio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SamyukthaLightColorScheme = lightColorScheme(
    primary = BookTrialClay,
    onPrimary = BookTrialOnClay,
    primaryContainer = BookTrialClaySoft,
    onPrimaryContainer = BookTrialClayDark,
    secondary = BookTrialOlive,
    onSecondary = BookTrialOnClay,
    secondaryContainer = BookTrialOliveSoft,
    onSecondaryContainer = SageDeep,
    tertiary = BookTrialClayDark,
    background = BookTrialCream,
    onBackground = BookTrialInk,
    surface = BookTrialCardSurface,
    onSurface = BookTrialInk,
    surfaceVariant = BookTrialInputSurface,
    onSurfaceVariant = BookTrialInkSoft,
    outline = BookTrialBorder,
    error = BookTrialError,
    onError = BookTrialOnClay,
    errorContainer = StatusDangerBg,
    onErrorContainer = BookTrialError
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
