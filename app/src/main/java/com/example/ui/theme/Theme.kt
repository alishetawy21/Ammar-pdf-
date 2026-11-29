package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SmartLightColorScheme =
  lightColorScheme(
    primary = SapphireDeep,
    onPrimary = Color.White,
    primaryContainer = SapphireContainer,
    onPrimaryContainer = OnSapphireContainer,
    secondary = CyanAccent,
    onSecondary = Color.White,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = OnCyanContainer,
    tertiary = EmeraldClinical,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    background = PaperCreamLight,
    onBackground = InkPrimaryLight,
    surface = PaperCardLight,
    onSurface = InkPrimaryLight,
    surfaceVariant = PaperElevatedLight,
    onSurfaceVariant = InkSecondaryLight,
    outline = OutlineLight,
    error = ErrorRed,
    errorContainer = ErrorContainerLight,
  )

private val SmartDarkColorScheme =
  darkColorScheme(
    primary = CyanBright,
    onPrimary = SapphireDeep,
    primaryContainer = Color(0xFF173A5E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0A192F),
    secondaryContainer = Color(0xFF1E3A5F),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = EmeraldLight,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = SlateDarkBg,
    onBackground = InkPrimaryDark,
    surface = SlateDarkSurface,
    onSurface = InkPrimaryDark,
    surfaceVariant = SlateDarkElevated,
    onSurfaceVariant = InkSecondaryDark,
    outline = OutlineDark,
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF7F1D1D),
  )

val SmartPdfShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun SmartPdfTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) SmartDarkColorScheme else SmartLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = SmartPdfTypography,
    shapes = SmartPdfShapes,
    content = content,
  )
}
