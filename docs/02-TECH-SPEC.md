# 02. Техническая спецификация — «Светоплан»

Версия 0.1 · 24.12.2026 · для ИИ-архитектора и агента-кодера

## 1. Архитектура

Один Gradle-модуль `:app`. Чистая логика — в пакетах `core/` без импортов Android; UI — Compose;
платформенные адаптеры — тонкие. Это упрощает юнит-тесты и повторяет подход ShiftAlarm.

```
UI (Compose, ViewModel)
        │
        ▼
Domain / use cases (Kotlin, coroutines, Flow)
        │
        ├── core/astro   — эфемериды (обёртка almanac)
        ├── core/calc    — экспозиция, ND, ГРИП, FoV, NPF, таймлапс, тень
        ├── core/geo     — расстояние, азимут, угол места, поиск ракурса
        └── core/model   — общие data-классы
        │
        ▼
Data / platform (Room, DataStore, LocationManager, SensorManager, CameraX, osmdroid,
                 RuStore Billing, AlarmManager, AppWidgetProvider)
```

Запрещено: импортировать Android в `core/*`; вызывать сеть из `core/*`; использовать Google Play
Services, Google Maps, FusedLocation, ARCore, Firebase, рекламные SDK.

## 2. Стек и версии

| Компонент | Версия / решение |
|---|---|
| Язык | Kotlin 2.5.0 (almanac требует 2.5; проверить AGP) |
| AGP | 8.13.x |
| JDK | 21 (JBR от Android Studio) |
| compileSdk / targetSdk | 36 |
| minSdk | 26 |
| UI | Jetpack Compose, Material 3, BOM 2025.09.01+ |
| Навигация | Navigation Compose |
| Хранение | Room 2.7.x, DataStore Preferences 1.1.x |
| Карта | osmdroid 6.1.x + OpenStreetMap |
| Камера | CameraX (стабильная 1.5.x+) |
| Астрономия | `openwatersio/almanac` Kotlin/JVM, MIT, v0.16.0+, vendor |
| Сеть | нет (кроме тайлов карты и RuStore Billing) |
| Биллинг | RuStore Billing SDK (только при `HAS_BILLING=true`) |
| Тесты | JUnit 4, androidx.test, Robolectric не обязателен |
| Сборка | Gradle wrapper, version catalog, R8 в release |

Kotlin 2.5.0 — требование almanac; если AGP/Compose не совместимы, допустимо 2.4.x при условии
компиляции исходников almanac в составе app. Решение фиксируется в M1 и в README.

## 3. Пакеты

```
ru.titeha.svetoplan
├── app/                  App, AppContainer (ручной DI), MainActivity
├── ui/theme/             цвета, типографика, темы (dark/light/red)
├── core/
│   ├── model/            GeoPoint, SkyPosition, SunEvents, MoonInfo, PlanDraft...
│   ├── astro/            Ephemeris interface + AlmanacEphemeris
│   ├── calc/             Exposure, NdFilter, Dof, Fov, Npf, Timelapse, Flash, Shadow
│   └── geo/              GeoMath, AlignmentSearch
├── data/                 Room entities/DAO, repositories, JSON export/import, DataStore
├── feature/
│   ├── now/              «Сейчас»
│   ├── planner/          карта, таймлайн, поиск ракурса
│   ├── ar/               AR-визир
│   ├── calc/             экраны калькуляторов, таймер ND
│   ├── saved/            места и планы
│   └── settings/         настройки, диагностика, о приложении
└── platform/
    ├── location/         LocationManager
    ├── sensors/          ориентация, компас, склонение
    ├── camera/           CameraX
    ├── map/              osmdroid
    ├── billing/          RuStore Billing / fake
    ├── notifications/    AlarmManager, BootReceiver
    └── widget/           AppWidgetProvider
```

## 4. Астрономическое ядро

### 4.1. Библиотека

- Репозиторий: `https://github.com/openwatersio/almanac` (MIT).
- Kotlin/JVM, `minSdk 26`, JDK 17 toolchain, JVM 8 bytecode, без runtime-данных и сети.
- Кладём в `vendor/almanac` (можно git submodule), сохраняем `LICENSE`, `NOTICE`,
  `typescript/package.json`; фиксируем commit SHA в `vendor/almanac/COMMIT`.
- Подключение — `includeBuild("vendor/almanac/kotlin")` и зависимость
  `io.openwaters:almanac:<версия>`; либо копия исходников в `app` (если metadata не сходится).
- **Проверка на Android обязательна:** README библиотеки говорит «Android device validation
  pending». В M1 делаем инструментальный smoke на 3 устройствах и emulator API 26.
- Запасной вариант: портировать нужные функции Astronomy Engine (MIT, Don Cross) или
  реализовать NOAA/Meeus в `core/astro`. Не начинать с этого, пока almanac работает.

### 4.2. API (проверено по CONTRACT.md)

