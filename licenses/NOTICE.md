# NOTICE — Светоплан

Список зависимостей, фактически подключённых в сборку (`app` / `core`), на момент ревизии 0.4
(25.12.2026). Версии — из `gradle/libs.versions.toml`. Для релиза список строится по составу APK
включая транзитивные зависимости (02-TECH-SPEC.md §18).

## Зависимости выполнения

| Зависимость | Версия | Лицензия | Ссылка |
|---|---|---|---|
| AndroidX Core KTX | 1.20.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/core/core-ktx |
| Jetpack Compose (BOM + UI + Material3) | BOM 2026.12.00 | Apache License 2.0 | https://developer.android.com/jetpack/compose |
| Activity Compose | 1.13.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/activity |
| Lifecycle (runtime-compose, viewmodel-compose) | 2.11.1 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/lifecycle |
| Navigation Compose | 2.10.2 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/navigation |
| Room (runtime, ktx, compiler) | 2.8.5 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/room |
| DataStore (preferences) | 1.3.0 | Apache License 2.0 | https://developer.android.com/jetpack/androidx/datastore |
| JUnit (тесты) | 4.13.2 | Eclipse Public License 2.0 (EPL-2.0) | https://junit.org/junit4/ |
| androidx.test (ext-junit, runner, espresso) | 1.3.0 / 1.7.0 / 3.7.0 | Apache License 2.0 | https://developer.android.com/tools/instrumentation-testing |
| Compose UI Test: ui-test-junit4 (androidTest) | 1.13.1 (BOM) | Apache License 2.0 | https://developer.android.com/jetpack/compose/tools/compose-ui-test |
| Compose UI Test: ui-test-manifest (debug) | 1.13.1 (BOM) | Apache License 2.0 | https://developer.android.com/jetpack/compose/tools/compose-ui-test |

Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0

## Инструменты сборки (не входят в APK)

| Инструмент | Версия | Лицензия |
|---|---|---|
| Android Application Plugin (AGP) | 9.4.1 | Apache License 2.0 |
| Kotlin (JVM + Compose plugin) | 2.5.0 | Apache License 2.0 |
| KSP | 2.3.16 | Apache License 2.0 |
| Gradle | 9.8.1 | Apache License 2.0 |

## Не подключены на этом этапе (в каталоге версий, но пока не в сборке)

`MapLibre Native` (карта), `CameraX` (AR-визир), `GeographicLib-Java` (геодезия, D-02),
`openwatersio/almanac` (астрономия, EXP-02), RuStore Pay (биллинг), `llama.cpp` (Phase 2).
Добавляются отдельными задачами и заносятся в этот файл при подключении.
