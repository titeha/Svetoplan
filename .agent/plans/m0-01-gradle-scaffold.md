# План M0 — каркас сборки (M0-01/M0-02 + EXP-01)

Контекст: `docs/03-PLAN-AND-ACCEPTANCE.md` §3, `docs/02-TECH-SPEC.md` §2/§17, `PROMPT.md` §2.
База: коммит ab99cb1. Статус: 26.12.2026.

## Цель

Собираемый пустой каркас: `:core` (Kotlin/JVM) + `:app` (Android), версии по `02-TECH-SPEC.md` §2;
проходят `:core:test`, `testDebugUnitTest`, `assembleDebug`, `assembleRelease`, `lintRelease`.
Закрыть EXP-01 (связка версий) отчётом в `docs/experiments/`.

## Ограничения

- Окружение: `JAVA_HOME=C:\Program Files\Android\Android Studio\jbr` (**JBR 25.0.4.1**, не 21 — годится
  как JDK для AGP 9; зафиксировать в EXP-01), `ANDROID_HOME=C:\Android\Sdk` (platforms 36/37,
  build-tools 35–37), Google Maven и Maven Central доступны.
- **Room: группы `androidx.room3` НЕТ (404), версии 3.0.3 НЕТ; последняя `androidx.room` — 2.8.5.**
  Требуется решение владельца. Остальные версии §2 подтверждены в репозиториях (AGP 9.4.1,
  Gradle 9.8.1, Kotlin 2.5.0, Compose BOM 2026.12.00, Navigation 2.10.2, Activity Compose 1.13.1,
  Lifecycle 2.11.1, KSP 2.3.16, DataStore 1.3.0, CameraX 1.7.0, MapLibre 13.8.1, GeographicLib 2.1).
- almanac v0.16.0: тег и commit `5ad5f770f23d5f4443fea8e063566976c1f585fd` совпадают со спекой.
- Плагин `org.jetbrains.kotlin.android` НЕ подключать (AGP 9 встроенный Kotlin).
- Не менять applicationId/minSdk/targetSdk; без новых зависимостей; никаких Google-зависимостей.

## Шаги

| ID | Действие | Проверка | Статус |
|---|---|---|---|
| S1 | Уточнить у владельца версию Room (2.8.5 или 2.7.x), зафиксировать в DECISIONS | владелец ответил | done: 2.8.5 (D-07) |
| S2 | Каркас: wrapper 9.8.1, settings/build .kts, catalog, модули `:core`/`:app` по §3, версии §2 | `gradlew help` | done |
| S3 | Минимальный код: заготовка приложения и по тесту в `:core` и `:app` | `gradlew :core:test :app:testDebugUnitTest` | done: 2 + 1 тест |
| S4 | Отчёт `docs/experiments/EXP-01.md` (версии, Room, JBR 25, доступность репозиториев) | файл есть, факты совпадают | done |
| S5 | `assembleDebug`, `assembleRelease` (без подписи), `lintRelease` | выводы команд | done: все BUILD SUCCESSFUL, debug APK 13,75 МБ |
| S6 | Коммит `build: add Gradle scaffold (M0-01, M0-02, EXP-01)` | `git status` чист | done: 7008dca |

## Definition of Done (M0-01/M0-02)

- [ ] `gradlew :core:test :app:testDebugUnitTest` зелёные.
- [ ] `gradlew :app:assembleDebug`, `assembleRelease`, `lintRelease` зелёные.
- [ ] `:core` не видит Android SDK.
- [ ] `docs/experiments/EXP-01.md` написан; решение по Room — в `docs/DECISIONS.md`.
- [ ] Один коммит каркаса; нет ключей/секретов в git.

## Executor/Reviewer

Executor: основной агент сессии. Reviewer: GLM-4.7-Flash (`docs/10-TEAM.md`).
Новые зависимости — только с разрешения владельца (AGENTS §4).

## Журнал

- 26.12.2026: окружение проверено; все версии §2 подтверждены, КРОМЕ Room 3.0.3 (не существует).
  almanac v0.16.0/commit валидны. Документы закоммичены (ab99cb1). Блокер S2: нужна версия Room.
