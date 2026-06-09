package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class AppTheme {
    GREEN, BLUE, ORANGE, PURPLE
}

private val GreenDarkColorScheme = darkColorScheme(
    primary = GreenPrimaryDark,
    secondary = GreenSecondaryDark,
    tertiary = GreenTertiaryDark,
    background = BackgroundDark,
    surface = SurfaceDark,
    onPrimary = Color(0xFF003816),
    onSecondary = Color(0xFFFFFFFF),
    onTertiary = Color(0xFFFFFFFF),
    onBackground = Color(0xFFE1E3DF),
    onSurface = Color(0xFFE1E3DF)
)

private val GreenLightColorScheme = lightColorScheme(
    primary = GreenPrimary,
    secondary = GreenSecondary,
    tertiary = GreenTertiary,
    background = GreenLightBg,
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color(0xFF1E6F3A),
    onBackground = Color(0xFF131F16),
    onSurface = Color(0xFF131F16)
)

private val BlueDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    secondary = Color(0xFF3B82F6),
    tertiary = Color(0xFF1E3A8A),
    background = Color(0xFF0B132B),
    surface = Color(0xFF1C2541),
    onPrimary = Color(0xFF002244),
    onSecondary = Color(0xFFFFFFFF),
    onTertiary = Color(0xFFFFFFFF),
    onBackground = Color(0xFFE2E8F0),
    onSurface = Color(0xFFE2E8F0)
)

private val BlueLightColorScheme = lightColorScheme(
    primary = Color(0xFF0F52BA),
    secondary = Color(0xFF3B82F6),
    tertiary = Color(0xFFE0F2FE),
    background = Color(0xFFF1F5F9),
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color(0xFF003366),
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF1F2937)
)

private val OrangeDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF39C12),
    secondary = Color(0xFFE67E22),
    tertiary = Color(0xFF7E5109),
    background = Color(0xFF1D1102),
    surface = Color(0xFF2C1B04),
    onPrimary = Color(0xFF3F2000),
    onSecondary = Color(0xFFFFFFFF),
    onTertiary = Color(0xFFFFFFFF),
    onBackground = Color(0xFFFDF2E9),
    onSurface = Color(0xFFFDF2E9)
)

private val OrangeLightColorScheme = lightColorScheme(
    primary = Color(0xFFD35400),
    secondary = Color(0xFFE67E22),
    tertiary = Color(0xFFFDF2E9),
    background = Color(0xFFFFFDFB),
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color(0xFF7E3500),
    onBackground = Color(0xFF2E1A00),
    onSurface = Color(0xFF2E1A00)
)

private val PurpleDarkColorScheme = darkColorScheme(
    primary = Color(0xFFC39BD3),
    secondary = Color(0xFF9B59B6),
    tertiary = Color(0xFF512E5F),
    background = Color(0xFF15041C),
    surface = Color(0xFF240D2F),
    onPrimary = Color(0xFF320042),
    onSecondary = Color(0xFFFFFFFF),
    onTertiary = Color(0xFFFFFFFF),
    onBackground = Color(0xFFF5EEF8),
    onSurface = Color(0xFFF5EEF8)
)

private val PurpleLightColorScheme = lightColorScheme(
    primary = Color(0xFF6F3096),
    secondary = Color(0xFF9B59B6),
    tertiary = Color(0xFFF5EEF8),
    background = Color(0xFFFDFBFE),
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color(0xFF421D5A),
    onBackground = Color(0xFF1C002B),
    onSurface = Color(0xFF1C002B)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeMode: AppTheme = AppTheme.GREEN,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> {
            if (darkTheme) {
                when (themeMode) {
                    AppTheme.GREEN -> GreenDarkColorScheme
                    AppTheme.BLUE -> BlueDarkColorScheme
                    AppTheme.ORANGE -> OrangeDarkColorScheme
                    AppTheme.PURPLE -> PurpleDarkColorScheme
                }
            } else {
                when (themeMode) {
                    AppTheme.GREEN -> GreenLightColorScheme
                    AppTheme.BLUE -> BlueLightColorScheme
                    AppTheme.ORANGE -> OrangeLightColorScheme
                    AppTheme.PURPLE -> PurpleLightColorScheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
