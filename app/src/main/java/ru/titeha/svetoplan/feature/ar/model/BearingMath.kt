package ru.titeha.svetoplan.feature.ar.model

import kotlin.math.roundToInt

/**
 * Чистая геометрия компасного азимута для AR-визира (M0-06a, 02-TECH-SPEC.md §9.3).
 * Без зависимостей от Android — тестируется в JVM-юнит-тестах.
 */

/** Нормализовать угол в диапазон [0, 360). */
internal fun normalizeDegrees(deg: Double): Double {
  val r = deg % 360.0
  return if (r < 0.0) r + 360.0 else r
}

/** Индекс ближайшей кардинальной точки (0 = С, шаг 45°, округление до ближайшей). */
internal fun cardinalIndexDegrees(deg: Double): Int {
  val norm = normalizeDegrees(deg)
  val idx = (norm / 45.0).roundToInt() % 8
  return if (idx < 0) idx + 8 else idx
}

/** Приведение азимута к ближайшей карнальной точке (кратной 45°). */
internal fun snapToCardinalDegrees(deg: Double): Double =
  normalizeDegrees(cardinalIndexDegrees(deg) * 45.0)
