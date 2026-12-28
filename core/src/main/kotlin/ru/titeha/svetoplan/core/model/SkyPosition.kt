package ru.titeha.svetoplan.core.model

/**
 * Положение небесного тела на небесной сфере.
 *
 * Азимут нормализован производителем в `[0, 360)`; высота — видимая (рефрактированная) для
 * Солнца/Луны, без поправки на параллакс и диаметр.
 *
 * @property azDeg азимут, градусы, нормализованы в [0, 360)
 * @property altDeg высота центра тела, градусы
 */
data class SkyPosition(
  val azDeg: Double,
  val altDeg: Double,
)
