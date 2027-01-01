package ru.titeha.svetoplan.ui.theme

import androidx.compose.runtime.compositionLocalOf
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

/**
 * Токены цвета для «Полосы дня» (карточка M1-04c). Связывает типы сегментов DayTimeline с цветами
 темы: цвета задаются в Compose-слое, чтобы красная ночная тема могла исключить синие/зелёные.
 */
data class TimelinePalette(
  val night: Color,
  val astronomicalTwilight: Color,
  val nauticalTwilight: Color,
  val blueHour: Color,
  val civilTwilight: Color,
  val goldenHour: Color,
  val day: Color,
) {
  /** Цвет сегмента по его типу. */
  fun colorFor(type: ru.titeha.svetoplan.feature.now.SegmentType): Color = when (type) {
    ru.titeha.svetoplan.feature.now.SegmentType.NIGHT -> night
    ru.titeha.svetoplan.feature.now.SegmentType.ASTRONOMICAL -> astronomicalTwilight
    ru.titeha.svetoplan.feature.now.SegmentType.NAUTICAL -> nauticalTwilight
    ru.titeha.svetoplan.feature.now.SegmentType.BLUE -> blueHour
    ru.titeha.svetoplan.feature.now.SegmentType.CIVIL -> civilTwilight
    ru.titeha.svetoplan.feature.now.SegmentType.GOLDEN -> goldenHour
    ru.titeha.svetoplan.feature.now.SegmentType.DAY -> day
  }
}

/** Палитры полос дня для каждого режима темы (05-UI-UX.md §3). */
object TimelinePalettes {
  /** Тёмная тема: ночь/сумерки — сине-фиолетовые, золотой/день — тёплые. */
  val Dark = TimelinePalette(
    night = Color(0xFF0B1021),
    astronomicalTwilight = Color(0xFF172446),
    nauticalTwilight = Color(0xFF2B3A6B),
    blueHour = Color(0xFF357AB2),
    civilTwilight = Color(0xFFC98A3B),
    goldenHour = Color(0xFFF5A524),
    day = Color(0xFFF8E16B),
  )

  /** Светлая тема (тёплые/насыщенные цвета на светлом фоне). */
  val Light = TimelinePalette(
    night = Color(0xFFC9D2E0),
    astronomicalTwilight = Color(0xFF9DB0CC),
    nauticalTwilight = Color(0xFF7B8FD6),
    blueHour = Color(0xFF4A6FA5),
    civilTwilight = Color(0xFFD98A2B),
    goldenHour = Color(0xFFB45309),
    day = Color(0xFFE0A400),
  )

  /**
   * Красная ночная тема (§3.3): никаких синих/зелёных — только красные/оранжевые/оранжево-жёлтые,
   чтобы полоса дня не нарушала «красную» палитру.
   */
  val RedNight = TimelinePalette(
    night = Color(0xFF1A0505),
    astronomicalTwilight = Color(0xFF3A1010),
    nauticalTwilight = Color(0xFF5C1A1A),
    blueHour = Color(0xFF8A3A1A),
    civilTwilight = Color(0xFFD96A2B),
    goldenHour = Color(0xFFFF9F0A),
    day = Color(0xFFFFC24B),
  )
}

/** Текущая палитра полосы дня, задается в [SvetoplanTheme]. */
val LocalTimelinePalette = compositionLocalOf { TimelinePalettes.Dark }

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
