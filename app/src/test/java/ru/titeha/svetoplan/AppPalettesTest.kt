package ru.titeha.svetoplan

import androidx.compose.ui.graphics.Color
import ru.titeha.svetoplan.ui.theme.AppColors
import ru.titeha.svetoplan.ui.theme.AppPalettes
import ru.titeha.svetoplan.ui.theme.AppTheme
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Проверка цветовых палитр из `docs/05-UI-UX.md` §3.1–3.3: ровно три режима,
 * точные ARGB-константы токенов и отсутствие сине-/зелёного доминирования
 * в красной теме.
 */
class AppPalettesTest {

  @Test
  fun `AppTheme has exactly three modes`() {
    assertEquals(3, AppTheme.values().size)
    assertTrue(
      AppTheme.values().toList().containsAll(listOf(AppTheme.DARK, AppTheme.LIGHT, AppTheme.RED_NIGHT)),
    )
  }

  @Test
  fun `dark palette tokens match spec`() {
    // Все токены заданы в §3.1. Проверяем RGB-каналы (без учёта альфы — см. примечание ниже).
    val p = AppPalettes.Dark
    assertRgb("dark.background", p.background, 0x0E, 0x11, 0x16)
    assertRgb("dark.surface", p.surface, 0x16, 0x1B, 0x22)
    assertRgb("dark.surfaceVariant", p.surfaceVariant, 0x1F, 0x26, 0x30)
    assertRgb("dark.primary", p.primary, 0xF5, 0xA5, 0x24)
    assertRgb("dark.secondary", p.secondary, 0x2D, 0xD4, 0xBF)
    assertRgb("dark.onBackground", p.onBackground, 0xE6, 0xED, 0xF3)
    assertRgb("dark.onSurfaceVariant", p.onSurfaceVariant, 0x8B, 0x94, 0x9E)
    assertRgb("dark.outline", p.outline, 0x30, 0x36, 0x3D)
    assertRgb("dark.error", p.error, 0xF8, 0x51, 0x49)
  }

  @Test
  fun `light palette tokens match spec`() {
    // В §3.2 заданы только 6 токенов; остальные — разумные умолчания.
    val p = AppPalettes.Light
    assertRgb("light.background", p.background, 0xF6, 0xF8, 0xFA)
    assertRgb("light.surface", p.surface, 0xFF, 0xFF, 0xFF)
    assertRgb("light.primary", p.primary, 0xB4, 0x53, 0x09)
    assertRgb("light.secondary", p.secondary, 0x0F, 0x76, 0x6E)
    assertRgb("light.onBackground", p.onBackground, 0x0D, 0x11, 0x17)
    assertRgb("light.onSurfaceVariant", p.onSurfaceVariant, 0x57, 0x60, 0x6A)
  }

  @Test
  fun `red night tokens match spec`() {
    // В §3.3 заданы 7 токенов; secondary/error — из текста.
    val p = AppPalettes.RedNight
    assertRgb("red.background", p.background, 0x00, 0x00, 0x00)
    assertRgb("red.surface", p.surface, 0x0A, 0x00, 0x00)
    assertRgb("red.primary", p.primary, 0xFF, 0x45, 0x3A)
    assertRgb("red.secondary", p.secondary, 0xFF, 0x9F, 0x0A)
    assertRgb("red.onBackground", p.onBackground, 0xFF, 0x3B, 0x30)
    assertRgb("red.onSurfaceVariant", p.onSurfaceVariant, 0xB3, 0x3A, 0x32)
    assertRgb("red.outline", p.outline, 0x3A, 0x0F, 0x0C)
  }

  @Test
  fun `red night has no blue or green dominant`() {
    for (c in AppPalettes.RedNight.all()) {
      val r = c.red; val g = c.green; val b = c.blue
      val greenDominant = g > r && g > b
      val blueDominant = b > r && b > g
      assertFalse("green-dominant in red night: 0x${c.value.toString(16)}", greenDominant)
      assertFalse("blue-dominant in red night: 0x${c.value.toString(16)}", blueDominant)
    }
  }

  @Test
  fun `red night replaces white text with red`() {
    // onBackground в красной теме — тёмно-красный, а не белый (в отличие от тёмной).
    val redText = AppPalettes.RedNight.onBackground
    assertFalse("white text in red night", redText == Color.White)
    assertTrue("red-dominant text", redText.red > redText.green && redText.red > redText.blue)
    assertTrue(
      "red night text differs from dark theme text",
      redText != AppPalettes.Dark.onBackground,
    )
  }
}

private fun AppColors.all(): List<Color> = listOf(
  background, surface, surfaceVariant, primary, secondary,
  onBackground, onSurfaceVariant, outline, error,
)

// Color.red/green/blue — встроенные Float (0..1); умножаем на 255 для сравнения с HEX.
// Примечание: Color(0xFF000000uL) и Color(0xFF000000) дают разную альфу, поэтому
// сравнение ведём по RGB-каналам, а не по equals у Color.
// roundToInt вместо toInt: не теряем ±1 от Float-округления на границах диапазонов.
private fun Color.rgb(): IntArray = intArrayOf(
  (red * 255).roundToInt(),
  (green * 255).roundToInt(),
  (blue * 255).roundToInt(),
)

private fun assertRgb(label: String, c: Color, r: Int, g: Int, b: Int) {
  val ch = c.rgb()
  assertEquals(label + " red", r, ch[0])
  assertEquals(label + " green", g, ch[1])
  assertEquals(label + " blue", b, ch[2])
}
