package ru.titeha.svetoplan.feature.now

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.titeha.svetoplan.R
import ru.titeha.svetoplan.core.model.TimeInterval
import ru.titeha.svetoplan.core.now.NowState
import ru.titeha.svetoplan.ui.theme.LocalTimelinePalette
import ru.titeha.svetoplan.ui.theme.LargeNumberTextStyle
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Экран «Сейчас» (M1-04b, 05-UI-UX.md §4.2, без таймлайна — он в M1-04c).
 *
 * Показывает карточку ближайшего события с обратным отсчётом, строку «Восход/Закат» и
 * «Синий час», карточки Солнца (азимут/высота) и Луны (фаза/освещённость), переключатель дней.
 * Обратный отсчёт обновляется раз в секунду; при смене даты/точки/пояса — пересчёт через
 * [NowViewModel]. Крупные цифры — [LargeNumberTextStyle], тёмная тема по умолчанию, тач-цели
 * ≥ 48 dp. Все строки — из `strings.xml`.
 */
@Composable
fun NowScreen() {
  val nowVm: NowViewModel = viewModel()
  val state: NowState by nowVm.state.collectAsStateWithLifecycle()
  val summary3 = nowVm.summary3Days.collectAsStateWithLifecycle().value

  // Живые «сейчас» для обратного отсчёта: раз в секунду. Позиция Солнца/Луна берутся из
  // состояния (снимок на момент пересчёта), обновляется только таймер отсчёта.
  var now: Instant by remember { mutableStateOf(Instant.now()) }
  LaunchedEffect(Unit) {
    while (true) {
      now = Instant.now()
      kotlinx.coroutines.delay(1_000)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
  ) {
    when {
      state.outOfRange -> OutOfRangeCard()
      state.noPoint -> NoPointCard(
        onDemoClick = {
          // Пояс задаём до точки, чтобы пересчёт применил и координаты, и часовой пояс места.
          nowVm.setZoneId("Europe/Moscow")
          nowVm.setPoint(DemoPoint.moscow)
        },
      )
      else -> NowContent(state, now, nowVm::setDate, summary3)
    }
  }
}

// ---------------------------------------------------------------------------
// Содержание (точка выбрана, дата в диапазоне).
// ---------------------------------------------------------------------------

@Composable
private fun NowContent(
  state: NowState,
  now: Instant,
  onDateChange: (java.time.LocalDate) -> Unit,
  summary: List<NowState>,
) {
  Column(Modifier.fillMaxSize()) {
    PlaceHeader(state = state, now = now)
    Spacer(modifier = Modifier.heightIn(min = 12.dp))
    HeroCard(state = state, now = now)
    Spacer(modifier = Modifier.heightIn(min = 12.dp))
    RiseSetRow(state = state)
    Spacer(modifier = Modifier.heightIn(min = 4.dp))
    BlueHourRow(state = state)
    Spacer(modifier = Modifier.heightIn(min = 12.dp))
    DayTimeline(state = state, now = now)
    Spacer(modifier = Modifier.heightIn(min = 16.dp))
    SunMoonRow(state = state)
    Spacer(modifier = Modifier.heightIn(min = 12.dp))
    DaySummary3Days(summary = summary)
    Spacer(modifier = Modifier.heightIn(min = 12.dp))
    DaySwitcher(current = state.date, onChange = onDateChange)
  }
}

@Composable
private fun PlaceHeader(state: NowState, now: Instant) {
  val place = state.point?.let { "${it.latDeg.toString().replace('.', ',')}, ${it.lonDeg.toString().replace('.', ',')}" }
    ?: stringResource(R.string.now_place_unknown)
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = place, style = MaterialTheme.typography.bodyMedium)
    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = formatDate(state.date),
        style = MaterialTheme.typography.headlineMedium,
      )
      Text(
        text = "${formatClock(now, state.zoneId)} · ${offsetLabel(state.zoneId)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun HeroCard(state: NowState, now: Instant) {
  val anchor = remember(state, now) { nearestEventAnchor(state, now) }
  if (anchor != null) {
    Surface(
      modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = stringResource(anchor.nameRes).uppercase(),
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.heightIn(min = 4.dp))
        Text(
          text = countdownText(anchor = anchor, now = now),
          style = LargeNumberTextStyle,
        )
        Spacer(modifier = Modifier.heightIn(min = 4.dp))
        Text(
          text = formatClock(anchor.start, state.zoneId),
          style = MaterialTheme.typography.bodySmall,
        )
      }
    }
  } else {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
      Box(Modifier.padding(16.dp).fillMaxSize()) {
        Text(
          text = stringResource(nullEventRes(state)),
          style = LargeNumberTextStyle,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun RiseSetRow(state: NowState) {
  val se = state.sunEvents
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    MiniStat(
      modifier = Modifier.weight(1f),
      label = stringResource(R.string.now_rise),
      value = se?.rise?.let { formatClock(it, state.zoneId) }
        ?: stringResource(R.string.now_not_rise),
    )
    MiniStat(
      modifier = Modifier.weight(1f),
      label = stringResource(R.string.now_set),
      value = se?.set?.let { formatClock(it, state.zoneId) }
        ?: stringResource(R.string.now_not_set),
    )
  }
}

@Composable
private fun BlueHourRow(state: NowState) {
  if (state.blueWindows.isNotEmpty()) {
    val text = state.blueWindows.joinToString(" · ") { formatWindow(it, state.zoneId) }
    MiniStat(label = stringResource(R.string.now_blue_hour), value = text, center = false)
    Spacer(modifier = Modifier.heightIn(min = 4.dp))
  }
}

// ---------------------------------------------------------------------------
// «Полоса дня» (M1-04c) и сводка на 3 дня.
// ---------------------------------------------------------------------------

/** Часы подписи полосы: 0/6/12/18/24. */
private val nowHourTicks = listOf(0, 6, 12, 18, 24)

/** Местный «момент» часового маркера [hour] на [date] в [zoneId] (24 → следующие 00:00). */
private fun hourInstant(hour: Int, date: java.time.LocalDate, zoneId: ZoneId): Instant {
  val h = if (hour == 24) 0 else hour
  val d = if (hour == 24) date.plusDays(1) else date
  return d.atTime(h, 0).atZone(zoneId).toInstant()
}

@Composable
private fun DayTimeline(state: NowState, now: Instant) {
  val palette = LocalTimelinePalette.current
  val (dayStart, dayEnd) = remember(state.date, state.zoneId) {
    DayTimeline.localDayWindow(state.date, state.zoneId)
  }
  val segments = remember(
    state.date, state.zoneId,
    state.sunEvents, state.goldenWindows, state.blueWindows,
  ) {
    DayTimeline.segments(state.date, state.zoneId, state.sunEvents, state.goldenWindows, state.blueWindows)
  }
  val today = remember(state.zoneId) { java.time.LocalDate.now(state.zoneId) }
  val showNowMarker = state.date == today
  val nowColor = MaterialTheme.colorScheme.primary

  Column(Modifier.fillMaxWidth()) {
    Text(
      text = stringResource(R.string.now_timeline_title),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(bottom = 8.dp),
    )
    var canvasWidth by remember { mutableStateOf(0f) }
    Box(Modifier.fillMaxWidth().onSizeChanged { canvasWidth = it.width.toFloat() }) {
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 56.dp)
          .padding(top = 2.dp, bottom = 2.dp),
      ) {
        val h = size.height
        for (seg in segments) {
          val x1 = DayTimeline.fractionOfBar(seg.start, dayStart, dayEnd) * canvasWidth
          val x2 = DayTimeline.fractionOfBar(seg.end, dayStart, dayEnd) * canvasWidth
          drawRect(
            color = palette.colorFor(seg.type),
            topLeft = Offset(x1, 0f),
            size = Size(x2 - x1, h),
          )
        }
        if (showNowMarker) {
          val x = DayTimeline.fractionOfBar(now, dayStart, dayEnd) * canvasWidth
          drawLine(
            color = nowColor,
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = 2.dp.toPx(),
          )
        }
      }
      // Подписи часов 0/6/12/18/24 — по ширине полосы (px → dp через локальную плотность).
      val density = LocalDensity.current.density
      for (hour in nowHourTicks) {
        val frac = DayTimeline.fractionOfBar(hourInstant(hour, state.date, state.zoneId), dayStart, dayEnd)
        val xpx = (frac * canvasWidth).coerceIn(16f, maxOf(16f, canvasWidth - 16f))
        Text(
          text = hour.toString(),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier
            .offset(x = androidx.compose.ui.unit.Dp(xpx / density))
            .width(32.dp)
            .wrapContentSize(Alignment.Center),
        )
      }
    }
  }
}