```kotlin
val observer = Observer(latDeg, lonDeg, elevationM)
val sun = sunAltAz(instant, observer)            // azDeg, altDeg (refracted)
val moon = moonAltAz(instant, observer)          // azDeg, altDeg (refracted, parallax)
val events = sunEvents(dayStartUtc, dayEndUtc, observer, heightAboveGroundM = eyeHeightM)
// kind: rise, set, civilDawn, civilDusk, nauticalDawn, nauticalDusk,
//       astroDawn, astroDusk, transit
val moonEvents = moonEvents(dayStartUtc, dayEndUtc, observer, heightAboveGroundM = eyeHeightM)
val altEvents = sunAltitudeEvents(dayStartUtc, dayEndUtc, observer, altitudeDeg = 6.0)
// kind: rising, falling
val moonInfo = moonIllumination(instant)         // fraction, phaseAngleDeg, phase, waxing
val core = starAltAz(raDeg = 266.4167, decDeg = -29.0078, instant, observer)
```

- Время — `java.time.Instant` (UTC); окна полуоткрытые `[start, end)`.
- `sunEvents` уже включает гражданские/навигационные/астрономические сумерки и транзит.
- `sunAltitudeEvents` — для золотого/синего часа (границы −6°, −4°, +6°).
- `starAltAz` — координаты J2000 ICRS, без собственного движения; для ядра Галактики
  (RA 17h45m40.04s = 266.4167°, Dec −29°00′28.1″ = −29.0078°) этого достаточно.

### 4.3. Определения и интервалы

| Событие | Условие (высота центра Солнца) |
|---|---|
| Восход/закат | верхний край + рефракция (almanac `sunEvents`) |
| Гражданские сумерки | −0.833°…−6° |
| Навигационные сумерки | −6°…−12° |
| Астрономические сумерки | −12°…−18° |
| Золотой час (PhotoPills) | −4°…+6° |
| Синий час | −6°…−4° |
| Солнечный полдень | `transit` из `sunEvents` |

- Утренние окна — по событиям `rising`, вечерние — `falling`.
- Если событие не пересекается (полярный день/ночь) — интервал `null`, UI показывает
  «Солнце не заходит» / «Солнце не восходит»; не показывать 00:00 или NaN.
- Настройка «определение золотого часа: PhotoPills / классическое (0°…+6°)»; по умолчанию
  PhotoPills.
- Восход/закат для высоких широт: almanac может вернуть пустой список пересечений — это норма,
  не ошибка.

### 4.4. Точность

- Восход/закат/сумерки/золотой/синий час: ±2 мин (UI показывает минуты; секунды не нужны).
- Азимут/высота: ±0.5° (внутри — double, показываем 0.1°).
- Проверка: fixtures almanac (JPL Horizons, USNO, Espenak) + 6 контрольных точек:
  Москва, Сочи, Мурманск (полярный день), Норильск, Владивосток, Калининград; 21.03, 21.06,
  21.09, 21.12. Эталон — timeanddate/NOAA/USNO; расхождения фиксировать в тесте.

### 4.5. Часовые пояса

- В v1.0: `ZoneId.systemDefault()` для устройства; для чужой точки — ручной выбор смещения
  UTC (например, `UTC+7`) и сохранение строки `zoneId`/`utcOffsetMin` в плане.
- Автоматический подбор часового пояса по координатам — v1.1 (нужна база или сеть).
- Все расчёты — в UTC; отображение — в выбранном поясе.

## 5. Млечный Путь

- Ядро: RA 266.4167°, Dec −29.0078° (J2000); `starAltAz`.
- Видимость: `core.altDeg > 0` и `sun.altDeg < -18°` (астрономическая ночь).
- Оценка ночи (v1.1): высота ядра в кульминации, фаза/освещённость Луны, длина тёмного окна;
  score = высота ядра − штраф за Луну; список лучших ночей.
- В v1.0: экран «Млечный Путь» с текущей высотой/азимутом и графиком высоты на выбранную дату;
  2D-полоса и AR-дуга — v1.1.
- Не считать «видимость» по галактической широте/пыли в v1.0; только геометрия.

## 6. Геодезия и поиск ракурса

### 6.1. Формулы

- Расстояние (haversine):
  `d = 2R·asin(√(sin²(Δφ/2) + cosφ₁·cosφ₂·sin²(Δλ/2)))`, `R = 6 371 000 м`.
- Азимут камера→объект:
  `θ = atan2(sinΔλ·cosφ₂, cosφ₁·sinφ₂ − sinφ₁·cosφ₂·cosΔλ)`, нормализовать в `[0, 360)`.
- Угол места объекта:
  `h = (subjectGroundM + subjectHeightM) − (cameraGroundM + eyeHeightM)`;
  `alt = atan2(h − d²/(2R), d)`; для `d < 1 км` кривизной можно пренебречь.
