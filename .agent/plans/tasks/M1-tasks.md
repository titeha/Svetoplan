# Карточки заданий M1 — исполнителю (Ornith-1.5-35B-A3B; математика — Qwen3.8-27B)

Каждая карточка = одна сессия = один коммит. Общие правила — `.agent/plans/m0-m1-master.md` §2.
Эталоны — `03-PLAN-AND-ACCEPTANCE.md` §14.1 и §17 (M1-08); формулы и определения —
`02-TECH-SPEC.md` §4. Расхождение с эталоном > допуска — СТОП и отчёт, тест не подгонять.

---

## M1-02a — Типы core/model для астрономии

Исполнитель: `G:\Models\bartowski\Ornith-1.5-35B-A3B-GGUF\Ornith-1.5-35B-A3B-Q6_K_L.gguf`,
контекст 128k. Ревью: GLM-4.7-Flash + аудит планировщика.

### Окружение

- Windows 11, шелл — **PowerShell 5.1** (не bash): Gradle запускать `.\gradlew <задачи>`,
  пути через `\`; `./gradlew` и bash-скрипты не работают. Сборку не запускать через Python/батники.
- Репозиторий: `W:\Projects\Android\Svetoplan`, ветка `master`.
- JDK: `JAVA_HOME` — JBR Android Studio (25); toolchain 21 Gradle подтягивает сам. Не менять.
- Gradle 9.8.1 (wrapper), AGP 9.4.1 (встроенный Kotlin в `:app`, плагин
  `org.jetbrains.kotlin.android` НЕ подключать), Kotlin 2.5.0. `:core` — Kotlin/JVM, JUnit 4.
- Уже есть: копия almanac v0.16.0 в `core/src/main/kotlin/io/openwaters/almanac/` (**не трогать**),
  `core/astro/AlmanacEphemeris.kt` (smoke `sunPosition` + `sealed SunResult`),
  `core/model/GeoPoint.kt` (стиль `init { require(...) }` — следовать ему).
- Запреты: сети и `android.*` в `:core` нет; новых зависимостей не добавлять; версии не менять.

### Сначала — замечания аудита M0-07c (не блокирующие, входят в этот шаг)

1. Обобщить `SunResult` → `SkyResult` (в `core/astro/AlmanacEphemeris.kt`):
   `Success(position: SkyPosition)`, `OutOfRange` — чтобы не плодить sealed-тип на каждое светило.
   `SunPosition` из `core/astro` заменить на `SkyPosition` из `core/model` (обновить smoke-тест).
2. В KDoc `OutOfRange` добавить строку-ссылку на DL-20 (`docs/DECISIONS.md`).
3. `docs/experiments/EXP-02.md` НЕ трогать в этом шаге (почистить дубли — при следующей правке файла).

### Разрешённые файлы

- `core/src/main/kotlin/ru/titeha/svetoplan/core/model/` (новые файлы)
- `core/src/main/kotlin/ru/titeha/svetoplan/core/astro/AlmanacEphemeris.kt` (только пункт 1–2 выше)
- `core/src/test/kotlin/...` (новые тесты + правка существующего smoke-теста под переименование)

### Сделать (data-классы, без логики; всё immutable, `Instant` — UTC)

- `SkyPosition(azDeg: Double, altDeg: Double)` — азимут нормализован производителем в [0, 360).
- `SunEvents(rise: Instant?, set: Instant?, noon: Instant?, civilDawn: Instant?, civilDusk: Instant?,
  nauticalDawn: Instant?, nauticalDusk: Instant?, astroDawn: Instant?, astroDusk: Instant?)` —
  null = события нет (полярный день/ночь), НЕ 00:00 и не NaN.
- `MoonInfo(fraction: Double, phaseAngleDeg: Double, phase: MoonPhase, waxing: Boolean)`,
  `enum MoonPhase { NEW, WAXING_CRESCENT, FIRST_QUARTER, WAXING_GIBBOUS, FULL, WANING_GIBBOUS,
  LAST_QUARTER, WANING_CRESCENT }`
- `TimeInterval(start: Instant, end: Instant)` — полуоткрытый `[start, end)`;
  `init { require(start < end) }` по образцу `GeoPoint`; переход через полночь допустим
  (start/end — абсолютные Instant).
- Тесты (JUnit 4, `core/src/test/kotlin/ru/titeha/svetoplan/core/model/`): конструирование типов;
  `TimeInterval` с `start >= end` бросает `IllegalArgumentException`; все поля `SunEvents`
  по умолчанию/при отсутствии — null; порядок 8 значений `MoonPhase`.

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL, 0 failed.
2. `.\gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
3. Нет `android.*` в ядре:
   `Get-ChildItem core\src\main\kotlin -Recurse -Filter *.kt | Select-String -Pattern 'import android\.'`
   — пусто.
4. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы; нет `local.properties`,
   ключей, секретов; исходники `io/openwaters/almanac` не изменены.
5. Все новые типы immutable (`val`), события — `Instant?`, заглушек 00:00/NaN нет.
6. Тесты проверяют поведение (границы `TimeInterval`, null-поля), а не `assertTrue(true)`.
7. Один коммит с сообщением ниже; отчёт по §8 `AGENTS.md`.
Если пункт не выполняется — исправить или честно написать в отчёте «не выполнено: причина».
Тесты под результат не подгонять.

Приёмка (аудит планировщика): `:core:test` зелёный; в `:core` нет `android.*`;
`SkyResult` обобщён, smoke-тест обновлён; типы соответствуют списку выше.

Коммит: `feat(astro): add astronomy model types`

---

## M1-02b — Ephemeris + AlmanacEphemeris (Солнце/Луна) + тесты

Исполнитель: `G:\Models\bartowski\Ornith-1.5-35B-A3B-GGUF\Ornith-1.5-35B-A3B-Q6_K_L.gguf`,
контекст 128k. Ревью: GLM-4.7-Flash + аудит планировщика; расчёты сверяет Qwen3.8-27B.
**Высокий риск (формулы/эталоны).** Расхождение с эталоном > допуска — СТОП и отчёт,
тест не подгонять.

### Окружение

- Windows 11, **PowerShell 5.1**: Gradle — `.\gradlew <задачи>` (не `./gradlew`, не bash).
  Если сборка падает синтаксической ошибкой в заведомо валидном коде — `.\gradlew --stop`
  и пересобрать (наблюдался зависший демон в M1-02a); не «чинить» при этом код.
- Репозиторий: `W:\Projects\Android\Svetoplan`, ветка `master`.
- JDK: `JAVA_HOME` — JBR Android Studio; toolchain 21 — Gradle сам. Не менять.
- Gradle 9.8.1, AGP 9.4.1, Kotlin 2.5.0; `:core` — Kotlin/JVM, JUnit 4.
- Уже есть: almanac v0.16.0 копия в `core/src/main/kotlin/io/openwaters/almanac/`
  (**не трогать**; API: `sunAltAz`, `Observer`, события — смотреть исходники `Sun.kt`,
  `Events.kt`, `Moon.kt`, `Illumination.kt`); `core/astro/AlmanacEphemeris.kt`
  (`SunObserver`, `SkyResult`, smoke `sunPosition`); `core/model/` — `SkyPosition`,
  `SunEvents`, `MoonInfo`, `MoonPhase`, `TimeInterval`, `GeoPoint` (из M1-02a).
