# Аудит M1-02b-fix — nullable moonInfo + центрированные октанты фаз

Коммит: `43ff1ed` · аудитор: планировщик · дата: 30.12.2026

## Проверено

- Diff: 3 файла, все разрешённые (`AlmanacEphemeris.kt`, `Ephemeris.kt`, `EphemerisTest.kt`);
  almanac-исходники, build-файлы, манифест не тронуты.
- Пункт 1: `moonInfo(instant): MoonInfo?`, catch → `null` с комментарием DL-20; KDoc интерфейса
  обновлён; `outOfRange_doesNotThrow` теперь `assertNull`. Выдуманных значений больше нет.
- Пункт 2: `moonPhaseOf` — `internal`, `(phaseSynodic * 8.0).roundToInt() % 8`; тест
  `moonPhaseOf_maps_octants` покрывает все 9 границ из карточки (0.0…0.95).
- Пункт 3: `assertWithin2min` — `assertNotNull` + `requireNotNull`, `!!` убран.
- Пункт 4: KDoc `sunAltitudeEvents` — «хронологический порядок», обещание «сначала восход» убрано.
- Самостоятельный прогон: `:core:test` — 27 tests, 0 failed (AlmanacEphemerisTest 7,
  EphemerisTest 8, GeoPointTest 2, ModelTypesTest 10); `:app:testDebugUnitTest` — 0 failed;
  `assembleDebug` — OK (exit=0). Эталонные тесты ±2 мин не ослаблялись (diff допусков нет).
- `import android.` / `!!` в нашем ядре — 0; единственный матч `!!` — в вендоренном
  `io/openwaters/almanac/TidalAstronomy.kt` (не наш код, не трогаем).

## Мелочи (не блокирующие)

- Лишняя пустая строка перед закрывающей скобкой `object AlmanacEphemeris` — косметика,
  убрать при следующей правке файла (M1-02c трогает core/astro).

## Вердикт

**APPROVE** — M1-02b закрыт вместе с фиксом (контракт `moonInfo: MoonInfo?` зафиксирован
аудитом M1-02b и этим ревью).

## Следующий шаг

Карточка **M1-02c** — золотой/синий час (`.agent/plans/tasks/M1-tasks.md`), исполнитель
Ornith-1.5-35B-A3B Q6_K_L. Эталоны: Мурманск 21.12 ≈11:11–14:21 MSK (±3 мин),
Москва 24.12 ≈08:30–10:17 и 14:42–16:29 MSK (±3 мин). Расхождение > допуска — СТОП.
