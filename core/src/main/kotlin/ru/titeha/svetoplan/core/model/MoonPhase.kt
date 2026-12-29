package ru.titeha.svetoplan.core.model

/**
 * Фаза Луны. Порядок значений совпадает с порядком изменения фазы
 * от новолуния к полнолунию и обратно (см. тест на порядок значений).
 */
enum class MoonPhase {
  NEW,
  WAXING_CRESCENT,
  FIRST_QUARTER,
  WAXING_GIBBOUS,
  FULL,
  WANING_GIBBOUS,
  LAST_QUARTER,
  WANING_CRESCENT,
}
