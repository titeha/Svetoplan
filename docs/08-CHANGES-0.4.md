# Ревизия 0.4 — правки DeepSeek после обзора v0.3

Дата: 25.12.2026. База: v0.3. Кода нет, сборка не запускалась.

## Что изменено

| Область | Где | Изменение |
|---|---|---|
| Точные версии | `AGENTS.md` §2, `docs/02-TECH-SPEC.md` §2 | Зафиксированы: Kotlin 2.5.0, AGP 9.4.1, Gradle 9.8.1, Compose BOM 2026.12.00, Navigation 2.10.2, Activity 1.13.1, Lifecycle 2.11.1, Room 3.0.3, KSP 2.3.16, DataStore 1.3.0, MapLibre 13.8.1, CameraX 1.7.0, almanac v0.16.0 (commit `5ad5f770f23d5f4443fea8e063566976c1f585fd`). Все — кандидаты до EXP-01. |
| Определения almanac | `docs/02-TECH-SPEC.md` §4.3 | Вписаны конвенции из `CONTRACT.md`: `sunAltAz` — видимая/рефрактированная; `sunEvents` и `sunAltitudeEvents` — нерефрактированный геометрический центр; `moonEvents` — видимый край с рефракцией и параллаксом. EXP-02 больше не должен «выяснять» определения. |
| Геодезия | `docs/03-PLAN-AND-ACCEPTANCE.md` §14.3 | Эталоны пересчитаны независимо через GeographicLib (Karney, WGS84): Москва—СПб 634 601.95 м, азимут 320.140°; 1000 м на восток — 55.755799, 37.633227. Совпало с Vincenty до 0.01 км/0.01°. |
| Часовые пояса | `docs/02-TECH-SPEC.md` §4.5 | Добавлена офлайн-таблица «город → ZoneId» для РФ/СНГ (пример в документе, полный список — в assets) и поиск по ID/смещению. |
| Тень | `docs/01-TZ.md` FR-06.2, `docs/02-TECH-SPEC.md` §7 | Порог «неустойчивой» длины — UI-константа `SHADOW_UNSTABLE_BELOW_DEG`, по умолчанию 3° (было 2°); не физический закон. |
| Free/Pro | `docs/FEATURES.md`, `docs/DECISIONS.md` | FoV/кроп — Free; сохранённые планы — Free до 3, Pro без лимита; экспорт/импорт — Free. O-2 закрыт, добавлено D-06. |
| Карта | `docs/02-TECH-SPEC.md` §10 | Кандидаты для EXP-03: OpenFreeMap, Protomaps/PMTiles (self-host), MapTiler. Решение — после проверки условий и доступности из РФ. |
| Геодезия-зависимость | `docs/DECISIONS.md` D-02 | Karney/GeographicLib-Java принят; размер и лицензия проверяются в EXP-01. |
| Команда | `docs/10-TEAM.md` | Архитектор — облачный Qwen4 + архитектурный критик Qwen3.8-Flash-Next; кодовый ревьюер — GLM-4.7-Flash; исполнители — Ornith-1.5-35B-A3B (lead), Ornith-1.5-122B (тяжёлый), Ornith-1.5-9B (быстрый); пилот — Qwen4-35B-A3B; математик — Qwen3.8-27B; визуал — Qwen4-35B-A3B (mmproj), второй — Qwen3.6-35B-A3B. |

## Что удалено

- Внешние материалы других моделей: `Svetoplan_review_for_v03.md`, `Svetoplan-v0.2.zip`,
  `Svetoplan-v0.3.zip`, `Svetoplan.zip`.
- Исторические файлы `docs/06-REVIEW-0.2.md`, `docs/07-CHANGES-0.3.md` (перенесены в этот журнал).

## Не проверено

- Сборка и EXP-01 (Kotlin/AGP/Gradle/Compose/KSP/Room 3.0.3).
- `almanac` на Android (EXP-02): сборка, точность, размер, Kotlin metadata.
- AR на двух телефонах (EXP-05), таймер ND (EXP-08), AlignmentSearch (EXP-06).
- Поставщик тайлов (EXP-03); офлайн-пакет (EXP-04) — v1.1.
- Открытые вопросы владельцу: O-1 (офлайн-карта v1.0), O-3 (ИП/ООО), O-4 (точность AR),
  O-5 (горизонт v1.1), O-6 (устройства).
