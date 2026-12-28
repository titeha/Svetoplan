# EXP-02 — `almanac` (Kotlin/JVM) на Android: сборка, точность, размер

**Статус:** M0-07a (исходники) + M0-07b (подключение к `:core` + smoke) + M0-07c (отчёт заполнен,
  добавлена обработка диапазона). Код-часть пройдена; см. статус в `docs/DECISIONS.md`.
**Зависимость:** M0-07a. **Ответственный этап:** M0.
**Репозиторий:** `https://github.com/openwatersio/almanac` (MIT), `openwatersio/almanac` Kotlin/JVM.

## Цель

Проверить, что `almanac` v0.16.0 можно:
1. Подключить к `:core` (Kotlin/JVM, `jvmToolchain(21)`, без Android в исходниках библиотеки) и
   собрать (`includeBuild("vendor/almanac/kotlin")` или копия в `:core`).
2. Вызвать минимум API из `02-TECH-SPEC.md` §4.2 (`sunAltAz`) и убедиться, что значения не `NaN`/`0`
   и в разумных пределах.
3. Оценить влияние на размер APK (R8 в release) и проблемы Kotlin `metadata` при `includeBuild`.
4. Зафиксировать ограничение: «Android device validation pending» (README almanac) — проверка на
   реальном устройстве обязательна (в M1).

Отсюда не решаются определения углов и точность до эталонов (это §4.3/§4.4 и M1) — EXP-02 проверяет
интеграцию: сборка, вызов API, размер, `metadata`.

## Эталон для smoke (M0-07b)

Наблюдатель, Солнце — Москва, 2026-06-21 12:00 UTC. Разумные пределы (ориентир, не истина):
высота ~50–60°, азимут ~140–200°. Точные значения — в M1 против timeanddate/NOAA/USNO.

**Важно для M1.** Ориентир ~50–60° / ~140–200° рассчитан на солнечный полдень. 12:00 UTC — это
≈14:30 местного солнечного времени (Москва, долота даёт +2.5 ч), то есть послеобеденное солнце.
Фактические (верифицированные против наивной формулы) значения:
- **12:00 UTC** (эталон M0-07b): alt = **47.77°**, az = **235.52°** (ЮЗ). Проверка: наивная формула
  для угла времени H=(14.51−12)·15=37.75° даёт alt≈47°.
- **09:30 UTC** (реальный солнечный полдень): alt = **57.69°**, az = **179.43°** (Ю); сходится с
  `90−|55.75−23.44| = 57.69°`.
Значения almanac не `NaN`/`0`, физически корректны. Точные эталоны и определения углов — M1.

## Шаги

1. [M0-07a] Положить исходники в `vendor/almanac` (git submodule, тег v0.16.0,
   commit `5ad5f770f23d5f4443fea8e063566976c1f585fd`), сохранить `LICENSE`, `NOTICE`,
   `typescript/package.json`. Метаданные ревизии — `vendor/almanac.meta/COMMIT` в
   родительском репозитории (путь `vendor/almanac/COMMIT` занят submodule, в fork almanac
   коммиты не добавляем). Подключение к сборке — НЕ делать.
2. [M0-07b] Подключение. По умолчанию — `includeBuild("vendor/almanac/kotlin")` (+ зависимость
   `io.openwaters:almanac:<версия>`). **На машине исполнителя `includeBuild` упал**: included build
   almanac требует toolchain JDK 17, которого нет на машине, а провижининг JDK не настроен
   (`Toolchain download repositories have not been configured`; Foojay-резолвер в этой сборке
   Gradle 9.8 не резолвится, прямой download JDK 17 — 404). Перешли к санкционированному варианту
   «копия исходников в `:core`» (спека §4.1): исходники `kotlin/src/main/kotlin/io/openwaters/`
   скопированы в `core/src/main/kotlin/io/openwaters/almanac/`, `LICENSE`/`NOTICE` —
   `core/src/main/resources/META-INF/`. Зависимость и `includeBuild` из сборки убраны. Итог: `:core`
   компилируется на JDK 21 без отдельного toolchain almanac.
3. [M0-07b] Обёртка `AlmanacEphemeris` (только `sunAltAz`), smoke-тест с эталоном выше.
4. [M0-07c] Измерить размер, собрать release с R8, записать замечания. **Выполнено** (см. «Результаты»).

