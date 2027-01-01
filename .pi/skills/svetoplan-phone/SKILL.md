---
name: svetoplan-phone
description: Подключение к телефону владельца по adb для проекта Svetoplan — проверка устройства, сборка/установка debug APK, чтение UI-иерархии, тапы/свайпы/скриншоты, файлы приложения и logcat. Использовать при любой проверке Svetoplan на устройстве (дым-тесты UI, AR, проверка экранов, скриншоты).
---

# Svetoplan: проверка на телефоне (adb)

Всё машинно-специфичное собрано здесь, чтобы не искать adb и не тыкаться в порты.

## Окружение (Windows, Git Bash)

- **Расположение:** `<repo>/.pi/skills/svetoplan-phone/`. Скилл проектный: подключается только
  при работе в репозитории Svetoplan. Пути `scripts/...` ниже — от папки скилла, `.agent/...` —
  от корня репозитория.
- **adb:** `C:/Android/Sdk/platform-tools/adb.exe` (полный путь; в PATH его нет).
- **Обязательно** в Git Bash: `export MSYS_NO_PATHCONV=1` — иначе пути вида `/sdcard/...`
  калечатся в `C:/Program Files/Git/sdcard/...`.
- Готовый враппер (сам ставит путь, `MSYS_NO_PATHCONV` и серийник): `bash scripts/phone.sh <команда>`
  рядом с этим файлом. Запускать именно через `bash`: бит исполнения Git на Windows не хранит
  (`core.filemode=false`), после клонирования файл может быть без `+x`.
- **Телефон по умолчанию:** серийник `316c01b4`, Xiaomi M2101K6G (`sweet`), Android 13 (MIUI).
  Для другого телефона: `SERIAL=<serial> bash scripts/phone.sh ...` или `SERIAL=` для режима
  «единственное устройство». Список — `phone.sh devices`.
- **Пакет:** `ru.titeha.svetoplan` (debuggable → `run-as` работает).
- **Команды враппера:** `devices | install [apk] | start | stop | dump [file] | shot <file> |
  prefs [de|ce] | files [path] | logcat | fatal | logcat-pkg | back | tap X Y |
  swipe X1 Y1 X2 Y2 [ms] | shell '<cmd>'`.

## Порядок действий

1. `bash scripts/phone.sh devices` — если список пуст, **остановиться и сообщить**
   («телефон отключён»); не ждать, не поллить, не перебирать порты. Если подключён не `316c01b4`,
   а другой телефон — задать `SERIAL=<serial>`.
2. APK: собрать `./gradlew :app:assembleDebug` из корня репозитория (перед этим —
   `./gradlew :core:test :app:testDebugUnitTest`). Путь:
   `app/build/outputs/apk/debug/app-debug.apk`.
   Gradle может отдать `UP-TO-DATE` по хешам входов — если содержимое совпало с прежней
   сборкой, APK уже актуален, это нормально. Свежесть проверять по содержимому, а не по времени:
   `python -c "import zipfile;z=zipfile.ZipFile('...apk');b=b''.join(z.read(n) for n in z.namelist() if n.endswith('.dex'));print('НУЖНАЯ_СТРОКА'.encode() in b)"`.
3. `bash scripts/phone.sh install` (`adb install -r -t app-debug.apk`) — `-r` сохраняет данные.
4. `bash scripts/phone.sh start` (`am force-stop` + `am start -n` launcher-activity), затем
   пауза 6–10 с. Альтернатива запуска:
   `adb shell monkey -p ru.titeha.svetoplan -c android.intent.category.LAUNCHER 1`.
5. Действия и наблюдение: `dump`, `shot`, `tap`, `swipe`, `back` (см. ниже).

## Чтение UI и управление

- Дамп иерархии: `phone.sh dump .agent/ui.xml` — внутри `uiautomator dump /sdcard/ui.xml` +
  `adb exec-out cat`. MIUI печатает в stderr безобидные ошибки `theme_config` — игнорировать.
  Разбор — `python -c` + `xml.etree.ElementTree`, искать `node` по `text`/`content-desc`.
