package com.begleiter.chat.ui.theme.Theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.begleiter.chat.R

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    primaryContainer = Color(0xFF1A2A4A),
    secondary = Color(0xFFCEC2F0),
    secondaryContainer = Color(0xFF2A244A),
    tertiary = Color(0xFFB8E1FF),
    tertiaryContainer = Color(0xFF0A2A4A),
    surface = Color(0xFF121212),
    surfaceVariant = Color(0xFF1E1E1E),
    background = Color(0xFF0A0A0A),
    onPrimary = Color(0xFF001D3D),
    onPrimaryContainer = Color(0xFFD6E4F0),
    onSecondary = Color(0xFF1D184A),
    onSecondaryContainer = Color(0xFFE8E0F8),
    onTertiary = Color(0xFF001D3D),
    onTertiaryContainer = Color(0xFFD6E4F0),
    onSurface = Color(0xFFE6E6E6),
    onSurfaceVariant = Color(0xFFC4C4C4),
    onBackground = Color(0xFFE6E6E6),
    outline = Color(0xFF8F8F8F),
    outlineVariant = Color(0xFF444444),
    inverseSurface = Color(0xFFE6E6E6),
    inverseOnSurface = Color(0xFF121212),
    inversePrimary = Color(0xFF1A5AA0),
    surfaceTint = Color(0xFF8AB4F8),
    scrim = Color(0xFF000000)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1A5AA0),
    primaryContainer = Color(0xFFD6E4F0),
    secondary = Color(0xFF4A447A),
    secondaryContainer = Color(0xFFE8E0F8),
    tertiary = Color(0xFF005A8A),
    tertiaryContainer = Color(0xFFD6E4F0),
    surface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFFF0F0F0),
    background = Color(0xFFFFFFFF),
    onPrimary = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF001D3D),
    onSecondary = Color(0xFFFFFFFF),
    onSecondaryContainer = Color(0xFF1D184A),
    onTertiary = Color(0xFFFFFFFF),
    onTertiaryContainer = Color(0xFF001D3D),
    onSurface = Color(0xFF121212),
    onSurfaceVariant = Color(0xFF444444),
    onBackground = Color(0xFF121212),
    outline = Color(0xFF737373),
    outlineVariant = Color(0xFFC4C4C4),
    inverseSurface = Color(0xFF121212),
    inverseOnSurface = Color(0xFFE6E6E6),
    inversePrimary = Color(0xFF8AB4F8),
    surfaceTint = Color(0xFF1A5AA0),
    scrim = Color(0xFF000000)
)

@Composable
fun BegleiterChatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    val context = LocalContext.current
    
    SideEffect {
        val activity = (context as? Activity) ?: return@SideEffect
        val window = activity.window
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = colorScheme.background.toArgb()
        window.navigationBarColor = colorScheme.background.toArgb()
        val controller = window.insetsController
        if (controller != null) {
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}

// Custom Typography
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Typography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 57.sp, lineHeight = 64.sp),
    displayMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 45.sp, lineHeight = 52.sp),
    displaySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp)
)

// Custom Shapes
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

val Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)