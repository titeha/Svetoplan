package ru.titeha.svetoplan.feature.ar

import android.app.Activity
import android.content.Context
import android.content.Context.SENSOR_SERVICE
import android.content.ContextWrapper
import android.view.Display
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.titeha.svetoplan.R
import ru.titeha.svetoplan.platform.sensors.OrientationAccuracy
import ru.titeha.svetoplan.platform.sensors.OrientationListener
import ru.titeha.svetoplan.platform.sensors.OrientationProvider
import ru.titeha.svetoplan.platform.sensors.OrientationReading
import ru.titeha.svetoplan.ui.theme.LargeNumberTextStyle
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Экран AR-визира — прототип оверлея (M0-06a, 05-UI-UX.md §4.5, 02-TECH-SPEC.md §9).
 *
 * Камера **не подключена** (это M5): фон — заглушка. Оверлей рисует горизонт, кардинальные
 * точки N/E/S/W относительно текущего курса и текущий азимут цифрами. Работает в портрете
 * и в ландшафте (маппинг датчика под `Display.getRotation` делает `OrientationProvider`).
 * Если датчиков ориентации нет — показывает «AR недоступен» без краша.
 */
@Composable
fun ArScreen(modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val mainHandler = remember { Handler(Looper.getMainLooper()) }

  var available by remember { mutableStateOf(false) }
  var reading by remember { mutableStateOf<OrientationReading?>(null) }

  DisposableEffect(context) {
    val sensorManager = context.getSystemService(SENSOR_SERVICE) as? SensorManager
    val display = context.findActivity()?.let { activityDisplay(it) }

    if (sensorManager != null && display != null) {
      val provider = OrientationProvider(sensorManager, display, null)
      provider.listener = object : OrientationListener {
        override fun onAvailabilityChanged(isAvailable: Boolean) {
          mainHandler.post { available = isAvailable }
        }

        override fun onOrientationChanged(r: OrientationReading) {
          mainHandler.post { reading = r }
        }
      }
      provider.start()
      onDispose {
        provider.stop()
        provider.listener = null
      }
    } else {
      // Сенсорный менеджер или дисплей недоступны — честно сообщаем, что AR недоступен.
      mainHandler.post { available = false }
      onDispose { }
    }
  }

  ArContent(available = available, reading = reading, modifier = modifier)
}

/**
 * Содержимое AR-экрана: оверлей при наличии датчиков или состояние «AR недоступен».
 * Курс и точность — из [reading]; пока измерения не пришли, курс = 0°.
 */
@Composable
private fun ArContent(
  available: Boolean,
  reading: OrientationReading?,
  modifier: Modifier = Modifier,
) {
  val headingDeg = reading?.azimuthDeg ?: 0.0
  val colors = MaterialTheme.colorScheme

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    if (available) {
      ArOverlay(headingDeg = headingDeg, accuracy = reading?.accuracy, colors = colors)
    } else {
      UnavailableContent()
    }
  }
}

/**
 * Полный оверлей: верхняя панель, горизонт, кардинальные точки, курс снизу.
 * Корень — [Box] (слои поверх друг друга): в Column первый fillMaxSize-ребёнок съедал
 * всю высоту, и горизонт/кольцо/курс получали высоту 0 и не рисовались.
 */
