# Проверка зависимостей Compose UI Test (условие владельца для DL-21)

Дата: 30.12.2026 · проверял: планировщик · метод: происхождение + целостность + состав.

## Артефакты

| Артефакт | Версия | SHA-1 (опубликован = скачан = кэш) |
|---|---|---|
| `androidx.compose.ui:ui-test-junit4-android` (aar) | 1.13.1 | `be1121560a8628b5bfacce26e1de5db5f8d71e10` ✓ |
| `androidx.compose.ui:ui-test-manifest` (aar) | 1.13.1 | `d736e422261bf362267180141fffee65f86392ad` ✓ |
| `androidx.compose.ui:ui-test-android` (aar, транзитивный) | 1.13.1 | `71e151e64ba8e111c122abc9bc7739aef835c52b` ✓ |

- Источник: `https://dl.google.com/android/maven2/...` (HTTPS, Google Maven — тот же
  репозиторий, что для всех остальных AndroidX проекта; `settings.gradle.kts`: google()
  с includeGroupByRegex androidx.*).
- SHA-1 скачанных файлов совпадают с опубликованными `.sha1` и с копиями в Gradle-кэше.
- Версии соответствуют BOM 2026.12.00 (проверено по pom BOM в кэше).

## Состав

- `ui-test-junit4-android-1.13.1.aar`: R.txt, AndroidManifest.xml, classes.jar, LICENSE.txt,
  aar-metadata. classes.jar: **23 класса**, все в `androidx/compose/ui/test/junit4(/v2)`;
  нужный API `createAndroidComposeRule` присутствует. Нативных библиотек (.so), исполняемых
  файлов, ресурсов-скриптов нет. Манифест: только `uses-sdk minSdk 24`, разрешений нет.
- `ui-test-manifest-1.13.1.aar`: classes.jar **пуст** (только version-файл); lint.jar —
  2 класса lint-детектора (`GradleDebugConfigurationDetector` — предупреждает, если
  test-manifest попал в release) + IssueRegistry; манифест объявляет
  `androidx.activity.ComponentActivity` (exported, тестовая) — подключается только как
  `debugImplementation`, в release не попадает. Разрешений нет. Apache 2.0 (header AOSP).
- Лицензии: Apache 2.0 (POM + LICENSE.txt в обоих артефактах).
- Транзитивные зависимости junit4 (по POM): androidx.compose.ui:ui-test-android,
  androidx.activity, androidx.test:monitor/core, espresso-core (уже есть), ext.junit (уже есть),
  kotlin-stdlib, kotlinx-coroutines-core/test (test scope), junit — та же цепочка доверия,
  что и у существующих зависимостей проекта.

## Ограничение проверки

Проверены происхождение (официальный Google Maven), целостность (SHA-1) и состав
(пакеты/манифесты/отсутствие нативного кода и разрешений). Полный аудит байткода всех
классов не выполнялся; уровень доверия — тот же, что к уже используемым Compose/AndroidX.

## Вердикт

Зависимости признаны безопасными для использования в тестах; условие владельца для DL-21
выполнено. Карточка M0-05-fix выдана.
