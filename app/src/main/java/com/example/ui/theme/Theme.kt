package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val CelestialDarkColorScheme = darkColorScheme(
  primary = AmberGold,
  onPrimary = MidnightSapphire,
  primaryContainer = Color(0xFF3E2C0A),
  onPrimaryContainer = AmberGoldSoft,
  secondary = SkyCyan,
  onSecondary = MidnightSapphire,
  secondaryContainer = Color(0xFF103A58),
  onSecondaryContainer = StarlightWhite,
  tertiary = DawnRose,
  onTertiary = MidnightSapphire,
  background = MidnightSapphire,
  onBackground = StarlightWhite,
  surface = DeepCelestial,
  onSurface = StarlightWhite,
  surfaceVariant = CelestialCard,
  onSurfaceVariant = SlateMist,
  outline = Color(0xFF334E7B),
  error = CoralAlert,
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(28.dp),
)

@Composable
fun VakitHavaTheme(
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    dynamicDarkColorScheme(LocalContext.current)
  } else {
    CelestialDarkColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
