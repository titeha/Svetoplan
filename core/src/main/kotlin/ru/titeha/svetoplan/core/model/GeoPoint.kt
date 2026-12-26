package ru.titeha.svetoplan.core.model

/**
 * Точка на поверхности Земли (WGS84).
 *
 * @property latDeg широта, градусы
 * @property lonDeg долгота, градусы
 */
data class GeoPoint(
  val latDeg: Double,
  val lonDeg: Double,
) {
  init {
    require(latDeg in -90.0..90.0) { "latDeg out of range: $latDeg" }
    require(lonDeg in -180.0..180.0) { "lonDeg out of range: $lonDeg" }
  }
}