@Composable
private fun DaySummary3Days(summary: List<NowState>) {
  Column(
    Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = stringResource(R.string.now_summary_title),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(bottom = 4.dp),
    )
    if (summary.isEmpty()) {
      Text(
        text = stringResource(R.string.now_point_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      summary.forEach { DaySummaryCard(state = it) }
    }
  }
}

@Composable
private fun DaySummaryCard(state: NowState) {
  val phaseText = state.moonInfo?.let { stringResource(phaseRes(it.phase)) }
    ?: stringResource(R.string.now_event_none)
  Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
          text = stringResource(R.string.now_summary_date, formatDate(state.date)),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = phaseText,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      SummaryField(labelRes = R.string.now_event_sunrise, value = sunriseValue(state))
      SummaryField(labelRes = R.string.now_event_sunset, value = sunsetValue(state))
      SummaryField(labelRes = R.string.now_event_golden_hour, value = goldenValue(state))
    }
  }
}

@Composable
private fun sunriseValue(state: NowState): String =
  state.sunEvents?.rise?.let { formatClock(it, state.zoneId) }
    ?: stringResource(R.string.now_sunrise_absent)

@Composable
private fun sunsetValue(state: NowState): String =
  state.sunEvents?.set?.let { formatClock(it, state.zoneId) }
    ?: stringResource(R.string.now_sunset_absent)

