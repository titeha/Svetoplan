# Аудит M0-03b — каркас навигации (5 вкладок)

Коммит: `f1c90f1` · аудитор: планировщик · дата: 27.12.2026

## Проверено мной

- Изменены файлы задачи: `MainActivity.kt`, `ui/navigation/{SvetoplanNavHost,StubScreen}.kt`,
  `feature/{now,planner,ar,calc,more}/*Screen.kt`, `res/drawable/ic_nav_*.xml`, `strings.xml`,
  `AppPalettesTest.kt`. Манифест, build-файлы, версии, зависимости, разрешения не тронуты — OK.
- Строки UI — в `strings.xml`; в коде литералов нет; `!!`, `GlobalScope`, `runBlocking` — нет.
- Замечания M0-03a: `rememberSaveable` — сделано; `roundToInt` — сделано; вторая обёртка
  `MaterialTheme` убрана (но `Surface` в `MainActivity` остался — см. п.3).
- Самостоятельный прогон: `:core:test` 2/0, `:app:testDebugUnitTest` 7/0, `:app:assembleDebug` OK.

## Блокирующие замечания (REQUEST CHANGES)

1. **Переключатель тем не работает (регрессия M0-03a).** `MoreScreen.kt:35` держит собственное
   `var theme by rememberSaveable { mutableStateOf(AppTheme.DARK) }`, а `SvetoplanTheme(theme)`
   читает состояние из `MainActivity.kt:32`. Экран «Ещё» меняет только свой локальный `theme`
   (подпись «Тема: …»), на приложение это не влияет — тема не переключается.
   Исправить: поднять состояние темы в `MainActivity` и прокинуть вниз
   `SvetoplanNavHost(theme, onThemeChange)` → `MoreScreen(current, onThemeChange)`.
2. **Переключатель тем уезжает за экран.** `MoreScreen.kt:47` (`StubHeader`) и `:67`
   (`ThemeSwitcher`) используют `Modifier.fillMaxSize()` внутри `Column`: первый забирает всю
   высоту, кнопки переключения тем получают 0 высоты и недоступны. Исправить: `fillMaxWidth()`
   у обоих + прокрутка (`verticalScroll`) или `weight`.

## Не блокирующие

3. `MainActivity.kt:36` — лишняя `Surface(fillMaxSize())` внутри `SvetoplanTheme` (она уже даёт
   `Surface`); убрать.
4. Комментарий `SvetoplanNavHost.kt:33` про `currentBackStackEntryAsState() (rememberSaveable)` —
   неточно; описать факт: состояние сохраняет `rememberNavController()`.
5. Таб «AR» — обычный пункт панели, а по `05-UI-UX.md` §3.5 задумана центральная кнопка 56 dp.
   Не входит в M0-03b — отметить на M5, не блокирует.
6. Процесс: черновик `.agent/plans/audit/M0-03b-review.md` был создан исполнителем и заменён
   этим файлом. Аудит пишет планировщик; исполнителю создавать/менять файлы в `.agent/plans/audit/`
   нельзя.

## Вердикт

**REQUEST CHANGES** — исправить п.1–2 (блокирующие) и п.3–4, отчитаться.
Исполнитель: карточка `M0-03c` в `.agent/plans/tasks/M0-tasks.md`. Следующий шаг — после APPROVE.
