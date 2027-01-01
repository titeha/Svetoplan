package ru.titeha.svetoplan.feature.now

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.titeha.svetoplan.core.astro.AlmanacEphemeris
import ru.titeha.svetoplan.core.astro.Ephemeris
import ru.titeha.svetoplan.core.astro.Observer
import ru.titeha.svetoplan.core.model.GeoPoint
import ru.titeha.svetoplan.core.model.TimeZoneResolver
import ru.titeha.svetoplan.core.now.BuildNowState
import ru.titeha.svetoplan.core.now.NowState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Тонкий ViewModel экрана «Сейчас».
 *
 * Держит только состояние [NowState] и пересчитывает его через чистую функцию
 * [BuildNowState.buildNowState] — вся астрономическая логика живёт в `:core`. Состояние —
 * immutable `StateFlow`; сеттеры даты/точки/пояса/высоты глаз меняют входные данные и запускают
 * пересчёт. Пересчёт выполняется в `viewModelScope` на `Dispatchers.Default`, без блокировки main
 * thread. Ошибки не падают — [BuildNowState.buildNowState] возвращает состояние (в т. ч. DL-20),
 * а не исключение, поэтому краш невозможен.
 *
 * Ручной DI: [`Ephemeris`] передаётся параметром конструктора; по умолчанию —
 * [AlmanacEphemeris].
 */
class NowViewModel(
  private val ephemeris: Ephemeris = AlmanacEphemeris,
  initialZoneId: String = ZoneId.systemDefault().id,
) : ViewModel() {

  private var currentZoneId: ZoneId = ZoneId.of(initialZoneId)

  private val _state = MutableStateFlow(initialState(currentZoneId.id))
  val state: StateFlow<NowState> = _state.asStateFlow()

  /** Сводка на 3 дня (M1-04c): выбрания дата + 2 следующие; пересчитывается вместе с [state]. */
  private val _summary3Days = MutableStateFlow<List<NowState>>(emptyList())
  val summary3Days: StateFlow<List<NowState>> = _summary3Days.asStateFlow()

  // Отменяет предыдущий пересчёт перед запуском нового (M1-04b: борьба с гонкой пересчётов).
  // По подряд вызванным сеттерам стартуют параллельные корутины; старый результат не должен
  // перезаписать новый, поэтому перед новым launch предыдущий Job отменяется.
  private var recalcJob: Job? = null

  // Входные данные для пересчёта.
  private var date: LocalDate = LocalDate.now(currentZoneId)
  private var zoneId: ZoneId = currentZoneId
  private var point: GeoPoint? = null
  private var eyeHeightM: Double = NowState.DEFAULT_EYE_HEIGHT_M

  /** Пересчёт состояния в фоновом диспетчере; результат — новое значение потока. */
  private fun recalculate() {
    recalcJob?.cancel()
    recalcJob = viewModelScope.launch {
      val observer = point?.let { Observer(it.latDeg, it.lonDeg) }
      withContext(Dispatchers.Default) {
        _state.value = BuildNowState.buildNowState(
          ephemeris = ephemeris,
          date = date,
          zoneId = zoneId,
          observer = observer,
          eyeHeightM = eyeHeightM,
          nowInstant = Instant.now(),
        )
        // Сводка на 3 дня — те же входные данные, только разные даты (M1-04c).
        _summary3Days.value = listOf(date, date.plusDays(1), date.plusDays(2))
          .map { d ->
            BuildNowState.buildNowState(
              ephemeris = ephemeris,
              date = d,
              zoneId = zoneId,
              observer = observer,
              eyeHeightM = eyeHeightM,
              nowInstant = Instant.now(),
            )
          }
      }
    }
  }

  /** Выбрать календарную дату местных суток. */
  fun setDate(newDate: LocalDate) {
    date = newDate
    recalculate()
  }

  /** Выбор точки на карте; `null` — точка снята (состояние «нет точки»). */
  fun setPoint(newPoint: GeoPoint?) {
    point = newPoint
    recalculate()
  }

  /**
   * Выбор часового пояса по IANA-ID. Идентификатор валидируется через [TimeZoneResolver]: если
   * пояс невалиден, текущий пояс не меняется и исключение не бросается — состояние остаётся
   * прежним (краш невозможен). Валидный пояс применяется, дата сохраняется, окно суток пересчитывается.
   */
  fun setZoneId(newZoneId: String) {
    if (TimeZoneResolver.isValidZoneId(newZoneId)) {
      currentZoneId = ZoneId.of(newZoneId)
      zoneId = currentZoneId
    }
    date = _state.value.date // сохраняем выбранную дату при смене пояса
    recalculate()
  }

  /** Выбор высоты глаз над горизонтом, метры. */
  fun setEyeHeightM(meters: Double) {
    eyeHeightM = meters
    recalculate()
  }

  private fun initialState(zoneId: String): NowState =
    NowState.initial(defaultZoneId = zoneId)
}
