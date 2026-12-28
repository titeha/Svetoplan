# Аудит M1-02a — типы core/model + обобщение SkyResult

Коммит: `7254321` · аудитор: планировщик · дата: 29.12.2026

## Проверено

- `git show --stat`: 8 файлов, все разрешённые карточкой (5 новых типов `core/model`,
  `AlmanacEphemeris.kt`, smoke-тест, `ModelTypesTest`). Секретов/`local.properties` нет;
  исходники `io/openwaters/almanac` не изменены; манифест не тронут.
- Типы соответствуют карточке: `SkyPosition`, `SunEvents` (9 nullable `Instant?`, KDoc про
  null ≠ 00:00/NaN), `MoonInfo` + `MoonPhase` (8 значений в правильном порядке),
  `TimeInterval` — полуоткрытый `[start, end)`, `init { require(start < end) }` по образцу
  `GeoPoint`, переход через полночь допустим (абсолютные Instant). Всё immutable (`val`).
- Замечания M0-07c закрыты: `SunResult` → `SkyResult` (обобщён, `Success(SkyPosition)`),
  `SunPosition` перенесён в `core/model` как `SkyPosition`; smoke-тест обновлён (diff — только
  переименования, эталонные диапазоны не менялись); ссылка на DL-20 в KDoc есть.
- Ссылка DL-20: файл `docs/DECISIONS-LOG.md` существует, DL-20 на строке 223, якорь
  `#dl-20--даты-вне-диапазона-20002100-состояние-ui-не-краш` совпадает с заголовком.
  Подозрение аудитора на «неверное имя файла» не подтвердилось (в проекте есть и
  `DECISIONS.md`, и `DECISIONS-LOG.md`; DL-20 — в логе).
- Самостоятельный прогон: `:core:test` — 19 tests, 0 failed (AlmanacEphemerisTest 7,
  GeoPointTest 2, ModelTypesTest 10); `:app:testDebugUnitTest` — 0 failed;
  `:app:assembleDebug` — BUILD SUCCESSFUL (exit=0).
- `import android\.` в `core/src/main/kotlin` — 0 совпадений.
- Тесты осмысленные: границы `TimeInterval` (start == end, start > end → IAE), переход через
  полночь, null-поля `SunEvents`, частичные поля, порядок 8 фаз, data-равенство. Не `assertTrue(true)`.

## Замечания (не блокирующие, перенести в M1-02b)

1. `AlmanacEphemeris.kt`, KDoc `sunPosition`: осталась устаревшая ссылка `[SunResult.OutOfRange]`
   (тип переименован в `SkyResult`) — заменить на `[SkyResult.OutOfRange]`.
2. KDoc-ссылка DL-20: относительный путь `../../../../../docs/DECISIONS-LOG.md` — 5 уровней,
   а от `core/src/main/kotlin/ru/titeha/svetoplan/core/astro/` до корня — 9; ссылка битая.
   Заменить на текстовую `docs/DECISIONS-LOG.md` (DL-20) без относительного пути.
3. Мелочи: KDoc `MoonPhase` — опечатка «новолукия» → «новолуния»; в `ModelTypesTest`
   `assertFalse(e.rise != null)` читаемее как `assertNull(e.rise)` (стиль, по желанию).

## Наблюдение по окружению (без действий)

Исполнитель сообщил о зависшем Gradle/Kotlin-демоне (синтаксическая ошибка в валидном enum;
лечилось `--stop` + пересборка). У аудитора сборка стабильна. Если повторится — зафиксировать
в отчёте EXP/журнале, не «чинить» код.

## Вердикт

**APPROVE** — M1-02a закрыт. Замечания 1–3 перенесены в карточку M1-02b
(раздел «Сначала исправить замечания аудита M1-02a»).

## Следующий шаг

Карточка **M1-02b** — `Ephemeris` + `AlmanacEphemeris` (Солнце/Луна) + эталонные тесты ±2 мин
(`.agent/plans/tasks/M1-tasks.md`), исполнитель Ornith-1.5-35B-A3B Q6_K_L; расчёты сверяет
Qwen3.8-27B (сторона ревью). Расхождение с эталоном > допуска — СТОП, тест не подгонять.
Параллельно у владельца: M0-05 (instrumentation smoke, 9B/35B).
