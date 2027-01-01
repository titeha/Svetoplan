# AGENTS.md — правила для ИИ-агента

Ты работаешь в репозитории `W:\Projects\Android\Svetoplan` (Android-приложение «Светоплан»).
Документы — на русском, код и коммиты — на английском. Отчёт владельцу — на русском, кратко и
по фактам.

## 1. Сначала прочитай

1. `README.md`
2. `docs/01-TZ.md`
3. `docs/02-TECH-SPEC.md`
4. `docs/03-PLAN-AND-ACCEPTANCE.md`
5. `docs/05-UI-UX.md`
7. `docs/FEATURES.md` — функции и Free/Pro (главнее других документов)
8. `docs/DECISIONS.md` — решения и открытые вопросы; пункт `OPEN` не решать самому
6. `docs/04-AI-ASSISTANT.md` — только если задача про ИИ (Phase 2)

Перед кодом кратко подтверди, что прочитал, и назови milestone/задачи, которые будешь делать.

## 2. Стек

- Kotlin 2.5.0, AGP 9.4.1, Gradle 9.8.1, JDK 21 (toolchain; JBR 25 из Android Studio годится для запуска — EXP-01).
- Встроенный Kotlin AGP 9: плагин `org.jetbrains.kotlin.android` не подключать.
- compileSdk 37 (минор 1, `compileSdkMinor = 1`) / targetSdk 36, minSdk 26.
- Jetpack Compose (BOM 2026.12.00), Material 3, Navigation Compose 2.10.2, Activity Compose 1.13.1,
  Lifecycle 2.11.1, Room 2.8.5 (`androidx.room`, KSP 2.3.16), DataStore 1.3.0.
- MapLibre Native Android 13.8.1 (OSM), CameraX 1.7.0, `openwatersio/almanac` v0.16.0
  (commit `5ad5f770f23d5f4443fea8e063566976c1f585fd`, MIT, `vendor/almanac`).
- applicationId/namespace: `ru.titeha.svetoplan`.
- Модули: `:core` (Kotlin/JVM, без Android) и `:app`.
- Точные версии — только в Version Catalog и Gradle Wrapper; динамические (`2.+`) запрещены.
  Все версии выше — кандидаты EXP-01; после EXP-01 зафиксировать в `libs.versions.toml`.

## 3. Команды

```bash
./gradlew :core:test :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
./gradlew :app:lintRelease

```

JDK 21 (`jvmToolchain(21)`): `JAVA_HOME` — JBR Android Studio (на машине владельца JBR 25 — EXP-01). Не запускать сборку через
Python/батники. Не добавлять `local.properties`/`keystore.properties` в git.

## 4. Запреты

- **Никаких Google-зависимостей:** Play Services, Firebase, Google Maps, FusedLocation, ARCore,
  Google Billing, реклама, аналитика, crash-репортеры.
- **Никакой сети в `core/*`.** В ядре нет HTTP, сокетов, загрузки файлов.
- **Не добавлять зависимости** без явного разрешения владельца (кроме уже перечисленных в
  `02-TECH-SPEC.md`).
- **Не менять** `applicationId`, `namespace`, `minSdk`, `targetSdk` без разрешения.
- **Не добавлять разрешения** в манифест без обновления таблицы §15 `02-TECH-SPEC.md`.
- **Не копировать** код/ассеты/тексты PhotoPills, Sun Surveyor, LightPlan; не использовать их
  имена и логотипы.
- **Не хардкодить** цену, валюту, строки интерфейса (только `strings.xml`), координаты.
- **Не использовать** Python, `.bat`, PowerShell-скрипты в репозитории; сборка — Gradle.
- **Не коммитить** секреты, keystore, `local.properties`.
- **Не подписывать** release debug-ключом.
- **Не менять** самовольно версии инструментов, поставщика карт и разрешения.
- **Не подгонять тесты** под неверный результат; при расхождении — остановиться и объяснить.
- **Алгоритмы и оптимизации, предложенные ИИ,** принимаются только после проверки на эталоне,
  тестов и замера до/после; LLM не используется в hot path (`02-TECH-SPEC.md` §23).