- Запреты: сети и `android.*` в `:core`; новых зависимостей нет; версии не менять.
- DL-20 (`docs/DECISIONS-LOG.md`): `AlmanacOutOfRangeException` не выпускать наружу —
  перехватывать в обёртке и превращать в состояние (`SkyResult.OutOfRange` / null-события).

### Сначала исправить замечания аудита M1-02a (`.agent/plans/audit/M1-02a-review.md`)

- [ ] `AlmanacEphemeris.kt`, KDoc `sunPosition`: устаревшая `[SunResult.OutOfRange]` →
      `[SkyResult.OutOfRange]`.
- [ ] KDoc DL-20: битая относительная ссылка `../../../../../docs/DECISIONS-LOG.md` (5 уровней
      вместо 9) → заменить на текстовую `docs/DECISIONS-LOG.md` (DL-20).
- [ ] Мелочи: `MoonPhase.kt` «новолукия» → «новолуния»; в `ModelTypesTest`
      `assertFalse(x != null)` → `assertNull(x)` (по желанию).

### Разрешённые файлы

- `core/src/main/kotlin/ru/titeha/svetoplan/core/astro/` (`Ephemeris.kt`, `AlmanacEphemeris.kt`;
  `SunObserver` можно переименовать в `Observer` — обновить все использования и тесты)
- `core/src/main/kotlin/ru/titeha/svetoplan/core/model/MoonPhase.kt` (только опечатка выше)
- `core/src/test/kotlin/ru/titeha/svetoplan/core/astro/`, `core/src/test/kotlin/.../model/ModelTypesTest.kt`
- `docs/02-TECH-SPEC.md` НЕ трогать

API (см. `02-TECH-SPEC.md` §4.2): интерфейс `Ephemeris` с методами:
`sunPosition(instant, observer): SkyPosition`, `moonPosition(...): SkyPosition`,
`sunEvents(dayStartUtc, dayEndUtc, observer, eyeHeightM): SunEvents`,
`moonEvents(...)`, `moonInfo(instant): MoonInfo`,
`sunAltitudeEvents(dayStartUtc, dayEndUtc, observer, altitudeDeg: Double): List<Instant>`.
`Observer(latDeg, lonDeg, elevationM)` — тип в `core/astro` (или almanac, обернуть).

Правила из `02-TECH-SPEC.md` §4.3 (важно): `sunAltAz` — рефрактированная видимая высота;
`sunEvents` (rise/set) — до горизонта с рефракцией; сумерки — центр −6/−12/−18° без рефракции;
`sunAltitudeEvents` — нерефрактированный геометрический центр без horizonDip.

Тесты (Москва 55.7558, 37.6173, 2026-06-21, Europe/Moscow = UTC+3):
- восход 03:44 MSK (±2 мин), закат 21:18 MSK (±2 мин), полдень 12:31 MSK (±2 мин).
- Москва 2026-12-24: 08:58 / 15:59 / 12:29 MSK (±2 мин).
- Сочи 43.5855, 39.7231, 2026-06-21: 04:39 / 20:06 MSK (±2 мин).
- `sunPosition` в полдень 21.06.2026: высота ~57–58° (±1°).
- Для событий брать окно суток в поясе места (перевести в UTC `Instant`), НЕ по UTC-суткам.

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL, 0 failed; в отчёте —
   число тестов и фактические значения против эталонов (таблица «ожидалось / получено / Δ»).
2. `.\gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
3. `Get-ChildItem core\src\main\kotlin -Recurse -Filter *.kt | Select-String -Pattern 'import android\.'`
   — пусто.
4. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы; almanac-исходники не изменены.
5. Все эталонные тесты с допуском ±2 мин (не шире!); расхождение > допуска — СТОП,
   в отчёте «ожидалось / получено», тест НЕ ослаблять и не подгонять.
6. Окно событий — сутки в поясе места (переведённые в UTC Instant), не UTC-сутки.
7. `AlmanacOutOfRangeException` наружу не проходит (DL-20): граничный тест 2101-01-01.
8. Один коммит с сообщением ниже; отчёт по §8 `AGENTS.md`.

Приёмка (аудит планировщика): `:core:test` зелёный, все тесты с реальными допусками ±2 мин;
определения углов соответствуют §4.3 (рефракция rise/set, сумерки без рефракции,
`sunAltitudeEvents` — геометрический центр без horizonDip).

Коммит: `feat(astro): implement Ephemeris with almanac and reference tests`

---

## M1-02b-fix — Исправить замечания аудита M1-02b (блокирующие)

Подробно: `.agent/plans/audit/M1-02b-review.md` (REQUEST CHANGES). Исполнитель тот же:
Ornith-1.5-35B-A3B Q6_K_L, контекст 128k. Без нового объёма — только пункты ниже.

### Окружение

То же, что в M1-02b: Windows 11 / PowerShell 5.1 (`.\gradlew`), репозиторий
`W:\Projects\Android\Svetoplan` ветка `master`, JDK — JBR (toolchain 21 сам), Kotlin 2.5.0,
JUnit 4. При «синтаксической ошибке в валидном коде» — `.\gradlew --stop`, не чинить код.
Almanac-исходники (`io/openwaters/almanac`) не трогать; новых зависимостей нет.

### Разрешённые файлы

- `core/src/main/kotlin/ru/titeha/svetoplan/core/astro/Ephemeris.kt`
- `core/src/main/kotlin/ru/titeha/svetoplan/core/astro/AlmanacEphemeris.kt`
- `core/src/test/kotlin/ru/titeha/svetoplan/core/astro/` (правки + новый тест маппинга фаз)

### Сделать

1. `moonInfo(instant): MoonInfo?` — вне диапазона almanac возвращать `null`, НЕ
   `MoonInfo(0.0, 0.0, NEW, false)` (выдуманные данные запрещены, DL-20). Обновить KDoc
   интерфейса и `EphemerisTest.outOfRange_doesNotThrow` (assertNull для moonInfo).
2. Маппинг фаз: `(phaseSynodic * 8.0).roundToInt() % 8` вместо `floor` (октанты центрируются
   на точных фазах; вход — синдический цикл [0,1), 0 = новолуние, см. `Illumination.kt`).
   Функцию сделать `internal` (например, `moonPhaseOf`) и добавить тесты границ:
   0.0→NEW, 0.1→WAXING_CRESCENT, 0.25→FIRST_QUARTER, 0.4→WAXING_GIBBOUS, 0.5→FULL,
   0.6→WANING_GIBBOUS, 0.75→LAST_QUARTER, 0.9→WANING_CRESCENT, 0.95→NEW.
3. `EphemerisTest.assertWithin2min`: убрать `actual!!` (assertNotNull + локальная val).
4. KDoc `Ephemeris.sunAltitudeEvents`: порядок «хронологический», убрать обещание
   «сначала восход».

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL, 0 failed; эталонные
   тесты M1-02b по-прежнему проходят с ±2 мин (не ослаблять).
2. `.\gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
3. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы.
4. В коде нет `!!`; вне диапазона нет выдуманных значений (null/OutOfRange/пустой список).
5. Тест маппинга фаз покрывает все 9 граничных значений из п.2.
6. Один коммит; отчёт по §8 `AGENTS.md`.