@Composable
private fun goldenValue(state: NowState): String =
  if (state.goldenWindows.isEmpty()) stringResource(R.string.now_event_none)
  else state.goldenWindows.joinToString(" · ") { formatWindow(it, state.zoneId) }

@Composable
private fun SummaryField(labelRes: Int, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(
      text = stringResource(labelRes),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.heightIn(min = 4.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun SunMoonRow(state: NowState) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      modifier = Modifier.weight(1f).heightIn(min = 96.dp),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
    ) {
      CardInner(titleRes = R.string.now_sun_title) {
        SunInfo(state.sunPosition)
      }
    }
    Surface(
      modifier = Modifier.weight(1f).heightIn(min = 96.dp),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
    ) {
      CardInner(titleRes = R.string.now_moon_title) {
        MoonInfoCard(state.moonInfo)
      }
    }
  }
}

@Composable
private fun SunInfo(position: ru.titeha.svetoplan.core.model.SkyPosition?) {
  if (position == null) {
    Text(
      text = stringResource(R.string.now_point_hint),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  } else {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      AngleRow(labelRes = R.string.now_azimuth_label, value = position.azDeg)
      AngleRow(labelRes = R.string.now_altitude_label, value = position.altDeg)
    }
  }
}

@Composable
private fun MoonInfoCard(info: ru.titeha.svetoplan.core.model.MoonInfo?) {
  if (info == null) {
    Text(
      text = stringResource(R.string.now_point_hint),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  } else {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text = stringResource(R.string.now_moon_fraction, percent(info.fraction)),
        style = LargeNumberTextStyle,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.heightIn(min = 4.dp))
      Text(
        text = stringResource(phaseRes(info.phase)),
        style = MaterialTheme.typography.bodyMedium,
      )
    }
  }
}

@Composable
private fun CardInner(titleRes: Int, content: @Composable () -> Unit) {
  Column(
    modifier = Modifier.padding(16.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = stringResource(titleRes).uppercase(),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    content()
  }
}

@Composable
private fun AngleRow(labelRes: Int, value: Double) {
  Text(
    text = stringResource(labelRes) + " " + stringResource(R.string.now_angle_value, angle(value)),
    style = LargeNumberTextStyle,
  )
}

@Composable
private fun DaySwitcher(current: java.time.LocalDate, onChange: (java.time.LocalDate) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    SwitchButton(stringResource(R.string.now_day_today), selected = current.isToday(), onClick = { onChange(java.time.LocalDate.now()) })
    Spacer(modifier = Modifier.heightIn(min = 8.dp))
    SwitchButton(stringResource(R.string.now_day_tomorrow), selected = current.isTomorrow(), onClick = { onChange(java.time.LocalDate.now().plusDays(1)) })
    Spacer(modifier = Modifier.heightIn(min = 8.dp))
    SwitchButton(stringResource(R.string.now_day_plus_three), selected = current.isPlusThree(), onClick = { onChange(java.time.LocalDate.now().plusDays(3)) })
  }
}