## Результаты

- Сборка `includeBuild` / копия: **копия исходников в `:core`** (см. шаг 2). `includeBuild` не
  использован — toolchain JDK 17 недоступен на машине исполнителя.
- Результат `sunAltAz` (Москва, 2026-06-21 12:00 UTC): **az = 235.52°**, **alt = 47.77°**
  (не NaN/0; ver. против наивной формулы — см. выше). Для солнечного полдня (09:30 UTC): az=179.43°,
  alt=57.69°.
- Подключение: **копия исходников в `:core`** (см. шаг 2). `includeBuild` и зависимость
  `io.openwaters:almanac` из сборки убраны — toolchain JDK 17 недоступен на машине исполнителя.
- Версия/SHA: v0.16.0, `5ad5f770f23d5f4443fea8e063566976c1f585fd`. Метаданные —
  `vendor/almanac.meta/COMMIT`.
- Результат `sunAltAz` (Москва, 2026-06-21 12:00 UTC): **az = 235.52°**, **alt = 47.77°**
  (не NaN/0; ver. против наивной формулы — см. выше). Для солнечного полдня (09:30 UTC): az=179.43°,
  alt=57.69°.
- Размер jar/aar almanac: **отдельного jar/aar нет** (copy-sources, а не отдельный модуля/dependency).
  Артефакт модуля — `core/build/libs/core.jar` = **281 КБ**. almanac = **22 файла, 4315 LOC** из
  **4416 LOC** в `:core` (~98 % содержимого `:core`). Оценить «МБ almanac» отдельно некорректно:
  это источники, скомпилированные вместе со всей `:core`.
- Влияние на base APK (debug / release, R8): debug APK собран (app-debug.apk ≈ 14.9 МБ, без R8);
  **release APK (R8 minify + shrinkResources) = 1.2 МБ** (`app-release-unsigned.apk`). R8 вырезает
  мёртвый код almanac — вкладка затенений/планет/приливов не попадает в APK. Значительно ниже
  бюджета D-05 (APK < 30 МБ).
- Kotlin `metadata`-проблемы при `includeBuild`: **не актуальны** — `includeBuild` не использован,
  copy-sources не создают отдельного модуля с `kotlin-metadata`/`.klib`. Отдельная оценка —
  потребовалась бы только при возврате к `includeBuild`.
- Обработка выхода за диапазон (замечание аудита M0-07b, DL-20): `AlmanacEphemeris.sunPosition`
  теперь перехватывает `AlmanacOutOfRangeException` и возвращает `SunResult.OutOfRange` вместо
  выброса в UI. Диапазон almanac: `1950-01-01 ≤ t < 2101-01-01`. Тесты на границах:
  `2099-12-31` и `2100-12-31` → `SunResult.Success`; `2101-01-01` → `SunResult.OutOfRange` (и
  контрольный тест: сырой `sunAltAz` на `2101-01-01` исключение всё ещё выбрасывает). API
  `sunPosition` изменён с `SunPosition` на `SunResult` (sealed).
- Ограничения: Android-device-validation pending — проверка на устройстве в M1; _не проверено на
  устройстве_. `:core` — чистый Kotlin/JVM, в нём нет `android.*` и сети; almanac вызывается только
  из `core/astro` (проверено). `:core` не зависит от Android Gradle plugin.

## Команды (M0-07b)

- `./gradlew :core:test` — ✅ 7 тестов (4 smoke + 3 на границы диапазона), 0 упало.
- `./gradlew :app:testDebugUnitTest` — ✅ зелёные.
- `./gradlew :app:assembleDebug` — ✅ BUILD SUCCESSFUL (app-debug.apk ≈ 14.9 МБ).
- `./gradlew :app:assembleRelease` — ✅ BUILD SUCCESSFUL (R8 minify + shrinkResources; app-release-unsigned.apk ≈ 1.2 МБ).

## Контроль `:core`

После M0-07b: в `:core` нет `android.*` импортов и сети; `almanac` вызывается только из
`core/astro`. Проверка запрета `android.*` — на уровне classpath (модуль без Android Gradle plugin).
