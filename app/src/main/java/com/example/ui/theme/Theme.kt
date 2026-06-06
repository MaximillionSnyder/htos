package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = SophisticatedPrimary,
    onPrimary = SophisticatedSecondary,
    primaryContainer = SophisticatedSecondary,
    onPrimaryContainer = SophisticatedPrimary,
    secondary = SophisticatedSubText,
    onSecondary = SophisticatedCard,
    background = SophisticatedBg,
    onBackground = SophisticatedText,
    surface = SophisticatedCard,
    onSurface = SophisticatedText,
    surfaceVariant = SophisticatedSurfaceVariant,
    onSurfaceVariant = SophisticatedSubText,
    outline = SophisticatedOutline
  )

private val LightColorScheme = DarkColorScheme // Keep it consistently dark for the premium Sophisticated Dark request!

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark theme for Sophisticated Dark aesthetic
  dynamicColor: Boolean = false, // Disable dynamic colors so our beautiful custom Sophisticated palette shines!
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