@Composable
private fun ArOverlay(
  headingDeg: Double,
  accuracy: OrientationAccuracy?,
  colors: androidx.compose.material3.ColorScheme,
) {
  val ringColor = colors.onBackground
  val accent = colors.primary
  val muted = colors.onSurfaceVariant

  // Подписи кардинальных точек: азимут точки (по часовой от севера) + текст.
  // Измерение текста кэшируем — в hot path только вычисление позиций (§9.4).
  val cardinalLabels = listOf(
    stringResource(R.string.ar_cardinal_n) to 0.0,
    stringResource(R.string.ar_cardinal_e) to 90.0,
    stringResource(R.string.ar_cardinal_s) to 180.0,
    stringResource(R.string.ar_cardinal_w) to 270.0,
  )
  val textMeasurer = rememberTextMeasurer()
  val labelStyle = TextStyle(color = ringColor, fontSize = 20.sp)
  val labelLayouts = remember(cardinalLabels, labelStyle) {
    cardinalLabels.map { (text, bearing) -> textMeasurer.measure(text, labelStyle) to bearing }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    // Полупрозрачная верхняя панель (§4.5): заголовок + точность компаса.
    Box(Modifier.fillMaxSize().padding(16.dp)) {
      Text(
        text = stringResource(R.string.title_ar),
        style = MaterialTheme.typography.titleMedium,
        color = colors.onBackground,
      )
      Text(
        text = accuracyText(accuracy),
        style = MaterialTheme.typography.labelMedium,
        color = accent,
        modifier = Modifier.align(Alignment.TopEnd),
      )
    }

    // Горизонт + кольцо + маркер «впереди» (геометрия, без текста).
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width / 2f
      val cy = size.height / 2f
      val radius = min(size.width, size.height) * 0.32f
      val horizonY = size.height * 0.55f

      // Горизонт (§4.5 «—— горизонт»).
      drawLine(color = accent, start = Offset(0f, horizonY), end = Offset(size.width, horizonY), strokeWidth = 2.dp.toPx())

      // Компасное кольцо.
      drawCircle(color = ringColor, radius = radius, center = Offset(cx, cy), style = Stroke(width = 1.5.dp.toPx()))

      // Маркер «впереди» (верх кольца) — куда смотрит телефон.
      drawLine(color = accent, start = Offset(cx, cy - radius), end = Offset(cx, cy - radius + 12.dp.toPx()), strokeWidth = 3.dp.toPx())

      // Кардинальные точки на кольце: экранный угол (по часовой от верха) = азимут − курс,
      // чтобы С оказался там, где физически север (§9.3). Буквы не поворачиваем — всегда
      // читаемы; подписи чуть снаружи кольца, чтобы не пересекаться с его линией.
      val labelRadius = radius + 18.dp.toPx()
      for ((layout, bearing) in labelLayouts) {
        val angle = Math.toRadians(bearing - headingDeg)
        val lx = cx + labelRadius * sin(angle).toFloat()
        val ly = cy - labelRadius * cos(angle).toFloat()
        drawText(
          textLayoutResult = layout,
          topLeft = Offset(lx - layout.size.width / 2f, ly - layout.size.height / 2f),
        )
      }
    }

    // Нижний блок: курс цифрами + кардинальное название (крупно, §3.4).
    Column(
      modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = stringResource(R.string.ar_heading_label),
        style = MaterialTheme.typography.labelLarge,
        color = muted,
      )
      Text(
        text = stringResource(R.string.ar_heading_value, headingDeg.roundToInt()),
        style = LargeNumberTextStyle,
        color = colors.onBackground,
        textAlign = TextAlign.Center,
      )
      Text(
        text = stringResource(bearingLineForHeading(headingDeg).cardinalLabelRes),
        style = MaterialTheme.typography.titleMedium,
        color = accent,
      )
    }
  }
}

/** Состояние «AR недоступен»: заголовок + объяснение, без краха (05-UI-UX.md §5). */
@Composable
private fun UnavailableContent() {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.padding(24.dp),
  ) {
    Text(
      text = stringResource(R.string.ar_unavailable_title),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Text(
      text = stringResource(R.string.ar_unavailable_desc),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(top = 8.dp),
    )
  }
}

// --- helpers -------------------------------------------------------------

/** Найти Activity в цепочке контекста (без жёсткого каста LocalContext). */
private fun Context.findActivity(): Activity? {
  var ctx: Context? = this
  while (ctx is ContextWrapper) {
    if (ctx is Activity) return ctx
    ctx = ctx.baseContext
  }
  return null
}

/** Текущий дисплей активности (для маппинга ориентации датчика под поворот экрана). */
@Suppress("DEPRECATION")
private fun activityDisplay(activity: Activity): Display? = activity.windowManager.defaultDisplay

/** Точность компаса текстом для плашки (§9.1). */
@Composable
private fun accuracyText(accuracy: OrientationAccuracy?): String {
  val res = when (accuracy) {
    OrientationAccuracy.HIGH -> R.string.ar_accuracy_high
    OrientationAccuracy.MEDIUM -> R.string.ar_accuracy_medium
    else -> R.string.ar_accuracy_low
  }
  return stringResource(R.string.ar_compass_accuracy, stringResource(res))
}
