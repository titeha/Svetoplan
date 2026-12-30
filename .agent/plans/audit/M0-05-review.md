# Аудит M0-05 — instrumentation smoke

Коммит: `9785eae` · аудитор: планировщик · дата: 30.12.2026

## Проверено

- 1 файл `MainActivitySmokeTest.kt` — разрешён; build.gradle.kts не изменён; манифест не тронут.
- Компиляция: `:app:assembleDebugAndroidTest` — BUILD SUCCESSFUL (мой прогон);
  `:core:test` 43/0, `:app:testDebugUnitTest` 14/0, `assembleDebug` OK.
- Формально критерий карточки («достаточно компиляции») выполнен.

## Блокирующее замечание

1. **Тест не сможет пройти на устройстве.** Espresso `onView(withText(R.string.nav_now))`
   ищет View в иерархии android.view; Compose рисует всё в одном `AndroidComposeView` и
   не создаёт TextView — матча не будет, `NoMatchingViewException`. Обоснование в KDoc
   («Compose-текст экспонируется в accessibility-semantics, поэтому plain Espresso»)
   неверно: semantics видны ComposeTestRule / UiAutomator, но не Espresso ViewMatchers.
   Компиляция это не ловит; владелец получит падение при первом прогоне.
2. Заявление исполнителя про артефакт `ui-test-junit4:1.13.1` («всего 23 класса, только
   ActivityScenarioRule») не соответствует действительности: ActivityScenarioRule живёт в
   `androidx.test.ext:junit`, а `createComposeRule` — в `ui-test-junit4`; вероятно, осмотрен
   не тот артефакт. В зависимостях проекта `ui-test-junit4` нет (проверено app/build.gradle.kts).

## Живая проверка

Не выполнена: устройство 316c01b4 отключилось (adb: no devices, перезапуск сервера не помог).
`connectedDebugAndroidTest` — «No connected devices». Статический вывод п.1 от этого не меняется.

## Процесс

- Исполнитель (сессия M0-05) вписал заметку о реализации в карточку планировщика
  `.agent/plans/tasks/M0-tasks.md` (не закоммичено). Карточка восстановлена планировщиком;
  заметка перенесена сюда: «plain Espresso, ActivityScenarioRule; Compose UI Test не применён,
  зависимости не добавлялись; assembleDebugAndroidTest OK».
- В карточке M0-05 не было запрета на `.agent/plans/**` (добавлен позже, в M1-03) — впредь
  запрет во всех карточках.

## Варианты исправления (решение владельца)

A. **Разрешить тестовые зависимости Compose** (BOM 2026.12.00, Apache 2.0, только тесты):
   `androidTestImplementation(platform(compose.bom))` + `androidTestImplementation(ui-test-junit4)`
   + `debugImplementation(ui-test-manifest)`; тест переписать на
   `createAndroidComposeRule<MainActivity>()` + `onNodeWithText(...).assertIsDisplayed()`.
   Это новые зависимости — по AGENTS §4 нужно явное разрешение владельца.
B. **Без новых зависимостей:** smoke через `ActivityScenarioRule.onActivity` — проверка, что
   activity RESUMED и окноattach (слабее: не проверяет текст вкладки, но честно и проходимо).

## Вердикт

**REQUEST CHANGES** — п.1 блокирующий (тест заведомо падает на устройстве). Ждём решения
владельца A/B; карточка M0-05-fix будет выдана после выбора. В неё же включены косметические
замечания к PolarEventsTest из аудита M1-03.
