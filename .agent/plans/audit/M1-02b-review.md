# Аудит M1-02b — Ephemeris + AlmanacEphemeris (Солнце/Луна)

Коммит: `24eb0bd` · аудитор: планировщик · дата: 29.12.2026

## Проверено

- `git show --stat`: 6 файлов, все разрешённые (`Ephemeris.kt` новый, `AlmanacEphemeris.kt`,
  `MoonPhase.kt` опечатка, 3 теста). Almanac-исходники, манифест, build-файлы не тронуты; секретов нет.
- Замечания аудита M1-02a закрыты: KDoc `SkyResult.OutOfRange`, текстовая ссылка DL-20,
  «новолуния», `assertNull` в ModelTypesTest.
- `SunObserver` → `Observer` (обёртка, almanac-тип не торчит наружу) — разрешено карточкой.
- API по §4.2: все 6 методов; определения §4.3 заявлены в KDoc и подтверждены эталонами.
- Самостоятельный прогон: `:core:test` — 26 tests, 0 failed (AlmanacEphemerisTest 7,
  EphemerisTest 7, GeoPointTest 2, ModelTypesTest 10); `:app:testDebugUnitTest` — 0 failed;
  `assembleDebug` — OK (exit=0). `import android\.` в ядре — 0.
- Эталоны совпадают с карточкой и проходят ±2 мин: Москва 21.06 (03:44/21:18/12:31 MSK),
  Москва 24.12 (08:58/15:59/12:29), Сочи 21.06 (04:39/20:06); высота в полдень 56–59°
  (= 57–58 ±1°). Окна — местные сутки (+03:00 → UTC), не UTC-сутки. Допуск не расширялся.
- DL-20: положения → `SkyResult.OutOfRange`, события → null/пустой список, исключения наружу
  не проходят; граничный тест 2101-01-01 есть.

## Блокирующие замечания (REQUEST CHANGES)

1. **`AlmanacEphemeris.moonInfo`, catch-ветка (строка ~108): выдуманные данные**
   `MoonInfo(0.0, 0.0, MoonPhase.NEW, false)` при вне диапазона. Это запрещённая заглушка
   (AGENTS §5 «nullable для событий, которых нет»; DL-20 — состояние, не фейк): UI покажет
   «новолуние, 0%» для даты вне диапазона. Исправить: сигнатура `moonInfo(instant): MoonInfo?`,
   вне диапазона — `null`; обновить KDoc интерфейса и тест `outOfRange_doesNotThrow`
   (assertNull вместо isFinite). Потребителей у метода пока нет — менять сигнатуру безопасно;
   изменение контракта зафиксировано этим аудитом (согласуется с DL-20, §4.2 не нарушает —
   там показан сырой вызов almanac, а не nullability обёртки).
2. **Маппинг фаз `phase()` (строка ~143): сдвиг на пол-октанта.** `floor(phase*8)` даёт
   NEW диапазон [0; 0.125), а октанты должны центрироваться на точных фазах:
   NEW ≈ [0; 0.0625) ∪ [0.9375; 1). Семантика входа подтверждена по исходнику
   `io/openwaters/almanac/Illumination.kt`: `phase` — синдический цикл [0,1), 0 = новолуние,
   `waxing = phase < 0.5`. Ошибка ≈ 1.8 суток на границах (например, phase 0.07 — уже серп,
   а вернётся NEW). Исправить: `(phaseSynodic * 8.0).roundToInt() % 8`; сделать функцию
   `internal` (например, `moonPhaseOf`) и покрыть тестами границ: 0.0→NEW, 0.1→WAXING_CRESCENT,
   0.25→FIRST_QUARTER, 0.4→WAXING_GIBBOUS, 0.5→FULL, 0.6→WANING_GIBBOUS, 0.75→LAST_QUARTER,
   0.9→WANING_CRESCENT, 0.95→NEW.

## Не блокирующие (сделать в том же фиксе, раз файл трогается)

3. `EphemerisTest.assertWithin2min`: `actual!!` — заменить на `assertNotNull` + локальная val
   (или `requireNotNull`), без `!!` (AGENTS §5).
4. KDoc `Ephemeris.sunAltitudeEvents`: «сначала восход (rising), затем закат (falling)» —
   неверно в общем случае (порядок хронологический, первый может быть falling, если окно
   начинается после восхода). Переформулировать: «в хронологическом порядке».

## Вердикт

**REQUEST CHANGES** — пункты 1–2 блокирующие, 3–4 в тот же фикс. Без нового объёма.
Карточка: **M1-02b-fix** (`.agent/plans/tasks/M1-tasks.md`), исполнитель тот же
(Ornith-1.5-35B-A3B Q6_K_L).

## Следующий шаг

После фикса — повторный аудит (тесты + diff), затем M1-02c (золотой/синий час).
