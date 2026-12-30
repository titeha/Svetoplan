package ru.titeha.svetoplan.core.model

import java.time.Instant

/**
 * События Солнца за сутки в поясе места.
 *
 * Все поля nullable: `null` означает, что события нет (полярный день/ночь), а не `00:00` и не
 * `NaN`. Время — абсолютные моменты в UTC ([Instant]); отображение и привязка к суткам — на
 * стороне вызывающего.
 *
 * В полярный день/ночь отсутствуют восход, закат и сумерки (`null`); солнечный полдень
 * (верхний транзит) наступает каждый день, даже когда Солнце сутки под горизонтом, поэтому в
 * полярную ночь `noon` не `null`.
 *
 * @property rise восход, `null` — не восходит
 * @property set закат, `null` — не заходит
 * @property noon солнечный полдень (верхний транзит), `null` — не наступает за сутки
 * @property civilDawn гражданский рассвет (центр −6°), `null` — не наступает
 * @property civilDusk гражданские сумерки (центр −6°), `null` — не наступают
 * @property nauticalDawn навигационный рассвет (центр −12°), `null` — не наступает
 * @property nauticalDusk навигационные сумерки (центр −12°), `null` — не наступают
 * @property astroDawn астрономический рассвет (центр −18°), `null` — не наступает
 * @property astroDusk астрономические сумерки (центр −18°), `null` — не наступают
 */
data class SunEvents(
  val rise: Instant?,
  val set: Instant?,
  val noon: Instant?,
  val civilDawn: Instant?,
  val civilDusk: Instant?,
  val nauticalDawn: Instant?,
  val nauticalDusk: Instant?,
  val astroDawn: Instant?,
  val astroDusk: Instant?,
)
