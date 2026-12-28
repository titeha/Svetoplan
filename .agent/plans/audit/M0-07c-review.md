# Аудит M0-07c — отчёт EXP-02 + guard диапазона дат

Коммит: `555876f` · аудитор: планировщик · дата: 28.12.2026

## Проверено

- `EXP-02.md` заполнен фактами: копия исходников (DL-19), v0.16.0 / SHA `5ad5f77`, LOC
  almanac 4315 из 4416 в `:core`, release APK (R8) ≈ 1.1–1.2 МБ (у меня 1,11 МБ — совпадает),
  metadata «не применимо», device-validation «не проверено на устройстве». Данные не выдуманы.
- DL-20 реализован в коде: `AlmanacEphemeris.sunPosition` перехватывает
  `AlmanacOutOfRangeException` → `sealed SunResult { Success, OutOfRange }`; исключение наружу
  не проходит. Тесты: 2099/2100-12-31 → Success; 2101-01-01 → OutOfRange; контрольный тест
  подтверждает, что сырой almanac на 2101 бросает (граница существует, обёртка её ловит).
- `docs/DECISIONS.md`: EXP-02 отмечен пройденным (28.12.2026) с остатком «проверка на устройстве — M1».
- Самостоятельный прогон: `:core:test` 9/0 (AlmanacEphemerisTest 7 + GeoPointTest 2),
  `:app:testDebugUnitTest`, `:app:assembleDebug`, `:app:assembleRelease` — BUILD SUCCESSFUL;
  `app-release-unsigned.apk` = 1,11 МБ (в отчёте «≈1.2» — согласуется).
- Изменённые файлы — только разрешённые (EXP-02.md, DECISIONS.md, AlmanacEphemeris.kt, тест).

## Замечания (не блокирующие, перенести в M1-02a)

1. `SunResult.Success` содержит `position`; для будущих `moonPosition`/`starPosition`
   обобщить как `SkyResult`/generic в M1-02a (иначе плодить sealed-тип на каждое светило).
2. Название `SunResult.OutOfRange` — норм, но в KDoc желательно явно ссылаться на DL-20
   (одна строка), чтобы происхождение правила не искали по журналу.
3. Мелочь: в EXP-02.md блок «Результаты» дублирует строки «Подключение» и «sunAltAz»
   (результат M0-07b повторён) — почистить при следующей правке файла.

## Вердикт

**APPROVE** — M0-07a/b/c закрыты, **EXP-02 пройден** (кодовая часть; device-check — в M1).
M0 остаётся: M0-05 (instrumentation smoke), M0-06a/b (AR-прототип, EXP-05).

## Следующий шаг

Карточка **M0-06a** — `OrientationProvider` + AR-прототип (`.agent/plans/tasks/M0-tasks.md`),
исполнитель Ornith-1.5-122B (по маршрутизации; fallback 35B). После него M0-06b (EXP-05,
прогон владельцем на телефонах), затем — M1-02a.