## 5. Правила кода

- UI-строки — только `res/values/strings.xml` (русский), плюрализация — `plurals`.
- Идентификаторы — английские; комментарии — русские/английские, по делу, без «воды».
- Чистые функции в `core/*`; никаких `android.*` импортов там.
- Время в ядре — `java.time.Instant` (UTC); отображение — через `ZoneId`.
- Ошибки не глотать; логировать в локальный журнал (без координат в сеть).
- Nullable-поля для событий, которых нет (полярный день/ночь); не подставлять 00:00.
- Формулы и допуски — как в `02-TECH-SPEC.md` §8; тесты на примеры оттуда.
- Новые экраны — по `05-UI-UX.md`; тёмная тема, крупные цифры, 48 dp.
- Никаких `!!` без причины; никаких блокирующих вызовов в main thread.
- Публичные API — `internal` по умолчанию; не расширять видимость без нужды.

## 6. Тесты и приёмка

- Новая чистая логика — с юнит-тестами (JUnit 4).
- Платформенное — instrumentation или ручной чек в отчёте.
- Перед закрытием задачи: `:core:test` и `:app:testDebugUnitTest` зелёные, `assembleDebug` собирается.
- Для AR/камеры/датчиков — проверка на реальном устройстве (если доступно); если нет —
  явно написать «не проверено на устройстве».
- Критерии приёмки — в `03-PLAN-AND-ACCEPTANCE.md`; без них задача не закрыта.

## 7. Коммиты

- Один подшаг — один коммит; Conventional Commits на английском:
  `feat(astro): add almanac wrapper`, `test(calc): cover ND stacking`.
- Не коммитить сломанную сборку.
- Не менять историю (`rebase`, `amend`) без просьбы.

## 8. Отчёт владельцу

Формат:

1. Что сделано (1–3 строки).
2. Коммиты (hash + subject).
3. Команды и результаты (`:core:test`, `testDebugUnitTest`: N tests, 0 failed; `assembleDebug`: OK).
4. Что не проверено и почему.
5. Риски/вопросы.

Без «готово», если нет вывода команд. Без обещаний «потом».

## 9. Стоп-условия

- Неясно, что делать, или противоречие в документах — спросить, не угадывать.
- Нужна новая зависимость/разрешение — спросить.
- Расхождение с эталоном > допуска — остановиться, не подгонять тест.
- Задача требует сети/Google — отклонить, предложить офлайн-вариант.
- Неясно, Free или Pro — спросить.
- Сборка падает из-за окружения (JDK/Android SDK) — сообщить, не переписывать проект.

## 10. Definition of Done

- [ ] Код компилируется, тесты зелёные.
- [ ] Критерии приёмки задачи выполнены.
- [ ] Нет нарушений запретов §4.
- [ ] Документы обновлены, если поведение изменилось.
- [ ] Новые зависимости и разрешения проверены (лицензия, merged manifest).
- [ ] Отчёт по §8.

## 11. Скриншоты с устройства

Проверка на телефоне: сначала прочитать навык `.pi/skills/svetoplan-phone/SKILL.md` и использовать
враппер `bash .pi/skills/svetoplan-phone/scripts/phone.sh ...` — adb, серийник, пакет,
установка/дамп/скриншоты уже настроены. Не искать adb и не перебирать порты заново.

`run_commands` в Cline на Windows исполняет команды в Windows PowerShell 5.1: `>` перекодирует
двоичный вывод в UTF-16 и портит файл. Скриншот с Android снимать только так:

```powershell
& $adb shell screencap -p /sdcard/shot.png
& $adb pull /sdcard/shot.png "$env:TEMP\shot.png"
```

Не использовать `adb exec-out screencap -p > file.png` в PowerShell 5.1 (альтернатива —
`cmd /c "adb exec-out screencap -p > file.png"`). Перед чтением картинки моделью проверить
сигнатуру PNG `89 50 4E 47`: файл, начинающийся с `FF FE`, битый (UTF-16), его читать бесполезно.
