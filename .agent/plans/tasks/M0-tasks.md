# Карточки заданий M0 — исполнителю (Ornith-1.5-35B-A3B)

Каждая карточка = одна сессия = один коммит. Общие правила — `.agent/plans/m0-m1-master.md` §2
(вставлять в промпт целиком). Карточку давать исполнителю по одной.

---

## M0-03a — Темы приложения (dark/light/red)

Цель: единая тема Compose с тремя режимами по `05-UI-UX.md` §3.

Разрешённые файлы:
- `app/src/main/java/ru/titeha/svetoplan/ui/theme/` (новые: `Color.kt`, `Theme.kt`, `Type.kt`)
- `app/src/main/res/values/colors.xml`
- `app/src/main/java/ru/titeha/svetoplan/MainActivity.kt` (только подключение темы)
- `app/src/test/...` (при необходимости)

Сделать:
1. Палитры по §3.1 (тёмная, по умолчанию), §3.2 (светлая), §3.3 (красная ночная: без синих/зелёных
   акцентов, белый текст заменяется красным).
2. `SvetoplanTheme(theme: AppTheme)`; enum `AppTheme { DARK, LIGHT, RED_NIGHT }` — пока в UI-слое,
   сохранение в DataStore НЕ делать (это M7-01).
3. Типографика §3.4: главное число 32–40 sp medium tabular figures.
4. Временный переключатель тем на экране-заготовке (3 кнопки; удалить его в M7).

Приёмка:
- `:app:assembleDebug` собирается; приложение запускается, все три темы переключаются.
- В красной теме нет синих/зелёных констант (проверить diff).

Коммит: `feat(ui): add app themes (dark/light/red-night)`

---

## M0-03c — Исправление замечаний аудита M0-03b (блокирующие)

Коммит: `fix(nav): wire theme state to app and fix More screen layout`

Разрешённые файлы: `MainActivity.kt`, `ui/navigation/SvetoplanNavHost.kt`,
`feature/more/MoreScreen.kt`, `feature/now/NowScreen.kt`, `feature/planner/PlannerScreen.kt`,
`feature/ar/ArScreen.kt`, `feature/calc/CalcScreen.kt`, `ui/navigation/StubScreen.kt`.

Сделать (подробно — `.agent/plans/audit/M0-03b-review.md`):
1. Состояние темы хранить в `MainActivity`; прокинуть `theme` и `onThemeChange` через
   `SvetoplanNavHost` в `MoreScreen` — кнопки в «Ещё» реально переключают тему всего приложения.
2. Убрать `fillMaxSize()` внутри `Column` в `MoreScreen` (`StubHeader`, `ThemeSwitcher`) —
   кнопки должны быть видны (прокрутка или `weight`, `fillMaxWidth`).
3. Убрать лишнюю `Surface` в `MainActivity` внутри `SvetoplanTheme`.
4. Поправить неточный комментарий в `SvetoplanNavHost.kt` (про `rememberSaveable`).
5. НЕ создавать и не редактировать файлы в `.agent/plans/audit/` — это файлы планировщика.

Приёмка:
- `:core:test`, `:app:testDebugUnitTest`, `:app:assembleDebug` зелёные.
- Интерфейс «Ещё»: кнопки тем видны и переключают всю тему (проверить на эмуляторе/устройстве,
  иначе явно написать «не проверено на устройстве»).
- На вкладке «Ещё» кнопки доступны сразу без прокрутки вниз по пустому экрану.

---

## M0-03b — Каркас навигации: 5 вкладок

Сначала исправить замечания аудита M0-03a (подробно: `.agent/plans/audit/M0-03a-review.md`):
- [ ] `MainActivity.kt`: убрать лишнюю вторую обёртку `MaterialTheme`/`Surface` внутри
      `SvetoplanTheme` (Surface уже есть в теме).
- [ ] `MainActivity.kt`: тему хранить через `rememberSaveable`, чтобы переживала поворот;
      временный переключатель тем перенести в экран-заглушку «Ещё».
- [ ] `AppPalettesTest.kt`: заменять `(red * 255).toInt()` на `(red * 255).roundToInt()`.

Разрешённые файлы:
- `app/src/main/java/ru/titeha/svetoplan/ui/navigation/` (новый)
- `app/src/main/java/ru/titeha/svetoplan/feature/*/` (новые пакеты-заглушки:
  `now`, `planner`, `ar`, `calc`, `more`)
- `app/src/main/java/ru/titeha/svetoplan/MainActivity.kt`
- `app/src/main/res/values/strings.xml`

