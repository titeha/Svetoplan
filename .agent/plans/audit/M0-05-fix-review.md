# Аудит M0-05-fix — smoke через Compose UI Test (DL-21)

Коммит: `74e2144` · аудитор: планировщик · дата: 30.12.2026

## Проверено

- Diff: ровно 5 разрешённых файлов. Каталог: 2 записи **без version** (BOM управляет);
  build.gradle.kts: androidTest platform(bom) + ui-test-junit4, debugImplementation
  ui-test-manifest; Espresso не тронут; манифест/разрешения не тронуты; `.agent/plans/**`
  не тронуты (запрет соблюдён).
- Smoke: `createAndroidComposeRule<MainActivity>()` + `onNodeWithText(строка из
  R.string.nav_now).assertIsDisplayed()` — строка из ресурсов, не литерал; неверное
  обоснование про Espresso убрано, KDoc теперь корректен.
- Зависимости — ровно две из DL-21, проверенные планировщиком (M0-05-depcheck.md).
- `PolarEventsTest`: искажённые комментарии исправлены, `actual!!` → `requireNotNull`,
  самодельный `abs` → `kotlin.math.abs`; число тестов не менялось.
- NOTICE.md: обе тестовые зависимости добавлены (Apache 2.0, 1.13.1/BOM).
- Самостоятельный прогон: `:core:test` 43/0, `:app:testDebugUnitTest` 14/0,
  `assembleDebug`, `assembleDebugAndroidTest`, `assembleRelease` — BUILD SUCCESSFUL (exit=0).

## Живой прогон (аудитор, устройство вернулось в adb)

`connectedDebugAndroidTest`: установка APK отклонена устройством —
`INSTALL_FAILED_USER_RESTRICTED: Install canceled by user` (Xiaomi M2101K6G, Android 13:
запрет установки через USB). Тест НЕ выполнялся; отчёт исполнителя об этом честен.
**Действие владельца:** в настройках разработчика включить «Установка через USB»
(MIUI требует SIM/Mi-аккаунт) или подтвердить установку на экране; затем
`.\gradlew :app:connectedDebugAndroidTest`. До этого статус: «не проверено на устройстве».

## Мелочи (не блокирующие)

1. `PolarEventsTest` строка ~74: опечатка «загушка» → «заглушка» — при следующей правке
   файла (M1-08 трогает core/astro-тесты).
2. Отчёт исполнитель положил в `docs/M0-05-fix-report.md` (не закоммичен) — перенесён
   планировщиком в `.agent/reports/M0-05-fix.md`; правило о месте отчётов добавлено
   в §2 мастер-плана (пункт 10) и `.agent/reports/README.md`.
3. `.kotlin/` (пустой sessions-каталог Kotlin-демона) добавлен в `.gitignore`.

## Вердикт

**APPROVE** — M0-05 закрыт по коду и компиляции. Остаток: живой прогон smoke на устройстве
после снятия запрета установки (у владельца) — вместе с вечерним EXP-05.
**M0 закрыт целиком**, кроме двух ручных прогонов владельца: EXP-05 (полевой) и smoke на
устройстве.

## Следующий шаг

Карточка **M1-06** — часовой пояс места (`.agent/plans/tasks/M1-tasks.md`), исполнитель
Ornith-1.5-35B-A3B Q6_K_L.
