# Аудит M0-03c — исправление замечаний M0-03b

Коммит: `beeb5da` · аудитор: планировщик · дата: 27.12.2026

## Проверено

- Файлы: `MainActivity.kt`, `feature/more/MoreScreen.kt`, `ui/navigation/SvetoplanNavHost.kt`
  (только разрешённые); других правок нет — OK.
- п.1 (тема): `MainActivity` держит `theme` (`rememberSaveable`) и передаёт
  `SvetoplanNavHost(theme, onThemeChange)` → `MoreScreen(current, onThemeChange)`; локального
  состояния в `MoreScreen` больше нет — **исправлено**.
- п.2 (layout): `StubHeader` и `ThemeSwitcher` — `fillMaxWidth()`, у `Column` добавлен
  `verticalScroll(rememberScrollState())` — **исправлено**.
- п.3: лишняя `Surface` в `MainActivity` убрана — **исправлено**.
- п.4: комментарий в `SvetoplanNavHost` исправлен — **исправлено**.
- Самостоятельный прогон: `:core:test` (2), `:app:testDebugUnitTest` (7), `:app:assembleDebug` —
  BUILD SUCCESSFUL. Строк UI в коде нет, зависимостей/разрешений не добавлено.

## Мелочи (не блокируют)

- У `SvetoplanNavHost` дефолты `theme = AppTheme.DARK, onThemeChange = {}`: если новый вызов
  забудет прокинуть колбэк, переключатель молча перестанет работать. На будущее — дефолты убрать
  или сделать `@VisibleForTesting`-перегрузку (не срочно).

## Вердикт

**APPROVE** — M0-03b/M0-03c закрыты. Дальше: карточка **M0-04** (README «Как собрать» + NOTICE).