- Точка на расстоянии `d` по азимуту `θ` — стандартная формула destination point (для конца тени).

### 6.2. Алгоритм AlignmentSearch

Вход:

```kotlin
data class AlignmentRequest(
  val camera: GeoPoint, val cameraGroundM: Double, val eyeHeightM: Double,
  val subject: GeoPoint?, val subjectGroundM: Double, val subjectHeightM: Double,
  val targetAzimuthDeg: Double?, val targetAltitudeDeg: Double?,
  val body: Body,                 // SUN, MOON, MILKY_WAY
  val dateFrom: LocalDate, val dateTo: LocalDate,
  val toleranceAzDeg: Double = 1.0,
  val minBodyAltDeg: Double = -6.0, val maxBodyAltDeg: Double = 30.0
)
data class AlignmentHit(val instant: Instant, val azErrDeg: Double, val altErrDeg: Double,
                        val bodyAltDeg: Double, val bodyAzDeg: Double, val moonFraction: Double?)
```

- Если `subject != null`: `targetAzimuth = bearing(camera, subject)`,
  `targetAltitude = elevationAngle(camera, subject)`.
- Если `subject == null`: нужны `targetAzimuthDeg` и `targetAltitudeDeg` (пользователь задал).
- Для каждого дня диапазона:
  1. Взять локальное окно суток в `zoneId`, перевести в UTC.
  2. Для SUN/MOON — отфильтровать моменты, когда светило выше `minBodyAltDeg`; для MILKY_WAY —
     когда Солнце < −18° и ядро выше 0°.
  3. Грубый шаг 60 с: вычислить `az, alt`; `err = |Δaz| + |Δalt|` (Δaz — кратчайшая дуга).
  4. Найти локальный минимум; уточнить тернарным поиском/бисекцией в окне ±90 с до 1 с.
  5. Если `|Δaz| ≤ toleranceAz && |Δalt| ≤ toleranceAlt` (по умолчанию 1°) — добавить.
- Сортировка по `err`; вернуть топ-20 (или все, до 50).
- Для MILKY_WAY цель — ядро Галактики (`starAltAz`), а не Солнце/Луна.
- Производительность: 365 дней × 1440 минут = 525 600 вызовов; almanac быстрый, но на телефоне
  это может быть 2–10 с. Оптимизации: шаг 2 мин + уточнение; ранний выход по дню, где ошибка
  заведомо велика; запуск в `Dispatchers.Default`; прогресс `Flow<Int>`; отмена.
- Точность: результат должен совпадать с «грубым» перебором 1 с в пределах ±2 с по времени.

## 7. Тени

- Для высоты светила `alt > 0`:
  - коэффициент `r = 1 / tan(alt)` (в градусах: `tan(Math.toRadians(alt))`);
  - длина `L = h · r`;
  - азимут тени `azShadow = (azBody + 180) mod 360`.
- `alt ≤ 0` — тени нет; `alt > 85°` — тень под объектом (L < 0.09·h).
- Луна: если `moonAlt > 0` и `moonFraction ≥ 0.1`; иначе — «лунного света мало».
- На карте: конец тени = destination(cameraOrSubject, L, azShadow); линия и маркер; подпись.
- В AR: стрелка азимута тени; длина в метрах.
- «Подсветка рельефа» v1.0 — только визуально в AR (траектория Солнца поверх силуэта).
  DEM-горизонт — v1.1: `HorizonProfile` интерфейс, шаг по азимуту 1°, высота горизонта из
  тайлов SRTM 30 м; проверка `sunAlt > horizonAlt`. Не тащить DEM в v1.0.

## 8. Калькуляторы

Все формулы — в `core/calc`, `Double`, без Android. Входные единицы: мм, метры, секунды,
градусы; на границе UI — форматирование. Тесты — по примерам ниже.

### 8.1. Экспозиция

- `EV100 = log2(N² / t) − log2(ISO / 100)`.
- Эквивалентная экспозиция: сохранять `EV100`; при изменении одного параметра пересчитывать
  другой; показывать разницу в ступенях (стопах).
- Пресеты сцен (Sunny 16): солнце — EV100 15; облачно — 13; закат — 12; ночной город — 8;
  звёздное небо — −4…−6. Показывать как подсказку, не как истину.

### 8.2. ND-фильтр

- Ступени: `stops = log2(factor) = OD / 0.30103`.
- Сумма фильтров: `stopsTotal = Σ stops_i`.
- Новая выдержка: `t = t0 · 2^stopsTotal`.
- Формат: `< 0.5 с` — дробью `1/N`; иначе `X,XX с`; до 4 ч; больше — предупреждение.
- Пример: 1/125 с + 10 ступеней = 8,192 с → «8,2 с».
- OD: `OD = stops · 0.30103`; показывать 2 знака.

### 8.3. ГРИП и гиперфокал