@Composable
private fun MiniStat(
  label: String,
  value: String,
  center: Boolean = true,
  modifier: Modifier = Modifier.fillMaxWidth(),
) {
  Column(
    modifier = modifier,
    horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.heightIn(min = 4.dp))
    Text(
      text = value,
      style = LargeNumberTextStyle,
      textAlign = if (center) TextAlign.Center else TextAlign.Start,
    )
  }
}

@Composable
private fun SwitchButton(label: String, selected: Boolean, onClick: () -> Unit) {
  val shape = RoundedCornerShape(12.dp)
  val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
  val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
  Surface(
    modifier = Modifier.heightIn(min = 48.dp),
    shape = shape,
    color = bg,
    contentColor = content,
    onClick = onClick,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
  }
}

// ---------------------------------------------------------------------------
// Пустые состояния.
// ---------------------------------------------------------------------------

@Composable
private fun NoPointCard(onDemoClick: () -> Unit) {
  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Text(
      text = stringResource(R.string.now_point_hint),
      style = MaterialTheme.typography.headlineMedium,
    )
    Spacer(modifier = Modifier.heightIn(min = 8.dp))
    Text(
      text = stringResource(R.string.now_demo_hint),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.heightIn(min = 16.dp))
    Surface(
      modifier = Modifier.heightIn(min = 48.dp),
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      onClick = onDemoClick,
    ) {
      Text(
        text = stringResource(R.string.now_demo_moscow),
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
      )
    }
  }
}

@Composable
private fun OutOfRangeCard() {
  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = stringResource(R.string.now_out_of_range),
      style = MaterialTheme.typography.headlineMedium,
      textAlign = TextAlign.Center,
    )
  }
}

// ---------------------------------------------------------------------------
// Вспомогательные элементы (якоря события и отсчёт).
// ---------------------------------------------------------------------------

/** Событие-якорь: имя (ресурс), начало и (для интервалов) конец. */
private data class EventAnchor(
  val nameRes: Int,
  val start: Instant,
  val end: Instant?,
)

/**
 * Якорь события: сначала идущий интервал ([now] в [start, end)); ближайшее будущее событие
 * (start > now); если на сегодня событий нет — `null` (HeroCard показывает полярные подписи или
 * «События на сегодня закончились»). Прошедшие события не выбираются.
 */
private fun nearestEventAnchor(state: NowState, now: Instant): EventAnchor? {
  val anchors = buildAnchors(state)
  if (anchors.isEmpty()) return null
  val running = anchors.firstOrNull { it.end != null && now >= it.start && now < it.end }
  if (running != null) return running
  val future = anchors.filter { it.start > now }
  if (future.isNotEmpty()) return future.minByOrNull { it.start }
  return null
}

/** Ресурс строки для HeroCard, когда на сегодня нет событий: полярные подписи или их отсутствие. */
private fun nullEventRes(state: NowState): Int {
  val sunEvents = state.sunEvents
  return when {
    sunEvents == null || sunEvents.rise == null -> R.string.now_polar_not_rise
    sunEvents.set == null -> R.string.now_polar_not_set
    else -> R.string.now_no_events_today
  }
}

private fun buildAnchors(state: NowState): List<EventAnchor> {
  val list = mutableListOf<EventAnchor>()
  state.sunEvents?.let { se ->
    se.rise?.let { list.add(EventAnchor(R.string.now_event_sunrise, it, null)) }
    se.set?.let { list.add(EventAnchor(R.string.now_event_sunset, it, null)) }
  }
  state.goldenWindows.forEach { list.add(EventAnchor(R.string.now_event_golden_hour, it.start, it.end)) }
  state.blueWindows.forEach { list.add(EventAnchor(R.string.now_event_blue_hour, it.start, it.end)) }
  return list
}

