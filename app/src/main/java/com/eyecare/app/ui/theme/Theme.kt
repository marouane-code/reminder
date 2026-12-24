package com.eyecare.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.eyecare.app.domain.model.AppTheme
import com.eyecare.app.domain.model.ThemeMode

private data class ThemePalette(
    val primaryLight: Color,
    val onPrimaryLight: Color,
    val primaryContainerLight: Color,
    val onPrimaryContainerLight: Color,
    val secondaryLight: Color,
    val secondaryContainerLight: Color,
    val onSecondaryContainerLight: Color,
    val tertiaryLight: Color,
    val backgroundLight: Color,
    val surfaceVariantLight: Color,
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val primaryContainerDark: Color,
    val onPrimaryContainerDark: Color,
    val secondaryDark: Color,
    val secondaryContainerDark: Color,
    val onSecondaryContainerDark: Color,
    val tertiaryDark: Color,
    val backgroundDark: Color,
    val surfaceDark: Color,
    val surfaceVariantDark: Color
)

private fun paletteFor(appTheme: AppTheme): ThemePalette = when (appTheme) {
    AppTheme.OCEAN_TEAL -> ThemePalette(
        primaryLight = TealPrimaryLight,
        onPrimaryLight = TealOnPrimaryLight,
        primaryContainerLight = TealPrimaryContainerLight,
        onPrimaryContainerLight = TealOnPrimaryContainerLight,
        secondaryLight = SlateSecondaryLight,
        secondaryContainerLight = SlateSecondaryContainerLight,
        onSecondaryContainerLight = SlateOnSecondaryContainerLight,
        tertiaryLight = CoralTertiaryLight,
        backgroundLight = BackgroundLight,
        surfaceVariantLight = SurfaceVariantLight,
        primaryDark = TealPrimaryDark,
        onPrimaryDark = TealOnPrimaryDark,
        primaryContainerDark = TealPrimaryContainerDark,
        onPrimaryContainerDark = TealOnPrimaryContainerDark,
        secondaryDark = SlateSecondaryDark,
        secondaryContainerDark = SlateSecondaryContainerDark,
        onSecondaryContainerDark = SlateOnSecondaryContainerDark,
        tertiaryDark = CoralTertiaryDark,
        backgroundDark = BackgroundDark,
        surfaceDark = SurfaceDark,
        surfaceVariantDark = SurfaceVariantDark
    )
    AppTheme.FOREST_GREEN -> ThemePalette(
        primaryLight = Color(0xFF2E7D32),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFD7F2D9),
        onPrimaryContainerLight = Color(0xFF0A2E0D),
        secondaryLight = Color(0xFF4B6B50),
        secondaryContainerLight = Color(0xFFDCECDD),
        onSecondaryContainerLight = Color(0xFF102814),
        tertiaryLight = Color(0xFFB36B2C),
        backgroundLight = Color(0xFFF5F9F6),
        surfaceVariantLight = Color(0xFFE9F1EB),
        primaryDark = Color(0xFF7AD680),
        onPrimaryDark = Color(0xFF04380A),
        primaryContainerDark = Color(0xFF1B5620),
        onPrimaryContainerDark = Color(0xFFC8F7CB),
        secondaryDark = Color(0xFFA8CCA9),
        secondaryContainerDark = Color(0xFF284B2C),
        onSecondaryContainerDark = Color(0xFFD2EED3),
        tertiaryDark = Color(0xFFF0B47E),
        backgroundDark = Color(0xFF0B140D),
        surfaceDark = Color(0xFF132016),
        surfaceVariantDark = Color(0xFF1E3022)
    )
    AppTheme.MIDNIGHT_BLUE -> ThemePalette(
        primaryLight = Color(0xFF1E56A0),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFD8E6FA),
        onPrimaryContainerLight = Color(0xFF0A2042),
        secondaryLight = Color(0xFF4A6282),
        secondaryContainerLight = Color(0xFFDDE7F4),
        onSecondaryContainerLight = Color(0xFF102238),
        tertiaryLight = Color(0xFF3E838C),
        backgroundLight = Color(0xFFF5F7FB),
        surfaceVariantLight = Color(0xFFE9EEF6),
        primaryDark = Color(0xFF8BB8FF),
        onPrimaryDark = Color(0xFF042654),
        primaryContainerDark = Color(0xFF17407A),
        onPrimaryContainerDark = Color(0xFFD6E6FF),
        secondaryDark = Color(0xFFA9C0DE),
        secondaryContainerDark = Color(0xFF263B57),
        onSecondaryContainerDark = Color(0xFFD6E5F7),
        tertiaryDark = Color(0xFF7DD2DC),
        backgroundDark = Color(0xFF0B101A),
        surfaceDark = Color(0xFF121B29),
        surfaceVariantDark = Color(0xFF1D293D)
    )
    AppTheme.LAVENDER_PURPLE -> ThemePalette(
        primaryLight = Color(0xFF6B4FA2),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFE9DFFA),
        onPrimaryContainerLight = Color(0xFF24114A),
        secondaryLight = Color(0xFF68597A),
        secondaryContainerLight = Color(0xFFECE4F5),
        onSecondaryContainerLight = Color(0xFF231833),
        tertiaryLight = Color(0xFFB45276),
        backgroundLight = Color(0xFFF8F6FB),
        surfaceVariantLight = Color(0xFFEEEAF5),
        primaryDark = Color(0xFFCBB2FF),
        onPrimaryDark = Color(0xFF361B69),
        primaryContainerDark = Color(0xFF513587),
        onPrimaryContainerDark = Color(0xFFEDE3FF),
        secondaryDark = Color(0xFFC7B8DB),
        secondaryContainerDark = Color(0xFF3E3152),
        onSecondaryContainerDark = Color(0xFFE9DFF5),
        tertiaryDark = Color(0xFFF4A4C0),
        backgroundDark = Color(0xFF110D18),
        surfaceDark = Color(0xFF1B1526),
        surfaceVariantDark = Color(0xFF282038)
    )
    AppTheme.WARM_AMBER -> ThemePalette(
        primaryLight = Color(0xFFB86B11),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFFAE6CC),
        onPrimaryContainerLight = Color(0xFF3D1F00),
        secondaryLight = Color(0xFF785E45),
        secondaryContainerLight = Color(0xFFF2E6DA),
        onSecondaryContainerLight = Color(0xFF2D1E10),
        tertiaryLight = Color(0xFF4F7A65),
        backgroundLight = Color(0xFFFBF8F4),
        surfaceVariantLight = Color(0xFFF4EDE4),
        primaryDark = Color(0xFFF5B86E),
        onPrimaryDark = Color(0xFF4A2700),
        primaryContainerDark = Color(0xFF7A4507),
        onPrimaryContainerDark = Color(0xFFFFE5C7),
        secondaryDark = Color(0xFFD6BFA8),
        secondaryContainerDark = Color(0xFF4A3828),
        onSecondaryContainerDark = Color(0xFFF5E7D9),
        tertiaryDark = Color(0xFF8CD1B0),
        backgroundDark = Color(0xFF16110B),
        surfaceDark = Color(0xFF221B12),
        surfaceVariantDark = Color(0xFF33281B)
    )
    AppTheme.ROSE_CORAL -> ThemePalette(
        primaryLight = Color(0xFFC04851),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFFCDDE0),
        onPrimaryContainerLight = Color(0xFF420D12),
        secondaryLight = Color(0xFF7A5357),
        secondaryContainerLight = Color(0xFFF3E2E4),
        onSecondaryContainerLight = Color(0xFF2E1618),
        tertiaryLight = Color(0xFF4A7B80),
        backgroundLight = Color(0xFFFBF6F6),
        surfaceVariantLight = Color(0xFFF5E9EA),
        primaryDark = Color(0xFFF99DA4),
        onPrimaryDark = Color(0xFF541118),
        primaryContainerDark = Color(0xFF8A2B33),
        onPrimaryContainerDark = Color(0xFFFFDFE2),
        secondaryDark = Color(0xFFDAB6BA),
        secondaryContainerDark = Color(0xFF4D3134),
        onSecondaryContainerDark = Color(0xFFF7E2E4),
        tertiaryDark = Color(0xFF8AD0D6),
        backgroundDark = Color(0xFF170D0E),
        surfaceDark = Color(0xFF241517),
        surfaceVariantDark = Color(0xFF362023)
    )
}

