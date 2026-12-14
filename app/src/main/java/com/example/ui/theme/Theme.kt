package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = HoneyGold,
    onSecondary = Color.White,
    secondaryContainer = HoneySoft,
    onSecondaryContainer = HoneyDark,
    tertiary = EmeraldRich,
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = TextPrimary,
    surface = WarmSurface,
    onSurface = TextPrimary,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = OutlineWarm,
    error = StatusDanger,
    onError = Color.White,
    errorContainer = StatusDangerBg,
    onErrorContainer = StatusDanger,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = HoneyAmber,
    onPrimary = DarkBackground,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = HoneySoft,
    secondary = EmeraldSoft,
    onSecondary = EmeraldDeep,
    secondaryContainer = HoneyDark,
    onSecondaryContainer = HoneySoft,
    tertiary = HoneyGold,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = Color(0xFFEDF4F0),
    surface = DarkSurface,
    onSurface = Color(0xFFEDF4F0),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB3C7BD),
    outline = DarkOutline,
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
  )

val AlRaheeqShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun AlRaheeqTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AlRaheeqTypography,
      shapes = AlRaheeqShapes,
      content = content,
    )
  }
}
