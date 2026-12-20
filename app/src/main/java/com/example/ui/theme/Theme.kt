package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val HisabXLightColorScheme = lightColorScheme(
    primary = PrimaryTeal,
    onPrimary = CardWhite,
    primaryContainer = PrimaryContainerMint,
    onPrimaryContainer = OnPrimaryContainerTeal,
    secondary = IncomeGreen,
    onSecondary = CardWhite,
    secondaryContainer = IncomeSoftBg,
    onSecondaryContainer = TextPrimary,
    tertiary = TransferSlate,
    onTertiary = CardWhite,
    tertiaryContainer = TransferSoftBg,
    onTertiaryContainer = TextPrimary,
    background = BackgroundSurface,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = ColorTokens.SurfaceLow,
    surfaceContainer = SurfaceMuted,
    surfaceContainerHigh = ColorTokens.SurfaceHigh,
    surfaceContainerHighest = BorderSubtle,
    outline = BorderSubtle,
    outlineVariant = DividerSoft,
    error = ExpenseCoral,
    onError = CardWhite,
    errorContainer = ExpenseSoftBg,
    onErrorContainer = TextPrimary
)

private object ColorTokens {
    val SurfaceLow = androidx.compose.ui.graphics.Color(0xFFF3F6F5)
    val SurfaceHigh = androidx.compose.ui.graphics.Color(0xFFE7ECEA)
}

val HisabXShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun HisabXTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = true
                    isAppearanceLightNavigationBars = true
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = HisabXLightColorScheme,
        typography = HisabXTypography,
        shapes = HisabXShapes,
        content = content
    )
}
