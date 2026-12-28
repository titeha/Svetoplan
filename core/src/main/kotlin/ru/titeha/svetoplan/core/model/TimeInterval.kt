package ru.titeha.svetoplan.core.model

import java.time.Instant

/**
 * Полуоткрытый интервал времени `[start, end)`.
 *
 * `start` и `end` — абсолютные моменты в UTC ([Instant]); переход через полночь допустим, так как
 * порядок определяется сравнением моментов, а не календарными сутками.
 *
 * @property start начало интервала (включительно)
 * @property end конец интервала (исключительно)
 */
data class TimeInterval(
  val start: Instant,
  val end: Instant,
) {
  init {
    require(start < end) { "TimeInterval must be half-open [start, end): start >= end" }
  }
}