- Координаты: центр `bounds="[x1,y1][x2,y2]"`. Compose-узлы часто `clickable=false`, но тап по
  координатам срабатывает. Тап: `phone.sh tap 540 1200`, свайп:
  `phone.sh swipe 540 1700 540 700 400`.
- Скриншоты: `phone.sh shot .agent/ui-1.png` → смотреть инструментом `read` (PNG читается).
  **PowerShell 5.1:** не использовать `adb exec-out screencap -p > file.png` (UTF-16 ломает PNG) —
  либо враппер в Git Bash, либо способ из `AGENTS.md` §11 (`screencap` в `/sdcard/shot.png` +
  `adb pull`). Перед чтением проверять сигнатуру PNG `89 50 4E 47`.
- Полезные ориентиры: экран приложения — 5 вкладок нижней навигации; после `start` дать 6–10 с
  на камеру/датчики. Для AR-экрана поворот экрана — `settings put system user_rotation 1` и
  вернуть `0` после проверки (только по задаче).

## Состояние приложения на диске

- Сначала посмотреть, что есть: `phone.sh files` → `run-as ru.titeha.svetoplan ls -la
  /data/data/ru.titeha.svetoplan`; `phone.sh files files/datastore` — DataStore;
  `phone.sh files databases` — Room.
- `phone.sh prefs ce` / `prefs de` — если появились SharedPreferences:
  `/data/data/ru.titeha.svetoplan/shared_prefs` и `/data/user_de/0/ru.titeha.svetoplan/shared_prefs`
  (на ранних milestone их может не быть — это нормально, не считать ошибкой).
- Данные Room/DataStore не удалять и не подменять без прямой задачи.

## Логи

- `adb logcat -c` перед запуском, затем `phone.sh logcat` / `phone.sh fatal`.
- **Ловушка:** grep по `FATAL|AndroidRuntime` ловит служебные строки `monkey`/`uiautomator`
  (uid 2000) — это не падения. Падение искать по пакету: `phone.sh fatal` уже смотрит
  `FATAL EXCEPTION` и строки с `ru.titeha.svetoplan`; для точечного — `phone.sh logcat-pkg`.
- Для падений нативные строки ищите с `logcat-pkg`; не считать `theme_config` ошибкой.

## Безопасность (телефон владельца)

- Не удалять данные, не чистить журнал, не менять настройки без задачи. Настройки/данные
  владельца — неприкосновенны.
- Установка debug-сборки поверх прежней (`install -r`) допустима в рамках задачи; удаление
  приложения (`uninstall`) — нет (снесёт данные).
- После проверки оставлять экран в исходном состоянии; `back` — только чтобы закрыть
  временный экран, не выходить из приложения без нужды.
- Не менять `user_rotation`/язык/другие системные настройки без необходимости; если меняли —
  вернуть.

## Текущие договорённости по проекту

- Сборка/тесты — из корня репозитория: `./gradlew :core:test :app:testDebugUnitTest`,
  `./gradlew :app:assembleDebug`, `./gradlew :app:assembleRelease`, `./gradlew :app:lintRelease`.
  `JAVA_HOME` — JBR Android Studio (JDK 21); `local.properties`/`keystore.properties` в git не
  коммитить.
- В отчётах задач фиксировать, кто проверял: агент через adb или владелец; если владелец —
  отдельно отметить.
- **Факты о среде — из команд, не из памяти:** дату брать из `date +%F`, серийник/модель
  телефона — из `bash scripts/phone.sh devices` (или `adb devices -l`), версию приложения — из
  `adb shell dumpsys package ru.titeha.svetoplan | grep versionName`. В отчёте не писать
  «примерную» дату/модель (были случаи: отчёт от 2026-08-09 на Redmi Note 13 Pro, а фактически
  2027-01-01 и M2101K6G/Redmi Note 10 Pro).
- Инструментальные тесты: `:app:connectedDebugAndroidTest` (нужен подключённый телефон);
  конкретный класс — `-Pandroid.testInstrumentationRunnerArguments.class=...`.
- Не делать `adb kill-server`/`start-server` и не перебирать порты без явной необходимости.
