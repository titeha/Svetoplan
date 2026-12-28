package ru.titeha.svetoplan.feature.ar

import ru.titeha.svetoplan.R
import ru.titeha.svetoplan.feature.ar.model.cardinalIndexDegrees
import ru.titeha.svetoplan.feature.ar.model.normalizeDegrees
import ru.titeha.svetoplan.feature.ar.model.snapToCardinalDegrees

/**
 * Соответствие кардинального индекса (0..7) строковому ресурсу подписи.
 * Сами подписи — в strings.xml (русский), здесь только карта индекс → res (05-UI-UX.md §3.2).
 */
internal fun cardinalLabelRes(index: Int): Int = when (index % 8) {
  0 -> R.string.ar_cardinal_n
  1 -> R.string.ar_cardinal_ne
  2 -> R.string.ar_cardinal_e
  3 -> R.string.ar_cardinal_se
  4 -> R.string.ar_cardinal_s
  5 -> R.string.ar_cardinal_sw
  6 -> R.string.ar_cardinal_w
  else -> R.string.ar_cardinal_nw
}

/**
 * Модель линии визирования: целевой азимут, приsnap к кардинальной точке, индекс и подпись.
 * Используется для отображения курса и будущих целей (POI/солнце) в M5.
 */
data class BearingLine(
  val bearingDeg: Double,
  val snappedDeg: Double,
  val cardinalIndex: Int,
  val cardinalLabelRes: Int,
)

/** Построить [BearingLine] для текущего курса активности. */
internal fun bearingLineForHeading(headingDeg: Double): BearingLine {
  val idx = cardinalIndexDegrees(headingDeg)
  return BearingLine(
    bearingDeg = normalizeDegrees(headingDeg),
    snappedDeg = snapToCardinalDegrees(headingDeg),
    cardinalIndex = idx,
    cardinalLabelRes = cardinalLabelRes(idx),
  )
}
