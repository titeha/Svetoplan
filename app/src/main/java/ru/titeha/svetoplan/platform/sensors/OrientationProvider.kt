package ru.titeha.svetoplan.platform.sensors

import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.view.Display
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface

/**
 * Уровень калибровки компаса (M0-06a, 02-TECH-SPEC.md §9.1):
 * отражает `SENSOR_STATUS_ACCURACY_*` из `onAccuracyChanged` — это статус калибровки датчика,
 * а не его погрешность (низкий статус не означает «датчик сломан»).
 */
enum class OrientationAccuracy { HIGH, MEDIUM, LOW }

/**
 * Один снимок ориентации устройства. Азимут — в градусах относительно **истинного** севера
 * (магнитный азимут + склонение), нормализован в [0, 360). pitch/roll — для будущих нужд,
 * в прототипе не рисуются.
 */
data class OrientationReading(
  val azimuthDeg: Double,
  val pitchDeg: Double,
  val rollDeg: Double,
  val accuracy: OrientationAccuracy,
)

/**
 * Callback для UI. **Вызывается на фоновом потоке** SensorManager — интерфейс Compose обязан
 * перебросить обновление состояния на главный поток (делает `ArScreen` через Handler).
 */
interface OrientationListener {
  fun onAvailabilityChanged(available: Boolean)
  fun onOrientationChanged(reading: OrientationReading)
}

/**
 * Источник ориентации для AR-визира (02-TECH-SPEC.md §9.1).
 *
 * Основной датчик — [Sensor.TYPE_ROTATION_VECTOR]. Матрица поворота перемапливается под
 * текущий [Display.getRotation], азимут переводится в истинный север через магнитное склонение
 * ([GeomagneticField.declination]) и сглаживается экспоненциальным фильтром (α = 0.15).
 *
 * Если поворот-вектора нет — fallback на акселерометр + магнитометр (`getRotationMatrix`).
 * Если и их нет — [OrientationListener.onAvailabilityChanged] получает `false`, и экран
 * честно показывает «AR недоступен» без краша.
 *
 * Экспоненциальное сглаживание и нормализация азимута — чистые функции ниже, без `android.*`,
 * чтобы их можно было проверить независимо.
 *
 * @param sensorManager системный [SensorManager] activity-контекста
 * @param display       [Display] окна activity — нужен для `getRotation()` (портрет/ландшафт)
 * @param listener      получатель снимков; может быть null до [start]
 */
