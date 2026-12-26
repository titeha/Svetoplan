# Аудит M0-03a — темы приложения (dark/light/red-night)

Коммит: `ab1cf1f` · аудитор: планировщик · дата: 27.12.2026

## Проверено

- Изменены только разрешённые файлы: `ui/theme/{Color,Theme,Type}.kt`, `MainActivity.kt`,
  `strings.xml`, `AppPalettesTest.kt`. Манифест, build-файлы, версии не тронуты — OK.
- Запреты: нет `!!`, `GlobalScope`, `runBlocking`, `Thread.sleep`; в `:core` нет `android.*`.
- Строки UI — в `strings.xml` (`theme_dark/theme_light/theme_red/theme_current`); в коде строк нет.
- Токены §3.1 проверены поштучно — совпадают; §3.2 — 6 заданных + 3 разумных умолчания;
  §3.3 — заданные + `surfaceVariant`/`error` (в спеке не заданы, обоснованы).
- Красная тема: тест на отсутствие синего/зелёного доминирования и белого текста — есть.
- Типографика §3.4: headline 24 medium, titleSmall 14 medium ls 0.5, body 16/13, label 16,
  LargeNumber 36 sp medium `fontFeatureSettings = "tn01"` (tabular) — OK.
- Самостоятельный прогон: `:core:test` 2/0, `:app:testDebugUnitTest` 7/0 (1 + 6), `assembleDebug` OK.

## Замечания (не блокирующие, исправить в M0-03b или отдельным fix-коммитом)

1. `MainActivity.kt` — `ThemeDemoScreen` внутри `SvetoplanTheme` делает вторую обёртку
   `MaterialTheme {}` + `Surface(fillMaxSize)`; достаточно обёртки из `SvetoplanTheme`.
2. `MainActivity.kt` — тема хранится в `remember`, при повороте сбрасывается; для заготовки
   достаточно `rememberSaveable`.
3. В сообщении коммита/отчёте указан material3 1.4.0 — фактически BOM 2026.12.00 даёт material3
   **1.5.0**; поправить в отчёте (на код не влияет).
4. `AppPalettesTest`: сравнение RGB через `(red * 255).toInt()` хрупко к Float-округлению
   (0x0E/0x16 прошли, но на границах может дать ±1) — лучше `roundToInt()` или сравнение с допуском.

## Вердикт

**APPROVE** — задача выполнена; замечания носят косметический характер и не меняют поведение.
Рекомендация исполнителю: исправить п.1–2 вместе с M0-03b (там всё равно правится `MainActivity`),
п.3–4 — в отчёте/тесте по случаю.

## Следующий шаг

Карточка **M0-03b** (навигация, 5 вкладок) из `.agent/plans/tasks/M0-tasks.md`.
Ей же разрешено починить п.1–2 из этого ревью.