Сделать:
1. Нижняя панель 5 вкладок по §2 `05-UI-UX.md`: Сейчас, План, AR (центральная), Расчёт, Ещё.
   Подписки — из `strings.xml` (русские), иконки — Material icons (не emoji).
2. Navigation Compose, каждая вкладка — экран-заглушка с названием.
3. Сохранение выбранной вкладки при повороте (state/savedState).

Приёмка:
- `:app:assembleDebug` OK; переключение вкладок, поворот — вкладка сохраняется.

Коммит: `feat(ui): add bottom navigation with 5 tabs`

---

## M0-04 — README «Как собрать» + NOTICE

Сначала заметка из аудита M0-03c (не блокирует M0-04, но сделай, если затронешь `SvetoplanNavHost`;
иначе перенеси в M1-04a):
- [ ] У `SvetoplanNavHost` убрать дефолты `theme = AppTheme.DARK` и `onThemeChange = {}`:
      тема и колбэк обязаны передаваться явно, чтобы будущий вызов не мог «молча» отключить
      переключатель тем. Приёмка — сборка зелёная после удаления дефолтов.

Разрешённые файлы: `README.md`, `licenses/NOTICE.md` (новый), `ui/navigation/SvetoplanNavHost.kt`
(только удаление дефолтов из заметки выше), `docs/10-TEAM.md` (не трогать).

Сделать:
1. В `README.md` раздел «Как собрать»: требование JDK (21 toolchain; JBR Android Studio подходит),
   `platforms/android-37.1`, команды `./gradlew ...` (список из AGENTS §3), примечание
   «не запускать сборку через Python/батники».
2. `licenses/NOTICE.md`: список текущих зависимостей из `gradle/libs.versions.toml` — имя,
   версия, лицензия, ссылка (Room 2.8.5 Apache 2.0, Compose/Apache 2.0, MapLibre — НЕ подключена
   пока, не вносить; только фактически подключённые).

Приёмка: раздел есть, команды совпадают с AGENTS §3, зависимости только подключённые.

Коммит: `docs(readme): add build instructions and licenses notice`

---

## M0-05 — Instrumentation smoke

Исполнитель: `G:\Models\bartowski\Ornith-1.5-9B\Ornith-1.5-9B-Q8_0.gguf` (routine)
или 35B-A3B Q6_K_L. Ревью: аудит планировщика.

### Окружение

- Windows 11, **PowerShell 5.1**: Gradle — `.\gradlew <задачи>` (не `./gradlew`, не bash).
- Репозиторий: `W:\Projects\Android\Svetoplan`, ветка `master`.
- JDK: `JAVA_HOME` — JBR Android Studio; toolchain 21 — Gradle сам. Не менять.
- Gradle 9.8.1, AGP 9.4.1 (встроенный Kotlin; `org.jetbrains.kotlin.android` не подключать),
  Kotlin 2.5.0, Compose BOM 2026.12.00, JUnit 4.
- Навигация: `MainActivity` → `SvetoplanNavHost`, 5 вкладок из `strings.xml`
  (`nav_now` = «Сейчас» — стартовая). Тема — `SvetoplanTheme`.
- Устройство/эмулятор не требуется: достаточно компиляции androidTest.

Разрешённые файлы: `app/src/androidTest/java/...` (новый), `app/build.gradle.kts` (только при
необходимости — написать в отчёте, что и зачем; иначе не трогать).

