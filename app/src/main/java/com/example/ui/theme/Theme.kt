package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.l10n.AppStrings
import com.example.core.l10n.EnglishStrings
import com.example.core.l10n.stringsFor
import com.example.core.model.AppLanguage
import com.example.core.model.ThemeModePref

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
val LocalAppLanguage = staticCompositionLocalOf<AppLanguage> { AppLanguage.EN }
val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val HerCycleLightColorScheme = lightColorScheme(
  primary = HerRose,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFFFC2DF),
  onPrimaryContainer = Color(0xFF5C0A34),
  secondary = Color(0xFFDB2777),
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFFFCBE5),
  onSecondaryContainer = Color(0xFF5C0A34),
  tertiary = HerDeepPurple,
  onTertiary = Color.White,
  tertiaryContainer = Color(0xFFF4D9FF),
  onTertiaryContainer = Color(0xFF42106B),
  background = HerLightBg,
  onBackground = HerLightText,
  surface = HerLightSurface,
  onSurface = HerLightText,
  surfaceVariant = HerLightSurfaceVariant,
  onSurfaceVariant = HerLightTextMuted,
  outline = HerLightOutline,
)

private val HerCycleDarkColorScheme = darkColorScheme(
  primary = Color(0xFFFF8EC4),
  onPrimary = Color(0xFF4A0727),
  primaryContainer = Color(0xFF6B1B43),
  onPrimaryContainer = Color.White,
  secondary = Color(0xFFD9AEF8),
  onSecondary = Color(0xFF330E55),
  secondaryContainer = Color(0xFF4A256E),
  onSecondaryContainer = Color.White,
  tertiary = Color(0xFFCBBDFD),
  onTertiary = Color(0xFF250B56),
  background = HerDarkBg,
  onBackground = Color.White,
  surface = HerDarkSurface,
  onSurface = Color.White,
  surfaceVariant = HerDarkSurfaceVariant,
  onSurfaceVariant = HerDarkTextMuted,
  outline = HerDarkOutline,
)

private val HerCycleShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(28.dp),
)

@Composable
fun HerCycleTheme(
  themeMode: ThemeModePref = ThemeModePref.SYSTEM,
  language: AppLanguage = AppLanguage.EN,
  content: @Composable () -> Unit,
) {
  val darkTheme = when (themeMode) {
    ThemeModePref.SYSTEM -> isSystemInDarkTheme()
    ThemeModePref.LIGHT -> false
    ThemeModePref.DARK -> true
  }
  val colorScheme = if (darkTheme) HerCycleDarkColorScheme else HerCycleLightColorScheme
  val strings = stringsFor(language)
  val typography = herCycleTypography(language)

  val view = androidx.compose.ui.platform.LocalView.current
  if (!view.isInEditMode) {
    androidx.compose.runtime.SideEffect {
      val window = (view.context as? android.app.Activity)?.window
      if (window != null) {
        val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
      }
    }
  }

  CompositionLocalProvider(
    LocalAppStrings provides strings,
    LocalAppLanguage provides language,
    LocalIsDarkTheme provides darkTheme,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      shapes = HerCycleShapes,
      content = content,
    )
  }
}
