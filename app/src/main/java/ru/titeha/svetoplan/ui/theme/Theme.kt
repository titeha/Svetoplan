package ru.titeha.svetoplan.ui.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier

/**
 * Режимы темы приложения. Пока только в UI-слое; сохранение — в M7-01.
 */
enum class AppTheme { DARK, LIGHT, RED_NIGHT }

/**
 * Единая тема Compose с тремя режимами (05-UI-UX.md §3).
 *
 * Тёмная и красная ночная — тёмные схемы, светлая — светлая.
 * `onPrimary`/`onSecondary` подобраны так, чтобы текст на акцентных элементах
 * имел контраст: для тёмных акцентов — светлый фон темы, для светлых — тёмный.
 */
@Composable
fun SvetoplanTheme(
  theme: AppTheme = AppTheme.DARK,
  content: @Composable () -> Unit,
) {
  val colors = when (theme) {
    AppTheme.DARK -> AppPalettes.Dark
    AppTheme.LIGHT -> AppPalettes.Light
    AppTheme.RED_NIGHT -> AppPalettes.RedNight
  }
  val isDark = theme != AppTheme.LIGHT

  val timelinePalette = when (theme) {
    AppTheme.DARK -> TimelinePalettes.Dark
    AppTheme.LIGHT -> TimelinePalettes.Light
    AppTheme.RED_NIGHT -> TimelinePalettes.RedNight
  }
  val colorScheme = if (isDark) {
    darkColorScheme(
      primary = colors.primary,
      onPrimary = colors.background,
      secondary = colors.secondary,
      onSecondary = colors.background,
      background = colors.background,
      surface = colors.surface,
      onSurface = colors.onBackground,
      surfaceVariant = colors.surfaceVariant,
      onSurfaceVariant = colors.onSurfaceVariant,
      outline = colors.outline,
      error = colors.error,
      onError = colors.background,
    )
  } else {
    lightColorScheme(
      primary = colors.primary,
      onPrimary = colors.background,
      secondary = colors.secondary,
      onSecondary = colors.background,
      background = colors.background,
      surface = colors.surface,
      onSurface = colors.onBackground,
      surfaceVariant = colors.surfaceVariant,
      onSurfaceVariant = colors.onSurfaceVariant,
      outline = colors.outline,
      error = colors.error,
      onError = colors.background,
    )
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = SvetoplanTypography,
  ) {
    // material3 1.4: Surface вместо backgroundColor принимает color: Color.
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = colorScheme.background,
      contentColor = colorScheme.onBackground,
    ) {
      CompositionLocalProvider(LocalTimelinePalette provides timelinePalette) {
        content()
      }
    }
  }
}
