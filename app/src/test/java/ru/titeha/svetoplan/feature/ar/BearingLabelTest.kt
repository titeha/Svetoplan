package ru.titeha.svetoplan.feature.ar

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.titeha.svetoplan.R

/**
 * Юнит-тесты карты кардинальных подписей и модели линии визирования (M0-06a).
 * R-константы — компиляционные int, поэтому тесты работают на JVM без Android.
 */
class BearingLabelTest {

  @Test
  fun cardinalLabelResMapsIndexToRussianAbbreviation() {
    assertEquals(R.string.ar_cardinal_n, cardinalLabelRes(0))
    assertEquals(R.string.ar_cardinal_ne, cardinalLabelRes(1))
    assertEquals(R.string.ar_cardinal_e, cardinalLabelRes(2))
    assertEquals(R.string.ar_cardinal_se, cardinalLabelRes(3))
    assertEquals(R.string.ar_cardinal_s, cardinalLabelRes(4))
    assertEquals(R.string.ar_cardinal_sw, cardinalLabelRes(5))
    assertEquals(R.string.ar_cardinal_w, cardinalLabelRes(6))
    assertEquals(R.string.ar_cardinal_nw, cardinalLabelRes(7))
    // Индекс за пределами 0..7 оборачивается.
    assertEquals(R.string.ar_cardinal_n, cardinalLabelRes(8))
  }

  @Test
  fun bearingLineForCardinalHeadings() {
    val north = bearingLineForHeading(0.0)
    assertEquals(0.0, north.bearingDeg, 1e-9)
    assertEquals(0.0, north.snappedDeg, 1e-9)
    assertEquals(0, north.cardinalIndex)
    assertEquals(R.string.ar_cardinal_n, north.cardinalLabelRes)

    val south = bearingLineForHeading(180.0)
    assertEquals(4, south.cardinalIndex)
    assertEquals(180.0, south.snappedDeg, 1e-9)
    assertEquals(R.string.ar_cardinal_s, south.cardinalLabelRes)
  }

  @Test
  fun bearingLineNormalizesOutOfRangeHeadings() {
    val over = bearingLineForHeading(370.0)
    assertEquals(10.0, over.bearingDeg, 1e-9)
    assertEquals(0.0, over.snappedDeg, 1e-9)
    assertEquals(0, over.cardinalIndex)

    val neg = bearingLineForHeading(-90.0)
    assertEquals(270.0, neg.bearingDeg, 1e-9)
    assertEquals(270.0, neg.snappedDeg, 1e-9)
    assertEquals(6, neg.cardinalIndex)
    assertEquals(R.string.ar_cardinal_w, neg.cardinalLabelRes)
  }
}
