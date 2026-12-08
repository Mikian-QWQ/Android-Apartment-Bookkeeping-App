package com.aptledger.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val AptLedgerLightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = OnPrimaryWhite,
    primaryContainer = PrimaryContainerBlue,
    onPrimaryContainer = OnPrimaryContainerBlue,
    secondary = SecondaryTeal,
    onSecondary = OnSecondaryWhite,
    secondaryContainer = SecondaryContainerTeal,
    onSecondaryContainer = OnSecondaryContainerTeal,
    tertiary = TertiarySlate,
    tertiaryContainer = TertiaryContainerSlate,
    background = BackgroundSlate,
    onBackground = OnSurfaceDark,
    surface = SurfaceWhite,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantSlate,
    onSurfaceVariant = OnSurfaceMuted,
    outline = OutlineSlate,
    error = StatusDangerRed,
    errorContainer = StatusDangerBg,
    onError = OnPrimaryWhite,
    onErrorContainer = StatusDangerRed
)

@Composable
fun AptLedgerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AptLedgerLightColorScheme,
        typography = AptLedgerTypography,
        content = content
    )
}