- `H = f² / (N · c) + f` (мм); `c` — CoC, мм.
- `near = s(H − f) / (H + s − 2f)`; `far = s(H − f) / (H − s)` при `s < H`, иначе ∞.
- `s` — дистанция фокусировки, мм; `f` — фокусное, мм; `N` — диафрагма.
- CoC по умолчанию: полный кадр 0.030 мм; APS-C 0.020; MFT 0.015; 1" 0.011; телефон —
  по размеру сенсора (или 0.006). Дать пресеты и ручной ввод.
- Пример: 50 мм, f/8, 5 м, c = 0.03 → H ≈ 10.47 м; near ≈ 3.39 м; far ≈ 9.71 м.
- Макро — v1.1 (эффективная диафрагма, увеличение).

### 8.4. FoV и кроп

- `FOV = 2·atan(sensor / (2f))` по горизонтали/вертикали/диагонали.
- Кроп-фактор `= 43.27 / диагональ сенсора`; эквивалентное фокусное `= f · crop`.
- Пример: 50 мм на 36×24 → 39,6° × 27,0° × 46,8°.

### 8.5. NPF и 500

- 500: `t = 500 / (f · crop)`.
- NPF: `t = (35·N + 30·p) / f`, где `p` — шаг пикселя в мкм: `p = sensorWidthMm / pixelWidth ·
  1000`; `N` — диафрагма; `f` — фокусное, мм.
- Пример: 20 мм, f/2.8, p = 6 мкм → NPF 13,9 с; 500 → 25 с.
- Показывать обе величины и предупреждение: NPF консервативнее.

### 8.6. Таймлапс

- `frames = durationSec / intervalSec`; `videoSec = frames / fps`;
  `storageMb = frames · frameSizeMb` (оценка).
- Пример: 2 ч, интервал 5 с, 24 fps → 1440 кадров, 60 с видео.
- Предупреждение, если `storageMb` > свободного места (запросить `StatFs`).

### 8.7. Вспышка

- `GN = N · d` (ISO 100); `d = GN / N`; `GN_iso = GN · sqrt(ISO / 100)`.
- Пример: GN 40, f/8 → 5 м при ISO 100.

### 8.8. Дифракция (P0, Pro)

- Диаметр диска Эйри `D = 2.44 · λ · N` (λ = 550 нм → 0.00055 мм); сравнить с шагом пикселя.
- «Дифракционно ограниченная» диафрагма — где `D > 2·p`; показать предупреждение.
- Не выдавать за абсолютную истину; пояснять.

### 8.9. Тень

- См. §7. Калькулятор: высота объекта, высота светила → длина, коэффициент, азимут.

## 9. AR-визир

### 9.1. Ориентация

- Основной датчик: `Sensor.TYPE_ROTATION_VECTOR` (частота `SENSOR_DELAY_GAME`).
- Матрица: `SensorManager.getRotationMatrixFromVector(R, values)`.
- Для портрета/ландшафта — `remapCoordinateSystem` под `Display.getRotation()`.
- `SensorManager.getOrientation(R, orientation)` → azimuth (магнитный), pitch, roll.
- Магнитное склонение: `GeomagneticField(lat, lon, alt, time).declination`; добавить к
  магнитному азимуту (проверить знак на тестах).
- Сглаживание: экспоненциальный фильтр `α = 0.15` по кватерниону/углам; не сглаживать
  слишком сильно, иначе AR «плывёт».
- Точность: `SensorManager.getAccuracy()` / `onAccuracyChanged`; показывать «Компас: высокий/
  средний/низкий». При низкой — подсказка «восьмёрка», кнопка сброса.
- fallback: акселерометр + магнитометр; если нет — AR недоступен, кнопка скрыта.

### 9.2. Камера

- CameraX `PreviewView` + `ProcessCameraProvider`; задняя камера; без ARCore.
- FOV: `CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS` +
  `SENSOR_INFO_PHYSICAL_SIZE`; горизонтальный FOV = `2·atan(sensorWidth/(2f))`; fallback 60°.
- Разрешение preview — 720p/1080p; не гонять 4K.
- Разрешение CAMERA — runtime; отказ → экран-заглушка.

### 9.3. Проекция

- Направление (az, alt) → вектор в ENU:
  `x = cos(alt)·sin(az)`, `y = cos(alt)·cos(az)`, `z = sin(alt)`.
- Перевести в систему камеры через матрицу ориентации; если `z_cam > 0` (впереди) —
  `u = cx + f_px·x_cam/z_cam`, `v = cy − f_px·y_cam/z_cam`; `f_px = (W/2)/tan(hFov/2)`.
- Рисовать: горизонт, азимуты N/E/S/W, траекторию (по точкам каждые 5–10 мин), текущее
  положение, маркеры восхода/заката, границы золотого/синего часа.
- Траектория — для выбранной даты; переключение даты/времени в AR.
- Не рисовать объекты за спиной; корректно обрезать по границам экрана.

