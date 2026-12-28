package ru.titeha.svetoplan.core.model

/**
 * Состояние Луны на конкретный момент.
 *
 * @property fraction освещённая часть диска (доля, 0.0–1.0); без NaN
 * @property phaseAngleDeg фаза (угол Солнце—Луна—Наблюдатель), градусы
 * @property phase фаза по названию
 * @property waxing растущая (`true`) или убывающая (`false`)
 */
data class MoonInfo(
  val fraction: Double,
  val phaseAngleDeg: Double,
  val phase: MoonPhase,
  val waxing: Boolean,
)
