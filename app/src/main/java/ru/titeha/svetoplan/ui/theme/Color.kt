package ru.titeha.svetoplan.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Палитра токенов одной темы (05-UI-UX.md §3).
 * Цвета заданы в Compose-слое: тема выбирается в `SvetoplanTheme`, а не в XML.
 */
data class AppColors(
  val background: Color,
  val surface: Color,
  val surfaceVariant: Color,
  val primary: Color,
  val secondary: Color,
  val onBackground: Color,
  val onSurfaceVariant: Color,
  val outline: Color,
  val error: Color,
)

/** Три палитры приложения: тёмная (по умолчанию), светлая, красная ночная. */
object AppPalettes {

  /** Тёмная тема по-default (§3.1). */
  val Dark = AppColors(
    background = Color(0xFF0E1116),
    surface = Color(0xFF161B22),
    surfaceVariant = Color(0xFF1F2630),
    primary = Color(0xFFF5A524),
    secondary = Color(0xFF2DD4BF),
    onBackground = Color(0xFFE6EDF3),
    onSurfaceVariant = Color(0xFF8B949E),
    outline = Color(0xFF30363D),
    error = Color(0xFFF85149),
  )

  /** Светлая тема (§3.2). Недостаточные токен заполнены разумными значениями. */
  val Light = AppColors(
    background = Color(0xFFF6F8FA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEF2F5),
    primary = Color(0xFFB45309),
    secondary = Color(0xFF0F766E),
    onBackground = Color(0xFF0D1117),
    onSurfaceVariant = Color(0xFF57606A),
    outline = Color(0xFFD0D5DB),
    error = Color(0xFFD92D20),
  )

  /**
   * Красная ночная тема (§3.3). Никаких синих/зелёных/белых акцентов:
   * текст (onBackground) — красный вместо белого, акценты — красные/оранжевые.
   */
  val RedNight = AppColors(
    background = Color(0xFF000000),
    surface = Color(0xFF0A0000),
    surfaceVariant = Color(0xFF1A0000),
    primary = Color(0xFFFF453A),
    secondary = Color(0xFFFF9F0A),
    onBackground = Color(0xFFFF3B30),
    onSurfaceVariant = Color(0xFFB33A32),
    outline = Color(0xFF3A0F0C),
    error = Color(0xFFFF453A),
  )
}