### 9.4. Производительность

- Расчёт эфемерид — не чаще 1 Гц; проекция — на кадре; рисовать в `Canvas`/`DrawScope`.
- Не аллоцировать в цикле; переиспользовать массивы.
- При сворачивании — освобождать камеру/датчики; при возврате — восстанавливать.
- Тайм-аут: если датчики не дают данных 3 с — сообщение «Компас недоступен».

## 10. Карта

- osmdroid 6.1.x; `TileSourceFactory.MAPNIK`; `Configuration.getInstance().userAgentValue =
  "ru.titeha.svetoplan/<version> (<contact>)"`.
- `MapView` в Compose через `AndroidView`; `setMultiTouchControls(true)`;
  `setTilesScaledToDpi(true)`; кнопка «север»; масштабная линейка.
- Маркеры: камера (иконка фотоаппарата/точка), объект (флажок), конец тени (полупрозрачный).
- Линии: `Polyline`/`Polygon`; цвета: Солнце — оранжевый, Луна — голубой, тень — серый,
  камера→объект — белый пунктир.
- Кэш тайлов: стандартный `osmdroid` кэш; ограничить размер; кнопка «Очистить кэш».
- Офлайн MBTiles — v1.1: `MapTileFileArchiveProvider`/архив; выбор файла через SAF; проверить
  API 6.1.x. В v1.0 — кэш и работа без сети на уже загруженных тайлах.
- Политика OSM: не качать массово; уважать `User-Agent`; атрибуция «© OpenStreetMap contributors»
  всегда на карте и в «О приложении».
- Яндекс/2ГИС карты в v1.0 не подключать (лицензии/ключи/зависимости).

## 11. Геолокация

- `LocationManager` (GPS + NETWORK + PASSIVE), `getLastKnownLocation` для старта.
- `requestLocationUpdates(minTimeMs = 1000, minDistanceM = 1f, listener)`; при уходе в фон —
  остановить (если не нужна запись трека; трек не нужен).
- Разрешения: `ACCESS_COARSE_LOCATION` и `ACCESS_FINE_LOCATION`; запрос при первом действии,
  объяснение до запроса; при отказе — ручной ввод/карта.
- Высота: `Location.hasAltitude()`; иначе 0; показывать «высота неизвестна».
- GPS выключен — предложить системные настройки, не блокировать.
- Никакого фонового трекинга; координаты не покидают устройство.

## 12. Данные

### 12.1. Room

```kotlin
@Entity(tableName = "locations")
data class LocationEntity(
  @PrimaryKey val id: String,
  val name: String,
  val lat: Double, val lon: Double,
  val elevationM: Double?,
  val notes: String,
  val createdAt: Long, val updatedAt: Long
)

@Entity(tableName = "plans")
data class PlanEntity(
  @PrimaryKey val id: String,
  val locationId: String?,
  val cameraLat: Double, val cameraLon: Double, val cameraElevationM: Double?,
  val eyeHeightM: Double,
  val subjectLat: Double?, val subjectLon: Double?,
  val subjectGroundM: Double?, val subjectHeightM: Double?,
  val dateTimeUtc: Long, val zoneId: String,
  val body: String,                 // SUN | MOON | MILKY_WAY
  val notes: String,
  val createdAt: Long, val updatedAt: Long
)

@Entity(tableName = "camera_presets")
data class CameraPresetEntity(
  @PrimaryKey val id: String, val name: String,
  val sensorWidthMm: Double, val sensorHeightMm: Double,
  val pixelWidth: Int, val pixelHeight: Int,
  val cropFactor: Double, val builtIn: Boolean
)
```

- Room v1; `exportSchema = true`, схемы в `app/schemas`.
- UUID строки; время — epoch millis UTC; `zoneId` — IANA или `UTC±HH:MM`.
- Индексы: `plans(dateTimeUtc)`, `plans(locationId)`.
- Репозитории: `LocationRepository`, `PlanRepository`, `PresetRepository`; `Flow`.
- DataStore: тема, единицы, высота глаз, goldenHourMode, lastLocation, proEntitlement (кэш),
  onboardingDone, notification settings.

### 12.2. Экспорт/импорт

```json
{
  "schema": 1,
  "exportedAt": "2026-12-24T10:00:00Z",
  "locations": [{"id":"...","name":"...","lat":55.75,"lon":37.61,"elevationM":150.0,"notes":""}],
  "plans": [{"id":"...","cameraLat":55.75,"cameraLon":37.61,"eyeHeightM":1.6,
             "dateTimeUtc":1790000000000,"zoneId":"Europe/Moscow","body":"SUN","notes":""}],
  "presets": [{"id":"ff","name":"Full Frame","sensorWidthMm":36.0,"sensorHeightMm":24.0,
               "pixelWidth":6000,"pixelHeight":4000,"cropFactor":1.0,"builtIn":true}]
}
```