/** Формат обратного отсчёта для [anchor] относительно [now]. */
@Composable
private fun countdownText(anchor: EventAnchor, now: Instant): String {
  val name = stringResource(anchor.nameRes)
  return when {
    anchor.end != null && now >= anchor.start && now < anchor.end -> {
      val endRem = kotlin.math.abs(Duration.between(now, anchor.end).toMillis())
      stringResource(R.string.now_countdown_in_progress, name, formatCountdown(endRem))
    }
    else -> {
      // Якорь — только будущее или идущий объект; прошедшие не выбираются (nearestEventAnchor).
      val remMs = Duration.between(now, anchor.start).toMillis()
      stringResource(R.string.now_countdown_before, formatCountdown(remMs))
    }
  }
}

// ---------------------------------------------------------------------------
// Форматирование.
// ---------------------------------------------------------------------------

private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")

private fun formatClock(instant: Instant, zoneId: ZoneId): String =
  instant.atZone(zoneId).format(clockFormat)

private fun formatWindow(window: TimeInterval, zoneId: ZoneId): String =
  "${formatClock(window.start, zoneId)}–${formatClock(window.end, zoneId)}"

@Composable
private fun formatCountdown(ms: Long): String {
  // Компактный отсчёт: при >24 ч — «N д ЧЧ:ММ», иначе «ЧЧ:ММ» (без секунд).
  val totalMinutes = ms / 60_000
  val days = totalMinutes / (60 * 24)
  val hours = (totalMinutes % (60 * 24)) / 60
  val minutes = totalMinutes % 60
  return if (days > 0) {
    stringResource(R.string.now_countdown_days, days, pad(hours), pad(minutes))
  } else {
    "${pad(hours)}:${pad(minutes)}"
  }
}

private fun pad(n: Long): String = if (n < 10) "0$n" else n.toString()

private fun formatDate(date: java.time.LocalDate): String =
  date.format(DateTimeFormatter.ofPattern("d MMM", Locale("ru")))

private fun offsetLabel(zoneId: ZoneId): String {
  val totalMin = zoneId.rules.getOffset(Instant.now()).totalSeconds / 60
  val sign = if (totalMin >= 0) "+" else "-"
  val abs = kotlin.math.abs(totalMin)
  return "UTC$sign${(abs / 60).toLong()}:${pad(abs.toLong() % 60)}"
}

private fun angle(value: Double): String = String.format(Locale.ROOT, "%.0f", value)

private fun percent(fraction: Double): String = String.format(Locale.ROOT, "%.0f", fraction * 100)

private fun phaseRes(phase: ru.titeha.svetoplan.core.model.MoonPhase): Int = when (phase) {
  ru.titeha.svetoplan.core.model.MoonPhase.NEW -> R.string.now_phase_new
  ru.titeha.svetoplan.core.model.MoonPhase.WAXING_CRESCENT -> R.string.now_phase_waxing_crescent
  ru.titeha.svetoplan.core.model.MoonPhase.FIRST_QUARTER -> R.string.now_phase_first_quarter
  ru.titeha.svetoplan.core.model.MoonPhase.WAXING_GIBBOUS -> R.string.now_phase_waxing_gibbous
  ru.titeha.svetoplan.core.model.MoonPhase.FULL -> R.string.now_phase_full
  ru.titeha.svetoplan.core.model.MoonPhase.WANING_GIBBOUS -> R.string.now_phase_waning_gibbous
  ru.titeha.svetoplan.core.model.MoonPhase.LAST_QUARTER -> R.string.now_phase_last_quarter
  ru.titeha.svetoplan.core.model.MoonPhase.WANING_CRESCENT -> R.string.now_phase_waning_crescent
}

private fun java.time.LocalDate.isToday(): Boolean = this.equals(java.time.LocalDate.now())

private fun java.time.LocalDate.isTomorrow(): Boolean =
  this.equals(java.time.LocalDate.now().plusDays(1))

private fun java.time.LocalDate.isPlusThree(): Boolean =
  this.equals(java.time.LocalDate.now().plusDays(3))