Сделать: один smoke-тест: запуск `MainActivity`, проверка что заголовок стартовой вкладки
(«Сейчас», `R.string.nav_now`) отображается. Прогон на эмуляторе сделает владелец.

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :app:assembleDebugAndroidTest` — BUILD SUCCESSFUL.
2. `.\gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` — BUILD SUCCESSFUL, 0 failed.
3. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы; манифест/разрешения не тронуты.
4. Тест проверяет реальное поведение (заголовок вкладки), не `assertTrue(true)`.
5. Один коммит с сообщением ниже; отчёт по §8 `AGENTS.md`; честно указать
   «на устройстве не запускался».

Приёмка: `:app:assembleDebugAndroidTest` OK.

Коммит: `test(app): add instrumentation smoke test`

---

## M0-05-fix — Smoke через Compose UI Test (DL-21) + косметика тестов

Подробно: `.agent/plans/audit/M0-05-review.md` (REQUEST CHANGES) и
`.agent/plans/audit/M0-05-depcheck.md` (проверка зависимостей). Исполнитель:
Ornith-1.5-35B-A3B Q6_K_L (или 9B), контекст 128k. Без нового объёма.

### Окружение

- Windows 11, **PowerShell 5.1**: Gradle — `.\gradlew <задачи>` (не bash). При «синтаксической
  ошибке в валидном коде» — `.\gradlew --stop`, код не чинить.
- Репозиторий: `W:\Projects\Android\Svetoplan`, ветка `master`. JDK — JBR, toolchain 21 сам.
- Gradle 9.8.1, AGP 9.4.1 (встроенный Kotlin), Kotlin 2.5.0, Compose BOM 2026.12.00, JUnit 4.
- **Владелец разрешил (DL-21)** добавить ровно две тестовые зависимости Compose (BOM-версии):
  `androidx.compose.ui:ui-test-junit4` (androidTestImplementation) и
  `androidx.compose.ui:ui-test-manifest` (debugImplementation). Проверены SHA-1/состав/лицензии.
  Другие зависимости добавлять запрещено; версии в каталоге для этих двух НЕ указывать
  (управляются BOM).
- **Файлы планировщика (`.agent/plans/**`) НЕ редактировать.** Один коммит.
- Устройство может быть отключено: живой прогон — если доступно, иначе честно
  «не проверено на устройстве».

### Разрешённые файлы

- `gradle/libs.versions.toml` (только 2 новые записи библиотек без version)
- `app/build.gradle.kts` (только androidTestImplementation platform(bom) + ui-test-junit4,
  debugImplementation ui-test-manifest)
- `app/src/androidTest/java/ru/titeha/svetoplan/MainActivitySmokeTest.kt`
- `core/src/test/kotlin/ru/titeha/svetoplan/core/astro/PolarEventsTest.kt` (косметика)
- `licenses/NOTICE.md` (добавить 2 тестовые зависимости: имя, версия 1.13.1/BOM, Apache 2.0, ссылка)

### Сделать

1. Подключить зависимости (см. выше). Espresso-зависимости не удалять.
2. Переписать smoke: `createAndroidComposeRule<MainActivity>()`,
   `composeTestRule.onNodeWithText(activity.getString(R.string.nav_now)).assertIsDisplayed()`
   (строку брать из ресурсов, не литералом). KDoc исправить: убрать неверное обоснование
   про «Espresso видит accessibility-semantics».
3. Косметика `PolarEventsTest` (аудит M1-03): переписать искажённые комментарии по-русски
   («appearse места» → «поясе места», «транжет Солница испускается» → «верхний транзит
   Солнца наступает», «под горизом» → «под горизонтом», «Часовые пояс» → «Часовой пояс»,
   «должен be non-null» → «должен быть не null»); `actual!!` → `requireNotNull`;
   самодельный `abs(Long)` → `kotlin.math.abs`.
4. `licenses/NOTICE.md`: добавить ui-test-junit4 и ui-test-manifest (тестовые, Apache 2.0).

### Критерии самопроверки (выполнить ДО отчёта, вывод приложить)

1. `.\gradlew :app:assembleDebugAndroidTest` — BUILD SUCCESSFUL.
2. `.\gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` — BUILD SUCCESSFUL,
   0 failed; в отчёте — фактическое число тестов core и app отдельно.
3. `.\gradlew :app:assembleRelease` — BUILD SUCCESSFUL (test-manifest не попадает в release;
   debugImplementation).
4. Если устройство подключено (`adb devices`): `.\gradlew :app:connectedDebugAndroidTest` —
  BUILD SUCCESSFUL; иначе в отчёте «не проверено на устройстве: устройство недоступно».
5. `!!` в нашем коде нет:
   `Get-ChildItem core\src\main\kotlin\ru,core\src\test -Recurse -Filter *.kt | Select-String -Pattern '!!'`
   — пусто (вендоренный almanac не проверяем и не трогаем).
6. `git --no-pager diff --stat HEAD~1` — только разрешённые файлы; `.agent/plans/**` не тронуты;
   в каталоге у новых записей нет version.
7. Один коммит; отчёт по §8 `AGENTS.md`; дата — фактическая.

Коммит: `test(app): use compose ui test for instrumentation smoke (DL-21)`

---

## M0-07a-fix — Вернуть submodule almanac на v0.16.0

Подробно: `.agent/plans/audit/M0-07a-review.md` (REQUEST CHANGES).

Сделать:
1. В `vendor/almanac` отменить локальный коммит `5231d30` («chore: add COMMIT marker»),
   поставить `HEAD` на `5ad5f770f23d5f4443fea8e063566976c1f585fd` (тег v0.16.0).
   Проверить: `git -C vendor/almanac log -1` → `Prepare Almanac 0.16.0 (#130)`,
   `git -C vendor/almanac status` чист.
2. Файл `COMMIT` с версией/SHA/URL/лицензией положить **в родительский репозиторий** по пути
   `vendor/almanac-commit.txt` (путь `vendor/almanac/COMMIT` занят submodule и не может быть
   tracked-файлом родителя). Содержимое: `almanac v0.16.0`, SHA
   `5ad5f770f23d5f4443fea8e063566976c1f585fd`, `https://github.com/openwatersio/almanac`, MIT.
3. В родителе `git add vendor/almanac vendor/almanac-commit.txt`, коммит
   `fix(vendor): pin almanac submodule to v0.16.0 SHA`.
   Проверка: `git submodule status` показывает `5ad5f77` без `+`/`-`; исходники almanac не изменены.

---

## M0-07a — vendor/almanac: исходники

Цель: положить исходники almanac в `vendor/almanac` (это экспериментальная база для EXP-02).
Без подключения к сборке — это следующий шаг.

Разрешённые файлы: `vendor/almanac/**` (новое), `docs/experiments/EXP-02.md` (черновик).

Сделать:
1. Склонировать `https://github.com/openwatersio/almanac` (тег v0.16.0,
   commit `5ad5f770f23d5f4443fea8e063566976c1f585fd`) в `vendor/almanac`
   (git submodule ИЛИ копия исходников — submodule предпочтительнее; выбор описать в отчёте).
2. Сохранить: `LICENSE`, `NOTICE` (если есть), `typescript/package.json`,
   файл `vendor/almanac/COMMIT` с SHA и версией.
3. НЕ подключать в `settings.gradle.kts` (это M0-07b).
4. Черновик `docs/experiments/EXP-02.md`: цель, шаги, пустые поля результатов.

Приёмка: файлы на месте, SHA совпадает, `.gitignore` не исключает `vendor/`.

Коммит: `chore(vendor): add almanac v0.16.0 sources (EXP-02 prep)`

---

## M0-07b — Подключение almanac к :core + smoke

Эскалация: если сборка не проходит после двух осмысленных попыток и причина неясна —
остановиться, отчитать в отчёте (что пробовал, вывод ошибки); задачу передают Ornith-1.5-122B.
Не переходить к «третьему варианту» подключения и не править исходники almanac.

Разрешённые файлы:
- `settings.gradle.kts` (только подключение includeBuild)
- `core/build.gradle.kts` (только зависимость)
- `core/src/main/kotlin/ru/titeha/svetoplan/core/astro/**` (новое)
- `core/src/test/kotlin/...` (новое)
- `docs/experiments/EXP-02.md`

Сделать:
1. `includeBuild("vendor/almanac/kotlin")` в `settings.gradle.kts` (путь проверить по факту
   структуры репозитория; если сборка падает — попробовать вариант «копия исходников в :core»
   из `02-TECH-SPEC.md` §4.1; оба варианта — только эти два, третий запрещён).
2. Обёртка `AlmanacEphemeris` — только минимальный smoke: `sunAltAz(instant, observer)` для
   Москвы 2026-06-21 12:00 UTC; API — по `docs/02-TECH-SPEC.md` §4.2.
3. Unit-тест: значение азимута/высоты в разумных пределах (например, высота 50–60°, азимут
   140–200°; точные эталоны — M1, здесь только «не NaN, не 0, диапазон»).

Приёмка:
- `./gradlew :core:test :app:testDebugUnitTest` зелёные.
- В `:core` нет `android.*` импортов и сети; almanac вызывается только из `core/astro`.

Коммит: `feat(astro): wire almanac into :core with smoke test (EXP-02)`

---

## M0-07c — Отчёт EXP-02

Заметка по аудиту M0-07b (DL-20): обёртка `AlmanacEphemeris` должна перехватывать
`AlmanacOutOfRangeException` и превращать его в состояние/пустой результат, а не отдавать в UI.
Если правишь `AlmanacEphemeris.kt` — добавь это и тест на границах (`2099-12-31` и `2100-12-31`
считаются; `2101-01-01` — вне диапазона / без исключения наружу). Иначе перенеси в M1-02b.

Разрешённые файлы: `docs/experiments/EXP-02.md`, `docs/DECISIONS.md` (строка EXP-02).

Сделать: заполнить отчёт по фактам M0-07a/b: как подключено (submodule/копия), версия и SHA,
результаты сборки, размер jar/aar, замечания по Kotlin metadata, известные ограничения
(Android runtime — проверка в M1 на устройствах; зафиксировать «не проверено на устройстве»).
В `DECISIONS.md` отметить статус EXP-02 (код-часть пройдена / замечания).

Приёмка: отчёт заполнен фактами, без выдуманных замеров.

Коммит: `docs(exp): record EXP-02 almanac integration results`

---

## M0-06a-fix — Исправить remap азимута для ландшафта (аудит M0-06a)

Подробно: `.agent/plans/audit/M0-06a-review.md` (REQUEST CHANGES). Разрешённые файлы:
`platform/sensors/OrientationProvider.kt`, `feature/ar/ArScreen.kt`, `feature/ar/BearingMath.kt`,
`strings.xml` (только опечатки).

Сделать (выбрать один путь, указать в отчёте):
- **Путь A (полный):** для азимута компаса `ROTATION_0` — без remap; `ROTATION_90` —
  `(AXIS_Y, AXIS_MINUS_X)` (пример из документации Android); `ROTATION_180`/`ROTATION_270` —
  вывести (инверсия осей / обратная пара) и записать выбранные пары в комментарий с пометкой
  «проверено на устройстве в EXP-05». При отсутствии `sensorManager/display` —
  `available = false`.
- **Путь B (упрощённый):** убрать remap в прототипе, зафиксировать «ландшафт — в M5 после ADR
  координатных систем §9.1», снять из приёмки M0-06a; при отсутствии сервисов — `available=false`.
- Мелочи: комментарий в `onAccuracyChanged` («калибровка», не «точность»), опечатка «Приsnap»,
  двойной пробел в строке, в EXP-05 (M0-06b) пометка «прототип — магнитный азимут, склонение в M5».

Приёмка: `:core:test`, `:app:testDebugUnitTest`, `:app:assembleDebug` зелёные; в отчёте —
какой путь выбран, какие пары осей и почему; «проверено на устройстве» — после вечернего прогона.

Коммит: `fix(ar): correct display-rotation remap for compass azimuth`

---

## M0-06a — OrientationProvider + AR-прототип

Исполнитель: Ornith-1.5-122B (MXFP4); если слишком медленно/затыкается — fallback Ornith-1.5-35B-A3B
(зафиксировать в отчёте, какая модель делала).

Разрешённые файлы:
- `app/src/main/java/ru/titeha/svetoplan/platform/sensors/**` (новое)
- `app/src/main/java/ru/titeha/svetoplan/feature/ar/**`
- `app/src/main/res/values/strings.xml`
- `app/src/main/AndroidManifest.xml` (НЕ добавлять разрешений; камера — шаг M5, тут только датчики)

Сделать:
1. `OrientationProvider`: `TYPE_ROTATION_VECTOR`, `getRotationMatrixFromVector`,
   `remapCoordinateSystem` под `Display.getRotation()`, магнитное склонение
   `GeomagneticField(...).declination` (знак проверить тестом/комментарием), экспоненциальное
   сглаживание α=0.15, `onAccuracyChanged` → состояние точности (высокий/средний/низкий).
2. Экран AR-прототипа (вкладка AR): без камеры (заглушка-фон), рисовать: горизонт, метки N/E/S/W,
   текущий азимут цифрами. Работает поворот портрет/ландшафт.
3. Если датчиков нет (Redmi Note 12C может быть без гироскопа) — понятное состояние
   «AR недоступен», без краша.

Приёмка:
- `:app:assembleDebug` OK; на устройстве с датчиками азимут меняется при повороте телефона;
  подписи N/E/S/W соответствуют направлению (грубая проверка).
- Нет новых разрешений в манифесте.

Коммит: `feat(ar): add orientation provider and AR prototype screen (EXP-05 prep)`

---

## M0-06b — EXP-05: шаблон отчёта (прогон — владелец)

Исполнитель: Ornith-1.5-9B (или 35B) — задача простая, документ. Прогон на телефонах — владелец.

Разрешённые файлы: `docs/experiments/EXP-05.md` (новый).

Сделать: шаблон отчёта: цель (ошибки азимута/высоты по наземным ориентирам, дрожание, задержка),
таблицы для 2–3 устройств (Redmi Note 10 Pro / 12C / 13: модель, ОС, есть ли гироскоп/магнитометр),
шаги прогона (навести на известный ориентир, снять показание, повторить 5 раз), пустые поля
для замеров. Отправить владельцу чек-лист прогона.

Приёмка: шаблон есть, методика понятна без дополнительных пояснений.

Коммит: `docs(exp): add EXP-05 AR field test template`