- Экспорт через `ActivityResultContracts.CreateDocument("application/json")`.
- Импорт: `OpenDocument`, парсинг `org.json`, проверка `schema == 1`, предпросмотр количества,
  выбор «Добавить» / «Заменить»; не применять частично при ошибке.
- Никаких сетевых загрузок.

## 13. Биллинг RuStore

- Только при `HAS_BILLING=true` (BuildConfig); в debug — `FakeBilling` (мгновенно выдаёт Pro по
  нажатию «Тестовая покупка»).
- Товар: `pro_lifetime` (разовая покупка). Цена — в RuStore Console; UI берёт цену из продукта.
- Поток: `BillingClient` RuStore → `queryProducts` → `purchase` → подтверждение →
  `ProRepository.setPro(true)` + `purchaseToken` в DataStore → `restore` при старте.
- Офлайн: если покупка уже подтверждена — доверять кэшу; при наличии сети — обновить.
- Ошибки: отмена, нет сети, платёж отклонён — понятные сообщения; не блокировать Free.
- Никакого Google Billing; никаких внешних ссылок на оплату.
- **Организационно:** по данным ShiftAlarm на декабрь 2026, с 01.02.2026 RuStore Billing SDK
  только для ИП/ООО (сверить перед запуском); до этого
  `HAS_BILLING=false`, Free-версия. После регистрации ИП — включить флаг и товар.
- Проверка: sandbox-аккаунт RuStore, покупка/восстановление/возврат; логи без токенов.

## 14. Уведомления и виджет

- **Уведомления:** `AlarmManager.setAndAllowWhileIdle` (не exact) на ближайшее событие;
  после срабатывания — перепланировать следующее; `BootReceiver` на `BOOT_COMPLETED`,
  `TIME_SET`, `TIMEZONE_CHANGED`; `POST_NOTIFICATIONS` (API 33+).
- Напоминание за 15 мин до золотого часа; за 10 мин до восхода/заката (опция); лунные события —
  опция. Настройки — в DataStore.
- **Таймер ND:** foreground service с типом `specialUse` (или `mediaPlayback` не подходит) +
  постоянное уведомление; `WakeLock` не держать бесконечно; при завершении — звук/вибрация;
  альтернатива — `AlarmManager` при разрешении. В v1.0 таймер работает, пока приложение живо
  или сервис запущен; тест на Android 14+.
- **Виджет 4×1:** `AppWidgetProvider` + `RemoteViews`; показывает ближайшее событие и время;
  обновление `updatePeriodMillis = 1800000` + по изменению настроек/локации; тап → `MainActivity`.
  Без Compose для виджета (меньше размер).

## 15. Разрешения (манифест)

| Разрешение | Зачем | Когда спрашиваем |
|---|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | тайлы OSM, RuStore Billing | не спрашиваем (normal); карта работает и без сети |
| `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION` | текущая точка, азимуты | при первом «Сейчас»/AR; можно отказаться |
| `CAMERA` | AR-визир | при первом открытии AR |
| `POST_NOTIFICATIONS` | напоминания | при включении уведомлений (API 33+) |
| `VIBRATE` | таймер, напоминания | normal |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | таймер ND | при старте таймера |
| `RECEIVE_BOOT_COMPLETED` | перепланирование напоминаний | normal |
| `SCHEDULE_EXACT_ALARM` | не использовать в v1.0; только если решим точные напоминания | — |

Нет: `READ/WRITE_EXTERNAL_STORAGE` (SAF), `ACCESS_BACKGROUND_LOCATION`, `READ_PHONE_STATE`,
`QUERY_ALL_PACKAGES`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (только ссылка в настройки).

## 16. Приватность

- Нет аккаунтов, аналитики, рекламных и crash SDK.
- Локация/планы — только локально; экспорт — по кнопке; журнал — локальный, с очисткой.
- Сетевые запросы: тайлы карты (если включена онлайн-карта) и RuStore Billing; всё остальное —
  офлайн. В `core/*` нет сети.
- Политика конфиденциальности — короткая, на русском: «данные не собираются и не передаются».
- Разрешения объясняются до системного запроса; отказ не ломает приложение.

## 17. Сборка и подпись

- `applicationId = "ru.titeha.svetoplan"`, `namespace` тот же; `versionCode = 1`,
  `versionName = "1.0.0"`.
- `keystore.properties` (вне git): `storeFile`, `storePassword`, `keyAlias`, `keyPassword`;
  release подписывается им; без файла — debug-ключ только для смоук-теста R8.
- `isMinifyEnabled = true`, `shrinkResources = true`, proguard для Room/almanac/osmdroid/CameraX.
- Команды:
  - `./gradlew :app:assembleDebug`
  - `./gradlew :app:testDebugUnitTest`
  - `./gradlew :app:assembleRelease`
  - `./gradlew :app:lintRelease`