Коммит: `fix(astro): nullable moonInfo and centered moon phase octants`

---

## M1-02c — Золотой и синий час (интервалы)

Исполнитель: `G:\Models\bartowski\Ornith-1.5-35B-A3B-GGUF\Ornith-1.5-35B-A3B-Q6_K_L.gguf`,
контекст 128k. Ревью: GLM-4.7-Flash + аудит планировщика; расчёты сверяет Qwen3.8-27B.
Расхождение с эталоном > допуска — СТОП и отчёт, тест не подгонять.

### Окружение

- Windows 11, **PowerShell 5.1**: Gradle — `.\gradlew <задачи>` (не bash). При «синтаксической
  ошибке в валидном коде» — `.\gradlew --stop`, код не чинить.
- Репозиторий: `W:\Projects\Android\Svetoplan`, ветка `master`. JDK — JBR, toolchain 21 сам.
- Gradle 9.8.1, AGP 9.4.1, Kotlin 2.5.0; `:core` — Kotlin/JVM, JUnit 4.
- Уже есть: `core/astro/Ephemeris.kt` (интерфейс, `Observer`), `AlmanacEphemeris`
  (`sunAltitudeEvents` — геометрический центр без рефракции/dip, хронологический порядок;
  `moonInfo: MoonInfo?`), `core/model/TimeInterval` (**require(start < end)** — вырожденные
  интервалы start == end создавать нельзя, отбрасывать), `SkyPosition`, `SkyResult`.
- Almanac-исходники (`io/openwaters/almanac`) не трогать; новых зависимостей нет;
  сети и `android.*` в `:core` нет.
- Мелочь из аудита M1-02b-fix: убрать лишнюю пустую строку перед закрывающей скобкой
  `object AlmanacEphemeris` (если трогается файл).

### Разрешённые файлы

- `core/src/main/kotlin/ru/titeha/svetoplan/core/astro/` (новый `GoldenHour.kt` или метод
  в `Ephemeris`/`AlmanacEphemeris`)
- `core/src/test/kotlin/ru/titeha/svetoplan/core/astro/`

Сделать: алгоритм из §4.3: взять все пересечения границ (−6°, −4°, +6° или 0°/+6° для
классического варианта) за сутки через `sunAltitudeEvents`, добавить начало/конец суток,
оставить отрезки, где высота в середине отрезка внутри диапазона. Результат — `List<TimeInterval>`
(0, 1 или 2; интервал может переходить через полночь).
Определения: золотой — −4°…+6° (PhotoPills, по умолчанию) / 0°…+6° (классическое); синий — −6°…−4°.
Параметр `goldenHourMode`.

Тесты (§17 M1-08, §14.1):
- Мурманск 68.9585, 33.0827, 2026-12-21: золотой — один интервал ≈ 11:11–14:21 MSK (±3 мин).
- Москва 2026-12-24: золотой ≈ 08:30–10:17 и 14:42–16:29 MSK (±3 мин); синий — до/после.
- Сутки с полярным днём: интервалы корректны, нет NaN/00:00.

### Краевые случаи (обязательно обработать)

- Вырожденные отрезки (start == end после добавления границ суток) — отбрасывать:
  `TimeInterval` бросает IAE при `start >= end`.
- Середина отрезка ровно на границе диапазона: определить правило включения (например,
  нижняя включительно, верхняя исключительно) и зафиксировать в KDoc; тест на границу.
- Вне диапазона almanac (DL-20): `sunAltitudeEvents` вернёт пустой список, `sunPosition` —
  `SkyResult.OutOfRange`; результат — пустой список интервалов, без исключений и без
  выдуманных значений. Тест: окно 2101-01-01 → emptyList.
- Полярный день (Солнце всегда выше +6°): золотого часа нет → пустой список; полярная ночь
  с максимумом выше −4° (Мурманск 21.12) — интервал есть, но восхода нет (подписи — M1-08,
  здесь только интервалы).

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL, 0 failed; в отчёте —
   таблица «ожидалось / получено / Δ» по эталонам (допуск ±3 мин, не шире).
