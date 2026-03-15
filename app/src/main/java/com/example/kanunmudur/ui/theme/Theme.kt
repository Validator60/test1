package com.example.kanunmudur.ui.theme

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

private val DarkColors = darkColorScheme(
    primary = Color(0xFF90E0EF), // Gece modunda parlayan açık mavi
    secondary = Color(0xFF1B263B),
    background = Color(0xFF0D1B2A), // Tam koyu lacivert arka plan
    surface = Color(0xFF1B263B)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0D1B2A), // Gündüz modu ağır lacivert
    secondary = Color(0xFFE0E1DD),
    background = Color(0xFFF8F9FA)
)

@Composable
fun KanunMudurTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false, // Senin özel renklerini kullanmak için varsayılanı false yaptık
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
