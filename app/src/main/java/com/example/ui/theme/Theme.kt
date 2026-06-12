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
    primary = BrightTeal,
    secondary = SkyBlueAccent,
    tertiary = AccentGold,
    background = SlateBlack,
    surface = DeepCharcoal,
    onPrimary = SlateBlack,
    onSecondary = SlateBlack,
    onBackground = TextWhite,
    onSurface = TextWhite
  )

private val LightColorScheme =
  darkColorScheme( // Use the beautiful dark scheme as default for premium look
    primary = BrightTeal,
    secondary = SkyBlueAccent,
    tertiary = AccentGold,
    background = SlateBlack,
    surface = DeepCharcoal,
    onPrimary = SlateBlack,
    onSecondary = SlateBlack,
    onBackground = TextWhite,
    onSurface = TextWhite
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark theme for pro subtitle tools
  dynamicColor: Boolean = false, // Preserve our beautiful designer colors
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
