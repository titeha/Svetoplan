# EXP-02 — `almanac` (Kotlin/JVM) на Android: сборка, точность, размер

**Статус:** черновик (M0-07a —ложены исходники; M0-07b —подключение к `:core` + smoke; M0-07c —заполнить результаты).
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

## Шаги

1. [M0-07a] Положить исходники в `vendor/almanac` (git submodule, тег v0.16.0,
   commit `5ad5f770f23d5f4443fea8e063566976c1f585fd`), сохранить `LICENSE`, `NOTICE`,
   `typescript/package.json`. Метаданные ревизии — `vendor/almanac.meta/COMMIT` в
   родительском репозитории (путь `vendor/almanac/COMMIT` занят submodule, в fork almanac
   коммиты не добавляем). Подключение к сборке — НЕ делать.
2. [M0-07b] `includeBuild("vendor/almanac/kotlin")` в `settings.gradle.kts` (+ зависимость
   `io.openwaters:almanac:<версия>` в `core/build.gradle.kts`). Если `metadata` не сходится —
   вариант «копия исходников в `:core`» (по спеке §4.1). Оба варианта — только эти два.
3. [M0-07b] Обёртка `AlmanacEphemeris` (только `sunAltAz`), smoke-тест с эталоном выше.
4. [M0-07c] Измерить размер, собрать release с R8, записать замечания.

## Результаты

- Сборка `includeBuild` / копия: _(заполнить в M0-07b)_
- Результат `sunAltAz` (Москва, 2026-06-21 12:00 UTC): az = _ _, alt = _ _ (NaN/0 — отказ)
- Размер jar/aar almanac: _ _ МБ
- Влияние на base APK (debug / release, R8): _ _ МБ
- Kotlin `metadata`-проблемы при `includeBuild`: _ _
- Ограничения: Android-device-validation pending — проверка на устройстве в M1, _ _ не проверено.

## Команды

- `./gradlew :core:test :app:testDebugUnitTest` — _(ожидается)_
- `./gradlew :app:assembleDebug` — _(ожидается)_
- `./gradlew :app:assembleRelease` — _(ожидается, R8)_

## Контроль `:core`

После M0-07b: в `:core` нет `android.*` импортов и сети; `almanac` вызывается только из
`core/astro`. Проверка запрета `android.*` — на уровне classpath (модуль без Android Gradle plugin).