private fun buildLightScheme(p: ThemePalette): ColorScheme = lightColorScheme(
    primary = p.primaryLight,
    onPrimary = p.onPrimaryLight,
    primaryContainer = p.primaryContainerLight,
    onPrimaryContainer = p.onPrimaryContainerLight,
    secondary = p.secondaryLight,
    onSecondary = Color.White,
    secondaryContainer = p.secondaryContainerLight,
    onSecondaryContainer = p.onSecondaryContainerLight,
    tertiary = p.tertiaryLight,
    onTertiary = Color.White,
    background = p.backgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = p.surfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = SurfaceLight,
    surfaceContainerLow = p.backgroundLight,
    surfaceContainer = p.surfaceVariantLight,
    surfaceContainerHigh = p.surfaceVariantLight,
    surfaceContainerHighest = p.surfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = StatusMissed
)

private fun buildDarkScheme(p: ThemePalette): ColorScheme = darkColorScheme(
    primary = p.primaryDark,
    onPrimary = p.onPrimaryDark,
    primaryContainer = p.primaryContainerDark,
    onPrimaryContainer = p.onPrimaryContainerDark,
    secondary = p.secondaryDark,
    onSecondary = p.onPrimaryDark,
    secondaryContainer = p.secondaryContainerDark,
    onSecondaryContainer = p.onSecondaryContainerDark,
    tertiary = p.tertiaryDark,
    onTertiary = p.onPrimaryDark,
    background = p.backgroundDark,
    onBackground = OnSurfaceDark,
    surface = p.surfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = p.surfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = p.backgroundDark,
    surfaceContainerLow = p.surfaceDark,
    surfaceContainer = p.surfaceDark,
    surfaceContainerHigh = p.surfaceVariantDark,
    surfaceContainerHighest = p.surfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = StatusMissed
)

val EyeCareShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EyeCareTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appTheme: AppTheme = AppTheme.OCEAN_TEAL,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val palette = paletteFor(appTheme)
    val colorScheme = if (useDarkTheme) buildDarkScheme(palette) else buildLightScheme(palette)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDarkTheme
                isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EyeCareTypography,
        shapes = EyeCareShapes,
        content = content
    )
}