class OrientationProvider(
  private val sensorManager: SensorManager,
  private val display: Display,
  var listener: OrientationListener?,
) : SensorEventListener {

  /** Коэффициент экспоненциального сглаживания азимута (02-TECH-SPEC.md §9.1). */
  companion object {
    const val SMOOTHING_ALPHA = 0.15
  }

  // Переиспользуемые буферы — никаких аллокаций в hot path (§9.4).
  private val rotationVector = FloatArray(4)
  private val rotationMatrix = FloatArray(9)
  private val geoMagneticRotation = FloatArray(9)
  private val remappedMatrix = FloatArray(9)
  private val orientation = FloatArray(3)
  private var accelValues: FloatArray? = null
  private var magValues: FloatArray? = null

  private var smoothedAzimuthDeg = 0.0
  private var hasSmoothed = false
  private var accuracy = OrientationAccuracy.LOW
  private var lastReading: OrientationReading? = null
  private var available = false

  // Местоположение для склонения. До M5 (геолокация) не известно — склонение = 0.
  private var hasLocation = false
  private var latDeg = 0.0
  private var lonDeg = 0.0
  private var elevationM = 0.0

  /** Обновить координаты для расчёта магнитного склонения (вызывать из UI при получении локации). */
  fun updateLocation(latDeg: Double, lonDeg: Double, elevationM: Double) {
    this.latDeg = latDeg
    this.lonDeg = lonDeg
    this.elevationM = elevationM
    this.hasLocation = true
  }

  /** Зарегистрировать датчик. Доступность определяется здесь же. */
  fun start() {
    val rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    available = when {
      rotationVectorSensor != null -> {
        sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_GAME)
        true
      }
      // Fallback: акселерометр + магнитометр дают матрицу поворота через getRotationMatrix.
      sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null -> {
        sensorManager.registerListener(this, sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_GAME)
        sensorManager.registerListener(this, sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD), SensorManager.SENSOR_DELAY_GAME)
        true
      }
      else -> false
    }
    listener?.onAvailabilityChanged(available)
    if (available) {
      lastReading?.let { listener?.onOrientationChanged(it) }
    }
  }

  /** Отписаться от датчиков (вызывать при уходе с экрана / сворачивании). */
  fun stop() {
    sensorManager.unregisterListener(this)
    available = false
  }

  fun isAvailable(): Boolean = available

  override fun onSensorChanged(event: SensorEvent) {
    val r: FloatArray = when (event.sensor.type) {
      Sensor.TYPE_ROTATION_VECTOR -> {
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        rotationMatrix
      }
      Sensor.TYPE_ACCELEROMETER -> {
        accelValues = event.values.clone()
        combineAccelMag() ?: return
      }
      Sensor.TYPE_MAGNETIC_FIELD -> {
        magValues = event.values.clone()
        combineAccelMag() ?: return
      }
      else -> return
    }

    remapForDisplay(r, remappedMatrix)
    SensorManager.getOrientation(remappedMatrix, orientation)

    // getOrientation даёт азимут относительно магнитного севера. Склонение GeomagneticField:
    // восточное — положительное, западное — отрицательное, поэтому истинный азимут =
    // магнитный + склонение (напр., в Москве склонение ≈ +6°: стрелка на магнитный север
    // указывает на 6° восточнее истинного, т.е. истинный азимут 6°). Знак — «плюс».
    val magneticAzDeg = Math.toDegrees(orientation[0].toDouble())
    val trueAzDeg = normalizeAzimuthDeg(magneticAzDeg + declinationDeg())
    smoothedAzimuthDeg = if (hasSmoothed) {
      smoothAzimuthDeg(smoothedAzimuthDeg, trueAzDeg, SMOOTHING_ALPHA)
    } else {
      trueAzDeg
    }
    hasSmoothed = true

    val reading = OrientationReading(
      azimuthDeg = smoothedAzimuthDeg,
      pitchDeg = Math.toDegrees(orientation[1].toDouble()),
      rollDeg = Math.toDegrees(orientation[2].toDouble()),
      accuracy = accuracy,
    )
    lastReading = reading
    listener?.onOrientationChanged(reading)
  }

  override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
    // ВАЖНО: этот SDK (compileSdk 37.1) не содержит стандартных SENSOR_ACCURACY_* (-1/0/1);
    // доступны только SENSOR_STATUS_ACCURACY_* (3/2/1). Считаем, что onAccuracyChanged
    // выдаёт именно эти значения — проверяется на устройстве в M5.
    this.accuracy = when (accuracy) {
      SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> OrientationAccuracy.HIGH
      SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> OrientationAccuracy.MEDIUM
      else -> OrientationAccuracy.LOW
    }
    // Толкаем текущий снимок, чтобы UI обновил плашку точности без нового измерения.
    lastReading?.let { listener?.onOrientationChanged(it) }
  }

  /** Собрать матрицу поворота из акселерометра и магнитометра (fallback). */
  private fun combineAccelMag(): FloatArray? {
    val a = accelValues ?: return null
    val m = magValues ?: return null
    // Этот SDK даёт только 4-арг getRotationMatrix(R_I, Gm, R, G); нужен только R.
    return if (SensorManager.getRotationMatrix(a, m, rotationMatrix, geoMagneticRotation)) rotationMatrix else null
  }

  /**
   * Перемапнуть матрицу под ориентацию экрана, чтобы азимут считался относительно верха экрана.
   *
   * Для компаса (не AR-камеры) пара осей на ROTATION_90 по документации Android —
   * `(AXIS_Y, AXIS_MINUS_X)`. Остальные пары выведены из ортонормированности (Z остается вверх,
   * правая система): ROTATION_0 — идентичность, ROTATION_180 — инверсия обеих осей,
   * ROTATION_270 — обратная к 90° пара `(AXIS_MINUS_Y, AXIS_X)`. Пары проверяются на устройстве
   * во вечернем прогоне EXP-05 (M0-06b); пока это рабочая гипотеза, а не замер.
   */
  private fun remapForDisplay(r: FloatArray, out: FloatArray) {
    when (display.rotation) {
      Surface.ROTATION_0 -> SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_X, SensorManager.AXIS_Y, out)
      Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, out)
      Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, out)
      Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, out)
      else -> System.arraycopy(r, 0, out, 0, 9)
    }
  }

  /** Склонение в градусах; 0, если местоположение ещё не задано (до M5). */
  private fun declinationDeg(): Double {
    if (!hasLocation) return 0.0
    return GeomagneticField(latDeg.toFloat(), lonDeg.toFloat(), elevationM.toFloat(), System.currentTimeMillis())
      .declination.toDouble()
  }
}

/** Нормализует угол в градусах в диапазон [0, 360). */
internal fun normalizeAzimuthDeg(deg: Double): Double {
  var a = deg % 360.0
  if (a < 0.0) a += 360.0
  return a
}

/**
 * Круговое экспоненциальное сглаживание азимута (α). Обычное `prev + α·(cur−prev)` ломается
 * на границе 0/360° (359°→1° даёт скачок +358° вместо −2°), поэтому разницу сначала
 * приводим в [−180, 180], потом сдвигаем прошлое.
 */
internal fun smoothAzimuthDeg(previousDeg: Double, measuredDeg: Double, alpha: Double): Double {
  var delta = measuredDeg - previousDeg
  if (delta > 180.0) delta -= 360.0
  else if (delta < -180.0) delta += 360.0
  return normalizeAzimuthDeg(previousDeg + alpha * delta)
}
