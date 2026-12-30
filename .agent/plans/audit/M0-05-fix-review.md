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

## Живой прогон на устройстве (31.12.2026, владелец присутствовал)

**OK (1 test), 2.27 с** — `MainActivitySmokeTest` прошёл на Redmi Note 10 Pro (M2101K6G,
Android 13, MIUI 14). Путь к успеху (зафиксировать для других Xiaomi в EXP-05):

1. `INSTALL_FAILED_USER_RESTRICTED` — снято владельцем («Установка через USB», подтверждение
   на экране). Прерванная по таймауту установка оставила test-пакет без регистрации
   instrumentation — вылечено чистой переустановкой обоих APK (`adb install -r`).
2. MIUI молча блокировал запуск Activity из теста (START есть, ActivityRecord не создавался,
   фокус оставался на лаунчере). Помогло: «Отладка по USB (Настройки безопасности)»
   (`persist.security.adbinput=1`) **плюс** appops-разрешения приложению:
   `adb shell appops set ru.titeha.svetoplan SYSTEM_ALERT_WINDOW allow` и
   `adb shell appops set ru.titeha.svetoplan 10021 allow` (MIUI «всплывающие окна в фоне»).
   Гранты оставлены на устройстве (debug-приложение, оверлеи не использует) — для других
   Xiaomi повторить перед instrumentation-прогонами.
3. Выявился дефект самого теста: `onNodeWithText("Сейчас")` находил **2 узла** (метка вкладки
   + заголовок экрана-заглушки) → `assertIsDisplayed` падал. **Микро-фикс планировщика**
   (отклонение от разделения ролей, обосновано: одна строка, устройство подключено,
   живая проверка немедленно): `onAllNodesWithText(label).onFirst().assertIsDisplayed()`.
   Коммит планировщика, автор репозитория по умолчанию.

## Вердикт

**APPROVE** — M0-05 закрыт полностью, включая живой прогон на устройстве.
**M0 закрыт целиком**, остаток — только полевой прогон EXP-05 владельцем.

## Следующий шаг

Карточка **M1-06** — часовой пояс места (`.agent/plans/tasks/M1-tasks.md`), исполнитель
Ornith-1.5-35B-A3B Q6_K_L.