- JDK 21; `JAVA_HOME` — JBR Android Studio (см. README ShiftAlarm).
- Цель: base APK < 30 МБ; R8 не ломает almanac/osmdroid/CameraX (проверить на release).
- `vendor/almanac` — commit SHA в `vendor/almanac/COMMIT`; лицензии в `licenses/`.

## 18. Зависимости и лицензии

| Зависимость | Лицензия | Зачем |
|---|---|---|
| `openwatersio/almanac` | MIT | астрономия |
| osmdroid | Apache 2.0 | карта OSM |
| AndroidX / Compose / Room / DataStore / CameraX / Lifecycle | Apache 2.0 | UI, данные, камера |
| RuStore Billing SDK | по условиям RuStore | оплата |
| OpenStreetMap data | ODbL | карта, атрибуция |
| (Phase 2) llama.cpp | MIT | локальный ИИ |
| (Phase 2) GGUF-модель | лицензия модели (Qwen — Apache 2.0 и т.п.) | не входит в APK |

- Никаких GPL/AGPL зависимостей в APK.
- Все лицензии — в `licenses/` и на экране «О приложении».
- Не копировать ассеты/иконки/тексты PhotoPills, Sun Surveyor, LightPlan.

## 19. Тестирование

### 19.1. Юнит-тесты (JVM)

- `core/astro`: обёртка almanac; фикстуры; политика полярных дней; границы сумерек; часовые пояса.
- `core/calc`: примеры из §8; граничные значения (0, отрицательные, огромные ND, деление на 0).
- `core/geo`: haversine/азимут/угол места; destination; поиск ракурса на синтетических данных
  (Солнце на заданном азимуте).
- Форматирование: `1/125 + 10 стопов = 8,2 с`; `1/250 + 6 = 1/4 с`; `DoF 50/8/5 ≈ 3.39–9.71 м`.

### 19.2. Инструментальные

- Room: CRUD, экспорт/импорт (JSON), миграция v1 (схема).
- Биллинг: FakeBilling — покупка/восстановление/отмена; без сети.
- Виджет: обновление `RemoteViews` (по возможности).
- AR: smoke на устройстве (камера + датчики), не в CI.

### 19.3. Ручная матрица

- Android 14/16 (Pixel-подобный), Xiaomi HyperOS, Huawei без GMS, Samsung, Android 8 emulator.
- Тёмная/светлая/красная тема, крупный шрифт, поворот, airplane mode, отказ разрешений,
  полярный день (Мурманск, 21.06), полярная ночь (Мурманск, 21.12).
- AR: точность компаса, калибровка, 10 минут работы, нагрев/батарея.
- Поиск ракурса: 365 дней, прогресс, отмена, результат.
- ND-таймер: свёрнутое приложение, экран выключен, звук/вибрация.

### 19.4. Проверка «без Google»

- `unzip -l app-release.apk | grep -E "com.google.android.gms|firebase|ar.core"` — пусто
  (кроме допустимых AndroidX, не GMS).
- Установка на AOSP emulator без Google APIs; запуск «Сейчас», AR, калькуляторов.
- `aapt dump permissions` — только разрешения из §15.

## 20. Производительность и бюджеты

| Метрика | Бюджет |
|---|---|
| Холодный старт | ≤ 2,5 с (среднее устройство 2022+) |
| Эфемериды на день | ≤ 50 мс |
| Поиск ракурса 365 дней | ≤ 5 с (прогресс, отмена) |
| AR | ≥ 30 fps, память ≤ 250 МБ |
| APK base | ≤ 30 МБ (цель 25) |
| Батарея AR | ≤ 4% за 10 мин (ориентир) |
| Таймер ND | не более 1% в час в фоне (ориентир) |

## 21. Что нельзя делать

- Добавлять Google Play Services, Firebase, Google Maps, FusedLocation, ARCore, рекламу.
- Добавлять сеть в `core/*`; отправлять координаты/планы куда-либо.
- Добавлять новые зависимости без явного разрешения владельца.
- Менять `applicationId`, `minSdk`, `targetSdk`, название пакета без разрешения.
- Копировать UI/тексты/ассеты конкурентов; использовать их товарные знаки.
- Хардкодить цены/валюту; в биллинге — только цена из RuStore.
- Писать секреты/ключи в git; коммитить `keystore.properties`, `local.properties`.
- Использовать Python/батники в репозитории; сборка — только Gradle.

## 22. Точки расширения для Phase 2

- `AssistantEngine` интерфейс в `core/assistant` (без зависимостей): `suspend fun ask(...)`.
- `ToolRegistry` — функции приложения, доступные ИИ (см. `04-AI-ASSISTANT.md`).
- `HorizonProfile` — интерфейс для DEM-горизонта (v1.1).
- `MapTileProvider` — абстракция тайлов (OSM/офлайн/другие источники).
- `TimeZoneResolver` — ручной offset сейчас, база/сеть потом.