2. `.\gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
3. `Get-ChildItem core\src\main\kotlin -Recurse -Filter *.kt | Select-String -Pattern 'import android\.'`
   — пусто; `!!` в нашем коде нет.
4. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы; almanac не изменён.
5. Оба режима `goldenHourMode` покрыты тестами (Москва 24.12: PhotoPills −4…+6 и классика 0…+6).
6. Краевые случаи выше покрыты тестами (вырожденные, граница включения, DL-20, полярный день).
7. Один коммит; отчёт по §8 `AGENTS.md`.

Коммит: `feat(astro): compute golden and blue hour intervals`

---

## M1-03 — Полярные случаи

Исполнитель: `G:\Models\bartowski\Ornith-1.5-35B-A3B-GGUF\Ornith-1.5-35B-A3B-Q6_K_L.gguf`,
контекст 128k. Ревью: GLM-4.7-Flash + аудит планировщика. Расхождение > допуска — СТОП.

### Окружение

- Windows 11, **PowerShell 5.1**: Gradle — `.\gradlew <задачи>` (не bash). При «синтаксической
  ошибке в валидном коде» — `.\gradlew --stop`, код не чинить.
- Репозиторий: `W:\Projects\Android\Svetoplan`, ветка `master`. JDK — JBR, toolchain 21 сам.
- Gradle 9.8.1, AGP 9.4.1, Kotlin 2.5.0; `:core` — Kotlin/JVM, JUnit 4.
- Уже есть: `AlmanacEphemeris.sunEvents` возвращает `SunEvents` с null-полями, если almanac
  не вернул событие (полярный день/ночь уже дают null — задача в основном верификация
  тестами и точечные правки, если найдётся заглушка/исключение); `GoldenHour` (пустой список
  в полярный день выше +6°); `moonInfo: MoonInfo?`.
- **Файлы планировщика (`.agent/plans/**`) НЕ редактировать** — отчёт только в чат/сессии.
  Один коммит. Almanac-исходники не трогать; новых зависимостей нет.

### Сначала — мелочи из аудита M1-02c (файлы трогаются в этом шаге)

- [ ] KDoc `GoldenHour`: «возвращается единым TimeInterval» через полночь — неточно (окно
      clipped сутками, интервал разойдётся на два куска в соседних сутках). Переформулировать.
- [ ] `GoldenHourTest`: «Диапазол» → «Диапазон»; лишняя пустая строка у `private val eph`.
- [ ] `GoldenHour.kt`: KDoc `altitudeAt` отделён пустой строкой от функции — убрать строку.

### Разрешённые файлы

- `core/src/main/kotlin/ru/titeha/svetoplan/core/astro/**` (обработка null, KDoc)
- `core/src/test/kotlin/ru/titeha/svetoplan/core/astro/**`

### Сделать

Если событий нет — `null` (не 00:00 и не NaN). Тесты:
- Мурманск 2026-06-21 (полярный день): rise=null, set=null; 2026-12-21 (полярная ночь):
  rise=null, set=null; гражданские сумерки 10:21–15:09 MSK (±3 мин).
- Норильск 69.3558, 88.1893, 2026-12-21 (Asia/Krasnoyarsk = UTC+7): сумерки 10:48–15:21 KRAT (±3 мин).
- Все значения конечно (`isFinite()`), нет исключений при отсутствии событий.
- Окна суток — в поясе места (Мурманск MSK +3, Норильск +7), переводить в UTC Instant.
- Проверить и зафиксировать тестом поведение `noon` в полярную ночь (транзит Солнца под
  горизонтом существует — сверить с almanac, не выдумывать; если almanac TRANSIT не даёт —
  null, зафиксировать фактическое поведение в KDoc).

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL, 0 failed; в отчёте —
   фактическое число тестов каждого модуля (core и app отдельно) и таблица
   «ожидалось / получено / Δ» по эталонам (±3 мин, не шире).
2. `.\gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
3. `Get-ChildItem core\src\main\kotlin\ru -Recurse -Filter *.kt | Select-String -Pattern 'import android\.|!!'`
   — пусто.
4. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы; `.agent/plans/**` не тронуты.
5. Один коммит с сообщением ниже; отчёт по §8 `AGENTS.md`; дата отчёта — фактическая.

Коммит: `fix(astro): handle polar day and night events as null with tests`

Коммит: `fix(astro): handle polar day and night events as null with tests`

---

## M1-06 — Часовой пояс места

Исполнитель: `G:\Models\bartowski\Ornith-1.5-35B-A3B-GGUF\Ornith-1.5-35B-A3B-Q6_K_L.gguf`,
контекст 128k. Ревью: GLM-4.7-Flash + аудит планировщика.

### Окружение

- Windows 11, **PowerShell 5.1**: Gradle — `.\gradlew <задачи>` (не bash). При «синтаксической
  ошибке в валидном коде» — `.\gradlew --stop`, код не чинить.
- Репозиторий: `W:\Projects\Android\Svetoplan`, ветка `master`. JDK — JBR, toolchain 21 сам.
- Gradle 9.8.1, AGP 9.4.1, Kotlin 2.5.0; `:core` — Kotlin/JVM (java.time доступен), JUnit 4.
- Уже есть: `core/model/` (GeoPoint, SkyPosition, SunEvents, MoonInfo, TimeInterval),
  `core/astro/` (Ephemeris, AlmanacEphemeris, GoldenHour). Сутки в поясе места пока
  считаются в тестах через ZoneOffset — этот шаг даёт полноценный ZoneId.
- Спецификация: `02-TECH-SPEC.md` §4.5 (таблица городов, правила DST: правила из ZoneId,
  не из таблицы; сутки 23–25 ч).
- **Файлы планировщика (`.agent/plans/**`) НЕ редактировать.** Отчёт — файлом в
  `.agent/reports/M1-06.md` (gitignored) + кратко в чат; в `docs/` файлы не создавать.
  Один коммит. Новых зависимостей нет (парсинг JSON в этом шаге не нужен — таблица в коде).

### Разрешённые файлы

- `core/src/main/kotlin/ru/titeha/svetoplan/core/model/TimeZoneTable.kt` (+ `TimeZoneResolver.kt`)
- `app/src/main/assets/cities.json` (новый, ~100 строк РФ/СНГ по §4.5)
- `core/src/test/kotlin/ru/titeha/svetoplan/core/model/`

### Сделать

1. `TimeZoneResolver` (в `:core`, пакет `core/model`): поиск по городу (таблица), по IANA ID,
   по смещению; `resolve(zoneId: String)` с валидацией (невалидный ID — явная ошибка/результат,
   не молчаливый дефолт).
2. Таблица город→ZoneId из §4.5 (минимум все города из таблицы спеки + расширить до ~100
   РФ/СНГ). `cities.json` — те же данные для будущего UI (M1-04a); формат простой:
   `[{"city": "...", "zoneId": "..."}]`; данные в коде и в JSON должны совпадать
   (проверить тестом нельзя напрямую — сверить выборочно и написать в отчёте, как сверял).
3. Тесты: Москва/Владивосток/Калининград (верные ZoneId и смещения); `Europe/Berlin` в день
   перевода часов (сутки 23 ч и 25 ч, §4.5); несуществующее локальное время (весенний пропуск)
   сдвигается вперёд; повторяющееся (осенний повтор) — ранним смещением. Использовать
   `ZoneId`/`ZonedDateTime` правила, не хардкодить смещения в логике.
4. В UI пока НЕ подключать (будет M1-04a).

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL, 0 failed; в отчёте —
   фактическое число тестов core и app отдельно.
2. `.\gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
3. `Get-ChildItem core\src\main\kotlin\ru,core\src\test -Recurse -Filter *.kt | Select-String -Pattern 'import android\.|!!'`
   — пусто.
4. `cities.json` валиден: `Get-Content app\src\main\assets\cities.json -Raw | ConvertFrom-Json`
   без ошибок; строк ~100; все zoneId из JSON существуют: проверить тестом в core против
   `ZoneId.getAvailableZoneIds()` (список zoneId продублировать в тесте или читать JSON
   из теста через относительный путь `../app/src/main/assets/cities.json` — выбрать
   простое и описать в отчёте).
5. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы; `.agent/plans/**`, `docs/`
   не тронуты.
6. Один коммит с сообщением ниже; отчёт — `.agent/reports/M1-06.md` + чат, дата фактическая.

Коммит: `feat(geo): add offline city to ZoneId table and resolver`

Коммит: `feat(geo): add offline city to ZoneId table and resolver`

---

## M1-06-fix — Исправить привязки город→зона (аудит M1-06)

Подробно: `.agent/plans/audit/M1-06-review.md` (REQUEST CHANGES). Исполнитель тот же:
Ornith-1.5-35B-A3B Q6_K_L, контекст 128k. Без нового объёма.

### Окружение

То же, что в M1-06: Windows 11 / PowerShell 5.1 (`.\gradlew`), репозиторий
`W:\Projects\Android\Svetoplan` ветка `master`, JDK — JBR (toolchain 21 сам), Kotlin 2.5.0,
JUnit 4. При «синтаксической ошибке в валидном коде» — `.\gradlew --stop`, код не чинить.
**`.agent/plans/**` и `docs/` не трогать**; отчёт — `.agent/reports/M1-06-fix.md` + чат.
Один коммит, автор — репозитория по умолчанию (не задавать своего), сообщение — из карточки.

### Разрешённые файлы

- `core/src/main/kotlin/ru/titeha/svetoplan/core/model/TimeZoneTable.kt`
- `app/src/main/assets/cities.json`
- `core/src/test/kotlin/ru/titeha/svetoplan/core/model/TimeZoneTableTest.kt`
  (+ `TimeZoneResolverTest.kt` при необходимости)

### Сделать (проверено аудитором по timeanddate.com 30.12.2026)

1. Исправить привязки (и перегенерировать cities.json из таблицы):
   - Уфа → `Asia/Yekaterinburg` (+5)
   - Пермь → `Asia/Yekaterinburg` (+5)
   - Набережные Челны → `Europe/Moscow` (+3)
   - Астрахань → `Europe/Astrakhan` (+4)
   - Благовещенск → `Asia/Yakutsk` (+9)
   - Тобольск → `Asia/Yekaterinburg` (+5)
2. «Ашхабат» → «Ашхабад» (таблица + JSON).
3. Регрессионный тест: стандартное смещение (winter instant) для этих 6 городов равно
   ожидаемому (+5/+5/+3/+4/+9/+5) — через `ZoneId.rules.getOffset(...)`, не хардкод в логике.
4. `tableHasExpectedCities`: `== 96` → `>= 90` (обязательные зоны уже проверяются отдельно).
5. Опечатки в комментариях: «пос/посы» → «пояс/пояса», «Раочая» → «Рабочая»,
   «харкодятся» → «хардкодятся».

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL, 0 failed; число тестов
   core и app отдельно; citiesJsonMatchesTable проходит (JSON синхронен).
2. `.\gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
3. Новый тест стандартных смещений 6 городов проходит; в отчёте — таблица
   «город / зона / смещение».
4. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы; автор коммита —
   репозитория по умолчанию (`git log -1 --format='%an <%ae>'`).
5. Один коммит; отчёт — `.agent/reports/M1-06-fix.md` + чат, дата фактическая.

Коммит: `fix(geo): correct city-to-zone mappings and Ashgabat spelling`

---

## M1-04a — NowViewModel + состояние экрана «Сейчас»

Исполнитель: `G:\Models\bartowski\Ornith-1.5-35B-A3B-GGUF\Ornith-1.5-35B-A3B-Q6_K_L.gguf`,
контекст 128k. Ревью: GLM-4.7-Flash + аудит планировщика.

### Окружение

- Windows 11, **PowerShell 5.1**: Gradle — `.\gradlew <задачи>` (не bash). При «синтаксической
  ошибке в валидном коде» — `.\gradlew --stop`, код не чинить.
- Репозиторий: `W:\Projects\Android\Svetoplan`, ветка `master`. JDK — JBR, toolchain 21 сам.
- Gradle 9.8.1, AGP 9.4.1, Kotlin 2.5.0; `:core` — Kotlin/JVM, JUnit 4; `:app` — Compose,
  lifecycle-viewmodel-compose уже подключён (StateFlow/viewModelScope доступны).
- Уже есть: `core/astro` (`Ephemeris`, `AlmanacEphemeris`: sunPosition/moonPosition →
  `SkyResult`, sunEvents → `SunEvents` с null-полями, moonInfo → `MoonInfo?`,
  sunAltitudeEvents), `GoldenHour.windows/blueWindows(ephemeris, dayStart, dayEnd, observer,
  mode)`, `core/model` (`GeoPoint`, `TimeZoneResolver`, `TimeZoneTable`, `TimeInterval`…).
  `feature/now/NowScreen.kt` — заглушка (UI будет в M1-04b, здесь НЕ переписывать).
- **Новых зависимостей нет** (coroutines-test НЕ добавлять — логика тестируется чистой
  функцией в :core). Сети и `android.*` в `:core` нет.
- **`.agent/plans/**` и `docs/` не трогать**; отчёт — `.agent/reports/M1-04a.md` + чат.
  Один коммит, автор — по умолчанию, сообщение — из карточки.

### Разрешённые файлы

- `core/src/main/kotlin/ru/titeha/svetoplan/core/now/` (новые: `NowState.kt`, `BuildNowState.kt`)
- `core/src/test/kotlin/ru/titeha/svetoplan/core/now/`
- `app/src/main/java/ru/titeha/svetoplan/feature/now/NowViewModel.kt` (новый; NowScreen не трогать)

### Сделать

1. `NowState` (data, immutable): точка `GeoPoint?` + высота глаз, дата `LocalDate` (в поясе
   места), `ZoneId`, `SunEvents?`, `MoonInfo?`, золотой/синий `List<TimeInterval>`,
   `SkyPosition?` (Солнце), флаги состояния: «нет точки» (события не считаются),
   «вне диапазона дат» (DL-20: 2000–2100 границы приложения; almanac 1950–2101 —
   `SkyResult.OutOfRange`/null не должны приводить к крашу или выдуманным значениям).
2. `buildNowState(ephemeris, date, zoneId, observer?, eyeHeightM, nowInstant): NowState` —
   чистая функция в `:core`. **Окно суток — местные сутки в zoneId через ZonedDateTime**
   (23–25 ч при DST, не фиксированные 86400 с). Солнце/Луна — на `nowInstant`; события и
   интервалы — за окно суток. Нет точки → состояние «нет точки» без расчётов.
3. `NowViewModel` (тонкий): `StateFlow<NowState>`, сеттеры даты/точки/пояса/высоты глаз
   пересчитывают через `buildNowState` (ручной DI: `Ephemeris` параметром, по умолчанию
   `AlmanacEphemeris`); пересчёт в `viewModelScope` на `Dispatchers.Default`, без блокировок
   main thread. Ошибки — в состояние, не краш.
4. Тесты (JUnit 4, `:core`, без coroutines-test): Москва 24.12.2026 — sunEvents совпадают
   с эталонами M1-02b (±2 мин), золотой/синий непустые; смена даты меняет состояние;
   смена пояса (Владивосток) сдвигает окно суток; нет точки → флаг «нет точки», события
   null; дата 2101-01-01 → флаг «вне диапазона», без исключений; Мурманск 21.06 —
   rise/set null сохраняются; Berlin 29.03.2026 — окно суток 23 ч (проверяется через
   события/интервалы или вспомогательную функцию окна).

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL, 0 failed; число тестов
   core и app отдельно; эталоны ±2 мин не ослаблять.
2. `.\gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
3. `Get-ChildItem core\src\main\kotlin\ru,core\src\test -Recurse -Filter *.kt | Select-String -Pattern 'import android\.|!!'`
   — пусто.
4. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы; build-файлы/каталог
   версий не тронуты (новых зависимостей нет); `.agent/plans/**`, `docs/` не тронуты.
5. Окно суток — через ZonedDateTime (23–25 ч), не плюс 86400 с; DL-20 без исключений наружу.
6. Один коммит; отчёт — `.agent/reports/M1-04a.md` + чат, дата фактическая.

Коммит: `feat(now): add now screen state and viewmodel`

Коммит: `feat(now): add now screen state and viewmodel`

---

## M1-04a-fix — Граница DL-20, валидация пояса, мелочи (аудит M1-04a)

Подробно: `.agent/plans/audit/M1-04a-review.md` (REQUEST CHANGES). Исполнитель тот же:
Ornith-1.5-35B-A3B Q6_K_L, контекст 128k. Без нового объёма.

### Окружение

То же, что в M1-04a: Windows 11 / PowerShell 5.1 (`.\gradlew`), репозиторий
`W:\Projects\Android\Svetoplan` ветка `master`, JDK — JBR (toolchain 21 сам), Kotlin 2.5.0,
JUnit 4. При «синтаксической ошибке в валидном коде» — `.\gradlew --stop`, код не чинить.
**`.agent/plans/**` и `docs/` не трогать**; отчёт — `.agent/reports/M1-04a-fix.md` + чат.
Один коммит, автор — по умолчанию, сообщение — из карточки. Новых зависимостей нет.

### Разрешённые файлы

- `core/src/main/kotlin/ru/titeha/svetoplan/core/now/BuildNowState.kt`
- `core/src/main/kotlin/ru/titeha/svetoplan/core/now/NowState.kt`
- `core/src/test/kotlin/ru/titeha/svetoplan/core/now/BuildNowStateTest.kt`
- `app/src/main/java/ru/titeha/svetoplan/feature/now/NowViewModel.kt`

### Сделать

1. **DL-20 включительно:** `outOfRange = date.year < START_YEAR || date.year > END_YEAR || …`
   (2100 входит); KDoc END_YEAR — «включительно». Граничные тесты: 2000-01-01 → false;
   1999-12-31 → true; 2100-12-31 → false и восход не null; 2101-01-01 → true.
2. **setZoneId без краша:** валидация через `TimeZoneResolver.resolve`; `Invalid` — пояс
   не менять, не бросать (KDoc зафиксировать). Импорт `core.model.TimeZoneResolver`.
3. Дефолтный пояс — устройства: `ZoneId.systemDefault()` в NowViewModel (параметр
   `initialZoneId` можно оставить, но дефолт — systemDefault) и в `NowState.initial`.
4. Убрать `!!` из BuildNowStateTest (requireNotNull / safe-call после assertNotNull).
5. Косметика комментариев: «эквалентен»→«эквивалентен», «дата/пос»→«дата/пояс»,
   пробел в «должен быть[start < end]», KDoc `dayLengthHours` по-русски.

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL, 0 failed; число тестов
   core и app отдельно; эталоны ±2 мин не ослаблять; 4 граничных теста DL-20 проходят.
2. `.\gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
3. `Get-ChildItem core\src\main\kotlin\ru,core\src\test -Recurse -Filter *.kt | Select-String -Pattern 'import android\.|!!'`
   — пусто (выполнить реально и приложить вывод).
4. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы.
5. Один коммит; отчёт — `.agent/reports/M1-04a-fix.md` + чат, дата фактическая.

Коммит: `fix(now): inclusive DL-20 range, validated zone setter, device default zone`

---

## M1-04b — UI «Сейчас»

Исполнитель: `G:\Models\bartowski\Ornith-1.5-35B-A3B-GGUF\Ornith-1.5-35B-A3B-Q6_K_L.gguf`,
контекст 128k. Ревью: GLM-4.7-Flash + визуал + аудит планировщика (скриншоты).

### Окружение

- Windows 11, **PowerShell 5.1**: Gradle — `.\gradlew <задачи>` (не bash). При «синтаксической
  ошибке в валидном коде» — `.\gradlew --stop`, код не чинить.
- Репозиторий: `W:\Projects\Android\Svetoplan`, ветка `master`. JDK — JBR, toolchain 21 сам.
- Gradle 9.8.1, AGP 9.4.1, Kotlin 2.5.0, Compose BOM 2026.12.00, Material 3. Тема —
  `SvetoplanTheme` (dark/light/red), крупные цифры — `LargeNumberTextStyle` (ui/theme).
- Уже есть: `NowViewModel`/`NowState`/`buildNowState` (M1-04a+fix): StateFlow, сеттеры
  даты/точки/пояса/высоты глаз, флаги `noPoint`/`outOfRange`, null-события. `NowScreen.kt` —
  заглушка, её и переписывать. Навигация: `SvetoplanNavHost` (вкладка «Сейчас» стартовая).
- Устройство для проверки: `316c01b4` (Redmi Note 10 Pro, MIUI). Скриншоты — строго по
  AGENTS.md §11 (`shell screencap` + `pull`, проверка PNG-сигнатуры; `>` в PowerShell
  для бинарного вывода запрещён). Установка: `adb install -r` (владелец подтверждает
  на экране). Если устройство недоступно — честно «не проверено на устройстве».
- **`.agent/plans/**` и `docs/` не трогать**; отчёт — `.agent/reports/M1-04b.md` + чат.
  Один коммит, автор — по умолчанию, сообщение — из карточки (без точки в конце).
  Новых зависимостей нет; манифест/разрешения не менять.

### Сначала — замечание аудита M1-04a (перенесено сюда)

- [ ] Гонка пересчётов в `NowViewModel`: подряд вызванные сеттеры запускают параллельные
      корутины, старый результат может перезаписать новый. Отменять предыдущий Job
      (`private var recalcJob: Job?` + `cancel()` перед новым запуском) — просто
      и без новых зависимостей.

### Разрешённые файлы

- `app/src/main/java/ru/titeha/svetoplan/feature/now/**`
- `app/src/main/res/values/strings.xml`

### Сделать (по `05-UI-UX.md` §4.2, без таймлайна — он в M1-04c)

1. Карточка ближайшего события с обратным отсчётом (обновление раз в секунду через
   `LaunchedEffect`/delay; при смене даты/состояния — пересчёт ближайшего события).
2. Строка «Восход / Закат» (времена в поясе места `state.zoneId`, формат ЧЧ:ММ),
   «Синий час» (интервалы из состояния), карточки Солнце (азимут/высота на «сейчас»)
   и Луна (фаза/освещённость из `MoonInfo`).
3. Переключатель дней «Сегодня / Завтра / +3 дня» (сеттер даты ViewModel).
4. Пустые состояния: `noPoint` → «Укажите точку» (геолокации ещё нет — это M3; кнопка
   может быть заглушкой с честной подписью); `outOfRange` → «Дата вне поддерживаемого
   диапазона» (DL-20). Нет события → «не восходит»/«не заходит», без 00:00/NaN.
5. Все UI-строки — только `strings.xml` (русский); плюрализация — `plurals` при необходимости.
   Крупные цифры — `LargeNumberTextStyle`; тёмная тема по умолчанию, цели ≥48 dp.
6. Временная демо-точка (аналог временного переключателя тем из M0-03a): в пустом состоянии
   кнопка «Демо: Москва» (строка в strings.xml), координаты 55.7558/37.6173 — в отдельном
   файле `feature/now/DemoPoint.kt` с KDoc «временно до M3, удалить при подключении
   геолокации/карты». Других точек не выдумывать; в release-логике координаты не использовать.

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL, 0 failed; число тестов
   core и app отдельно.
2. `.\gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
3. В коде UI нет литералов интерфейса: все строки через `stringResource`/`pluralStringResource`
   (русские литералы в .kt допустимы только в комментариях).
4. `!!` в изменённых файлах нет; блокирующих вызовов в main thread нет.
5. Если устройство доступно: установить, открыть вкладку «Сейчас», снять скриншоты
   (демо-точка, пустое состояние) по §11 и приложить пути; иначе — «не проверено на устройстве».
6. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы; `.agent/plans/**`, `docs/`,
   манифест не тронуты.
7. Один коммит; отчёт — `.agent/reports/M1-04b.md` + чат, дата фактическая.

Коммит: `feat(now): add now screen UI`

Коммит: `feat(now): add now screen UI`

---

## M1-04b-fix — Layout «Закат», пояс места, дни от сегодня, якорь события, тексты

Подробно: `.agent/plans/audit/M1-04b-review.md` (REQUEST CHANGES, скриншоты аудитора в
`.agent/reports/M1-04b/audit-*.png`). Исполнитель тот же: Ornith-1.5-35B-A3B Q6_K_L, 128k.
Без нового объёма.

### Окружение

То же, что в M1-04b: Windows 11 / PowerShell 5.1 (`.\gradlew`), репозиторий
`W:\Projects\Android\Svetoplan` ветка `master`, JDK — JBR (toolchain 21 сам), Kotlin 2.5.0,
Compose BOM 2026.12.00. При «синтаксической ошибке в валидном коде» — `.\gradlew --stop`.
Устройство `316c01b4` подключено; скриншоты — по AGENTS §11; установка `adb install -r`
(владелец подтверждает). **`.agent/plans/**` и `docs/` не трогать**; отчёт —
`.agent/reports/M1-04b-fix.md` + чат. Один коммит, автор по умолчанию, сообщение из карточки.

### Разрешённые файлы

- `app/src/main/java/ru/titeha/svetoplan/feature/now/NowScreen.kt`
- `app/src/main/java/ru/titeha/svetoplan/feature/now/NowViewModel.kt` (если нужно для демо)
- `app/src/main/res/values/strings.xml`

### Сделать

1. **RiseSetRow:** оба `MiniStat` в `Row` — `Modifier.weight(1f)` вместо `fillMaxWidth()`
   (сейчас «Закат» сплющен в вертикальную полоску). Проверить остальные Row на тот же паттерн.
2. **Пояс места:** демо-кнопка ставит точку И `setZoneId("Europe/Moscow")` (порядок: пояс,
   затем точка, чтобы пересчёт был один — благодаря cancel гонок). Шапка и все времена —
   в `state.zoneId`.
3. **Дни от сегодня:** «Сегодня» = `LocalDate.now()`, «Завтра» = `now().plusDays(1)`,
   «+3 дня» = `now().plusDays(3)`; `selected` — сравнение выбранной даты с соответствующей.
4. **Якорь события:** идущий интервал (now в [start, end)) → «Идёт X, до конца …»; иначе
   ближайшее будущее (start > now); если ничего нет — строка «События на сегодня закончились»
   (новая), а при null rise/set — полярные подписи «Солнце не восходит» / «Солнце не заходит»
   (§4.2). «уже идёт» для прошедшего события не показывать.
5. **Фазы:** «Растущее полночие» → «Растущая Луна», «Убывающее полночие» → «Убывающая Луна».
6. **Микрокопия:** «Геолокация — в M3.» → «Определение местоположения появится в следующем
   обновлении».

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` — BUILD SUCCESSFUL,
   0 failed; число тестов core и app отдельно.
2. На устройстве: пустое состояние → «Демо: Москва» → скриншот контента по §11:
   «Закат» в нормальной колонке (не столбик букв), шапка «UTC+3:00», восход ~08:5x MSK.
   Приложить путь к скриншоту и PNG-сигнатуру.
3. «Завтра» после «+3 дня» возвращает завтрашнюю дату (проверить на устройстве или логику
   перечислением в отчёте).
4. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы.
5. Один коммит; отчёт — `.agent/reports/M1-04b-fix.md` + чат, дата фактическая.

Коммит: `fix(now): rise/set row layout, place zone, day offsets, event anchor, texts`

---

## M1-04c — Полоса дня и сводка на 3 дня

Статус: **REQUEST CHANGES** (аудит `.agent/plans/audit/M1-04c-review.md`, коммит `8da31e5`):
сводка/тесты/красная тема приняты, но полоса не рендерится на устройстве, полярный день →
NIGHT, GOLDEN-сегмент ≠ определению золотого часа, убраны секунды отсчёта, слипшиеся подписи
сводки. Остаток — карточка **M1-04c-fix** (ниже), исполнитель тот же.

Исполнитель: `G:\Models\bartowski\Ornith-1.5-35B-A3B-GGUF\Ornith-1.5-35B-A3B-Q6_K_L.gguf`,
контекст 128k. Ревью: GLM-4.7-Flash + визуал + аудит планировщика (скриншоты).

### Окружение

- Windows 11, **PowerShell 5.1**: Gradle — `.\gradlew <задачи>` (не bash). При «синтаксической
  ошибке в валидном коде» — `.\gradlew --stop`, код не чинить.
- Репозиторий: `W:\Projects\Android\Svetoplan`, ветка `master`. JDK — JBR, toolchain 21 сам.
- Gradle 9.8.1, AGP 9.4.1, Kotlin 2.5.0, Compose BOM 2026.12.00, Material 3; JUnit 4.
- Уже есть: `NowScreen` (M1-04b+fix): hero с отсчётом, восход/закат, синий час, карточки
  Солнце/Луна, переключатель дней (абсолютные смещения), пустые состояния; `NowViewModel`
  (StateFlow, cancel гонок), `buildNowState` в core. Темы: primary янтарный, secondary
  бирюзовый; красная ночная тема — без синих/зелёных акцентов (полоса должна использовать
  токены темы, не хардкод цветов).
- Устройство `316c01b4` подключено; скриншоты — по AGENTS §11; установка `adb install -r`
  (владелец подтверждает). Тапы по кнопкам работают (проверено аудитором): координаты
  брать со своего скриншота, не угадывать.
- **`.agent/plans/**` и `docs/` не трогать**; отчёт — `.agent/reports/M1-04c.md` + чат.
  Один коммит, автор по умолчанию, сообщение из карточки. Зависимостей/разрешений не добавлять.

### Сначала — замечания аудита M1-04b-fix (перенесены сюда)

- [ ] Отсчёт >24 ч: формат «N д ЧЧ:ММ» вместо «72:34:51» (видно на +3 дня).
- [ ] Косметика: «появляется в следующем обновлении» → «появится»; убрать мёртвую строку
      `now_countdown_ongoing`; самописный `Long.abs()` → `kotlin.math.abs`.

### Разрешённые файлы

- `app/src/main/java/ru/titeha/svetoplan/feature/now/**`
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/ru/titeha/svetoplan/feature/now/**` (чистые хелперы полосы/сводки)

### Сделать

1. **Полоса дня (Canvas):** 24 ч выбранных местных суток; сегменты: ночь / астрономические /
   навигационные / гражданские сумерки / золотой / синий / день — из `SunEvents` и
   golden/blue интервалов состояния; цвета — из токенов темы (в красной теме без
   синих/зелёных); маркер текущего времени — только если выбранная дата = сегодня;
   подписи часов (0/6/12/18/24). Маппинг «момент → доля полосы» — чистая функция
   (покрыть юнит-тестом в app: границы суток, DST-сутки 23/25 ч через zoneId).
2. **Сводка на 3 дня:** выбранная дата + 2 следующие; строки: дата, восход, закат,
   золотой час (первый интервал или «нет»), фаза Луны. Данные — через `buildNowState`
   (в ViewModel, не в UI-потоке); без погоды. Null-события → «не восходит»/«не заходит».
3. Полоса и сводка — под существующим контентом (прокрутка уже есть); тач-цели ≥48 dp;
   все строки — strings.xml.

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL, 0 failed; число тестов
   core и app отдельно (в app должны появиться новые тесты маппинга полосы).
2. `.\gradlew :app:assembleDebug` — BUILD SUCCESSFUL.
3. На устройстве: демо-точка → скриншот полосы и сводки по §11 (приложить путь + PNG-сигнатуру);
   переключить тему на красную (вкладка «Ещё») → скриншот полосы (без синих/зелёных).
4. Отсчёт +3 дня в формате «N д …» — скриншот или описание проверки.
5. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы; `.agent/plans/**`, `docs/`,
   манифест, зависимости не тронуты.
6. Один коммит; отчёт — `.agent/reports/M1-04c.md` + чат, дата фактическая, модель устройства
   фактическая (M2101K6G = Redmi Note 10 Pro, Android 13).

Коммит: `feat(now): add day timeline and 3-day summary`

Коммит: `feat(now): add day timeline and 3-day summary`

---

## M1-04c-fix — Полоса не рендерится + семантика «Сейчас» (аудит M1-04c + внешний A-01/02/04/05)

Подробно: `.agent/plans/audit/M1-04c-review.md` (REQUEST CHANGES; скриншоты
`.agent/reports/M1-04c/audit-strip-missing.png`, `audit-summary.png`) и
`.agent/plans/audit/EXTERNAL-AUDIT-2027-01-01.md` (A-01, A-02, A-04, A-05).
Исполнитель тот же: Ornith-1.5-35B-A3B Q6_K_L, 128k.

### Окружение

То же, что в M1-04c: Windows 11 / PowerShell 5.1 (`.\gradlew`), репозиторий
`W:\Projects\Android\Svetoplan` ветка `master`, JDK — JBR (toolchain 21 сам), Kotlin 2.5.0,
Compose BOM 2026.12.00, JUnit 4. При «синтаксической ошибке в валидном коде» —
`.\gradlew --stop`. Устройство `316c01b4` (M2101K6G, Redmi Note 10 Pro, Android 13);
скриншоты — по AGENTS §11 (враппер phone.sh сейчас не работает: путь adb в скилле неверный;
использовать прямой adb из PATH). **`.agent/plans/**` и `docs/` не трогать**; отчёт —
`.agent/reports/M1-04c-fix.md` + чат (дата/модель — из команд, не из памяти). Один коммит,
автор по умолчанию, сообщение из карточки. Зависимостей не добавлять.

### Разрешённые файлы

- `app/src/main/java/ru/titeha/svetoplan/feature/now/**`
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/ru/titeha/svetoplan/feature/now/**`
- `core/src/main/kotlin/ru/titeha/svetoplan/core/now/BuildNowState.kt` (A-01)
- `core/src/test/kotlin/ru/titeha/svetoplan/core/now/BuildNowStateTest.kt` (A-01 тест)

### Сделать

1. **Полоса рендерится:** рисовать сегменты по `DrawScope.size.width` внутри Canvas
   (убрать зависимость от внешнего `canvasWidth`/onSizeChanged для рисования); деления —
   через BoxWithConstraints. Скриншот с цветными сегментами и маркером «сейчас» — обязателен.
2. **Полярные случаи полосы:** полярный день → DAY-сегмент (признак по знаку высоты Солнца
   из состояния или полуденной высоты); полярная ночь — сумеречные границы, остальное NIGHT.
   Тест в DayTimelineTest на оба случая.
3. **GOLDEN-сегмент = интервалы goldenWindows целиком** (−4…+6 по умолчанию), без противоречия
   с временами в сводке; сумеречные сегменты вокруг. Тест на соответствие границ.
4. **Секунды в отсчёте** для <24 ч («ЧЧ:ММ:СС»), >24 ч — «N д ЧЧ:ММ» (как сейчас).
5. **SummaryField:** зазор между подписью и значением (spacedBy/weight), длинное значение
   переносится, не слипается.
6. **A-01:** положение Солнца/Луны — на момент выбранной даты: для «сегодня» `Instant.now()`,
   для другой даты — `date.atTime(LocalTime.now(zoneId)).atZone(zoneId).toInstant()`
   (в BuildNowState или ViewModel — выбрать, зафиксировать в KDoc); тест: date=25.12,
   nowInstant=24.12 → sunPosition соответствует 25.12.
7. **A-02:** пересчёт состояния раз в минуту пока экран открыт (LaunchedEffect с delay(60_000)
   → сеттер/refresh ViewModel), либо явная подпись «на HH:mm» — выбрать первое.
8. **A-04:** «Сегодня/Завтра/+3» и isToday/isTomorrow/isPlusThree — от `LocalDate.now(state.zoneId)`.
9. **A-05:** offsetLabel — смещение на выбранную дату (`state.nowInstant`/полдень даты), не на сейчас.
10. Косметика: «появляется» → «появится».

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` — BUILD SUCCESSFUL,
   0 failed; число тестов core и app отдельно; новые тесты (полярная полоса, GOLDEN-границы,
   A-01) проходят.
2. На устройстве: демо → скриншот полосы с ЦВЕТНЫМИ сегментами и маркером «сейчас» (§11,
   путь + PNG-сигнатура); красная тема → скриншот полосы; сводка без слипшихся подписей.
3. «Завтра» показывает положение Солнца на завтрашний момент (A-01) — скриншот или
   описание проверки; отсчёт с секундами.
4. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы.
5. Один коммит; отчёт — `.agent/reports/M1-04c-fix.md` + чат, факты из команд.

Коммит: `fix(now): render day timeline, polar/golden segments, countdown seconds, date semantics`

---

## M1-05 — Календарь/выбор даты

Разрешённые файлы: `app/.../feature/now/**`, `app/.../ui/components/**`, `strings.xml`.

Сделать: выбор даты (тап по дню → датапикер/календарь), ограничение 2000–2100, кнопки
«Сегодня»/«+1 день»; выбранная дата общая для экранов (через ViewModel/state). Месячная сетка
(F-02) — P1, НЕ делать в этом шаге.

Коммит: `feat(now): add date picker with 2000-2100 range`

---

## M1-07 — «Почему время может отличаться»

Разрешённые файлы: `app/.../feature/more/**` (или отдельный экран), `strings.xml`.

Сделать: статический экран-текст (без сети) по FR-14.1: часовой пояс, рефракция, высота над морем,
точность GPS, полярные условия; кнопка/ссылка на экран доступна из «Ещё». Тексты — по-русски,
в `strings.xml`.

Коммит: `feat(ui): add why-time-may-differ screen`

---

## M1-08 — Полярные подписи золотого часа

Замечание аудита M1-04b-fix (перенесено сюда, исправить в этом шаге):
- [ ] `NowScreen.nullEventRes`: при полярном дне (rise=null И set=null) показывает
      «Солнце не восходит» — должно быть «не заходит». Различать по знаку высоты Солнца
      (`state.sunPosition?.altDeg > 0` → «Солнце не заходит», иначе «не восходит»);
      покрыть проверкой (Мурманск 21.06 vs 21.12).


Разрешённые файлы: `core/.../core/astro/**` (логика подписей/флагов), `app/.../feature/now/**`,
`strings.xml`.

Сделать: если за сутки нет восхода — интервал «−4°…+6°» подписывается
«Солнце низко, диапазон золотого часа; прямого света нет», а не как обычный золотой час;
подписи «восход не наступает» и «золотого часа нет» независимы; пустой список — «сегодня не бывает»
(не 00:00/NaN). Тесты на Мурманск 21.12 и 21.06.

Коммит: `feat(astro): add polar-day labels for golden hour`
