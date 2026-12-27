# Светоплан — планировщик света для фотографа (Android)

Рабочее название продукта. Приложение для русскоязычных фотографов: Солнце, Луна, Млечный Путь,
тени, AR-визир, экспозиция, ND и ГРИП — в одном приложении; расчёты и данные локальные. RuStore, рубли, без Google Play
Services, без рекламы и подписок.

| Параметр | Значение |
|---|---|
| Название | Светоплан (рабочее) |
| applicationId / namespace | `ru.titeha.svetoplan` |
| Слоган | Свет в нужном месте. В нужное время. |
| Платформа | Android 8.0+ (API 26), target/compile 36 |
| Язык | русский (ru-RU); английский — позже |
| Дистрибуция | RuStore (APK или AAB) |
| Монетизация | бесплатное ядро + Pro одним платежом в рублях; без подписки и рекламы |
| Аккаунт | не требуется |
| Сеть | расчётам не нужна; карта в v1.0 — онлайн с кэшем просмотренного |
| Google Play Services | не используются |

## Статус

Готово только ТЗ и проектные документы. Кода ещё нет, кроме каркаса сборки M0-01/M0-02
(`:core` + `:app`, EXP-01 пройден — см. `docs/experiments/EXP-01.md`). Версия документов — 0.4 (25.12.2026).

## Как собрать

Сборка — только через Gradle (Gradle Wrapper). Не запускать сборку через Python-скрипты или
`.bat`/batники: использовать `./gradlew`.

### Требования

- **JDK 21** (`jvmToolchain(21)`). Подходит JBR из Android Studio (на машине владельца — JBR 25,
  работает — EXP-01). `JAVA_HOME` — JBR Android Studio.
- **Android SDK:** `platforms/android-37.1` (обязателен — `compileSdk 37.1`, см. D-07) и
  `build-tools`.
- Android Studio (Beta/Canary) с вышеуказанными SDK и JBR — для запуска и отладки.

### Команды

```bash
# Юнит-тесты :core и :app
./gradlew :core:test :app:testDebugUnitTest

# Отладочная сборка (APK)
./gradlew :app:assembleDebug

# Релизная сборка (нужен keystore.properties, вне git — 02-TECH-SPEC.md §17)
./gradlew :app:assembleRelease

# Линтер
./gradlew :app:lintRelease
```

> `local.properties` (путь к SDK) и `keystore.properties` (подпись) — в git не коммитят.

## Документы

| Файл | Что внутри |
|---|---|
| [AGENTS.md](AGENTS.md) | Правила для ИИ-агента: стек, команды, запреты, критерии готовности |
| [PROMPT.md](PROMPT.md) | Готовые промпты: архитектору и кодеру |
| [docs/01-TZ.md](docs/01-TZ.md) | Продуктовое ТЗ: аудитория, сценарии, функции, границы, монетизация |
| [docs/02-TECH-SPEC.md](docs/02-TECH-SPEC.md) | Техническая спецификация: архитектура, алгоритмы, данные, биллинг |
| [docs/03-PLAN-AND-ACCEPTANCE.md](docs/03-PLAN-AND-ACCEPTANCE.md) | План работ M0–M9 (+ M10 ИИ), приёмка, тест-матрица, риски |
| [docs/04-AI-ASSISTANT.md](docs/04-AI-ASSISTANT.md) | ИИ-помощник для мощных аппаратов (Phase 2) |
| [docs/05-UI-UX.md](docs/05-UI-UX.md) | Экраны, навигация, темы, тексты, пустые состояния |
| [docs/FEATURES.md](docs/FEATURES.md) | Единственный источник правды: функции, версии, Free/Pro |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Решения, открытые вопросы, эксперименты |
| [docs/DECISIONS-LOG.md](docs/DECISIONS-LOG.md) | Журнал принятых решений: дата, почему, отклонённые альтернативы |
| [docs/08-CHANGES-0.4.md](docs/08-CHANGES-0.4.md) | Что изменено в ревизии 0.4 |
| [docs/09-REVIEW-RESPONSE-0.4.md](docs/09-REVIEW-RESPONSE-0.4.md) | Ответ DeepSeek на сводный обзор v0.2 (история) |
| [docs/10-TEAM.md](docs/10-TEAM.md) | Архитектор, исполнители, ревьюеры и распределение по milestone |

## Принятые решения

- **Kotlin + Jetpack Compose (Material 3)** — как в ShiftAlarm; модули `:core` (чистый Kotlin) и `:app`.
- **Астрономия:** `openwatersio/almanac` (Kotlin/JVM, MIT), исходники в `vendor/almanac`;
  запасной вариант — порт Astronomy Engine. См. риски в `02-TECH-SPEC.md`.
- **Карта:** MapLibre Native 13.8.1 + данные OpenStreetMap, без Google Maps SDK; офлайн-пакет — кандидат на v1.1.
- **Геодезия:** WGS84, Karney (GeographicLib-Java, MIT); высоты — с источником `gps/manual/dem/unknown`.
- **Геолокация:** `LocationManager`, без FusedLocationProvider.
- **AR:** CameraX + сенсоры устройства, без ARCore и без Google Play Services for AR.
- **Оплата:** только RuStore Pay SDK; один товар `pro_lifetime`. С 01.02.2026 платёжные SDK
  RuStore доступны только ИП/ООО — до оформления публикуем бесплатную версию.
- **ИИ:** не входит в v1.0; отдельный этап, только на устройстве, только по желанию.

## Как заказывать

1. **Чат-ИИ (архитектор):** дать `PROMPT.md`, раздел «Промпт архитектору», и попросить проверить ТЗ
   на противоречия и уточнить алгоритмы. Код на этом шаге не нужен.
2. **Кодирующий агент:** открыть репозиторий, дать `AGENTS.md` и `PROMPT.md`, раздел «Промпт кодеру».
   Начинать с M0, затем M1–M2, потом M3–M5. Один milestone за сессию.
3. **Ревью:** отдельный агент проверяет diff по `03-PLAN-AND-ACCEPTANCE.md`; без зелёных тестов
   и критериев приёмки задача не закрывается.

## Что уже проверено по рынку

- PhotoPills Classic — $10.99 навсегда (в РФ App Store 999 ₽), но в Google Play из России не
  покупается: платные приложения не продаются, российские карты не принимаются.
- В RuStore есть полная Sun Surveyor за 0 ₽, но сборка 2.4.20 (2021), «Загружено из Aptoide»,
  без калькуляторов экспозиции/ND/ГРИП.
- Гипотеза, не проверенная датированным конкурентным анализом: фотографу нужен один сценарий —
  спланировать съёмку в конкретной точке, сохранить план и проверить его на месте через AR.
- Платёжные SDK RuStore с 01.02.2026 доступны только ИП/ООО; BillingClient SDK отключён с 01.08.2026.