## 23. Политика ИИ и оптимизации

### 23.1. Два разных ИИ

| | Этап разработки | Рантайм приложения |
|---|---|---|
| Кто | ИИ-архитектор, ИИ-кодер, ревьюер | ИИ-помощник Phase 2 |
| Что делает | выводит формулы, предлагает алгоритмы, генерирует тесты, оптимизирует код | понимает вопрос, вызывает инструменты, объясняет результат |
| Числа | проверяются эталонами и тестами | берутся только из инструментов |
| В hot path | не выполняется | не выполняется |
| Решение | AI предлагает — бенчмарк и эталон решают | включает пользователь, только на мощных аппаратах |

Правило: **LLM никогда не считает астрономию, экспозицию, ГРИП или тени «в уме».** В рантайме
числа даёт только детерминированный код `core/*`.

### 23.2. Как внедрять алгоритм, предложенный ИИ

1. **Задать бюджет.** Допуск по времени/углу (например, ±2 мин, ±0.5°), лимит времени (мс),
   памяти (МБ), размера (КБ). Без бюджета оптимизация бессмысленна.
2. **Попросить 2–3 варианта.** Формула/алгоритм, сложность, оценка ошибки, ссылка на источник
   (Meeus, NOAA, USNO, almanac, статья). Не один «магический» вариант.
3. **Проверить независимо.** Второй вывод/другой ИИ, fixtures (USNO/JPL/Espenak), ручные
   примеры из `03-PLAN-AND-ACCEPTANCE.md` §14. Расхождение > допуска — отказ.
4. **Реализовать простейший вариант** в `core/*` на Kotlin, без Android; тесты + property-based
   (восход раньше заката, тень = 0 при 90°, ГРИП симметрична и т.п.).
5. **Замерить** на целевом слабом устройстве/эмуляторе: время, память, батарея, размер APK.
   Сравнить с текущей реализацией; замеры — в отчёт.
6. **Выбрать и зафиксировать.** Решение — в `docs/algorithms/<имя>.md`: формула, источник,
   макс. ошибка, замеры до/после, дата, коммит. Код — с ссылкой на этот файл.
7. **Защитить регрессией.** Тест на эталон и тест на бюджет; изменение, ухудшающее бюджет,
   не принимается без явного решения.

### 23.3. Правила оптимизации

- **Аналитика вместо перебора.** Решатель корней для событий (`sunAltitudeEvents`) быстрее скана
  минут; перебор — только там, где нет замкнутой формулы.
- **Меньше вычислений.** Кэш на день/точку; пересчёт только при смене даты/локации/режима;
  отсечение по высоте светила; ранний выход; ограничение диапазона дат.
- **Дешёвое вычисление.** Примитивные массивы, без аллокаций в цикле; `Double` в астрономии,
  `Float` — только в UI после проверки; константы — предвычислены.
- **Никаких «магических констант»** без источника и теста. Коэффициенты, шаги, допуски —
  в одном месте, с комментарием и ссылкой.
- **Аппроксимация — только с оценкой максимальной ошибки.** Полином/таблица допустимы, если
  max error и скорость подтверждены на всём диапазоне (год, широты, полярка).
- **Никакого JNI/нативного кода ради скорости** без профиля, показывающего hot loop. JNI
  добавляет размер и сложность; обычно Kotlin/almanac достаточно.
- **ИИ-код = черновик джуна.** Ревью, лицензия, тесты, бенчмарк. Авторство/происхождение
  формулы — в комментарии/документе.
- **Оптимизация не меняет поведение.** Все прежние тесты зелёные; новые — на бюджет.
- **Не тащить зависимость ради одной функции.** Своя формула/таблица обычно меньше и дешевле.

### 23.4. Где ИИ силён и где ошибается

| Сильная сторона | Типичная ошибка |
|---|---|
| Вывод и преобразование формул | Градусы/радианы, знак, `atan` vs `atan2` |
| Оценка сложности, идеи алгоритмов | Неверная оценка точности на краях диапазона |
| Генерация тест-кейсов и property-тестов | Забытые полярка, високосные годы, переходы дат |
| Перевод/рефакторинг кода | Лишние аллокации, скрытые O(n²) |
| Гипотезы по профилю | «Оптимизация» без замера до/после |
| Документация и пояснения | Уверенные ссылки на несуществующие источники |

### 23.5. Критерии приёмки оптимизации

- [ ] Есть бюджет (время/память/точность/размер) и замеры до/после.
- [ ] Все старые тесты зелёные; новые тесты покрывают границы.
- [ ] Максимальная ошибка подтверждена на контрольных точках; допуск соблюдён.
- [ ] Нет новых зависимостей/JNI/разрешений без разрешения.
- [ ] Решение и источник записаны в `docs/algorithms/`.
- [ ] Код проще или не сложнее прежнего; нет мёртвого кода.
