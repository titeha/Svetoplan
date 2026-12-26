# EXP-01 — связка Kotlin / AGP / Gradle / Compose / KSP / Room

Дата: 26.12.2026. Окружение: Windows 11, `JAVA_HOME=C:\Program Files\Android\Android Studio\jbr`
(**JBR 25.0.4.1**, не 21), `ANDROID_HOME=C:\Android\Sdk`, Gradle 9.8.1 (wrapper), AGP 9.4.1.
Доступность Google Maven / Maven Central / services.gradle.org из РФ: подтверждена.

## Итог: ПРОЙДЕН с тремя уточнениями спеки

| Компонент | Спека v0.4 | Факт | Результат |
|---|---|---|---|
| Kotlin (KGP) | 2.5.0 | 2.5.0 (через `org.jetbrains.kotlin.plugin.compose` 2.5.0; встроенный Kotlin AGP 9 сам по умолчанию 2.2.10) | OK |
| AGP | 9.4.1 | 9.4.1 | OK |
| Gradle | 9.8.1 | 9.8.1 (wrapper) | OK |
| Compose BOM | 2026.12.00 | 2026.12.00 (material3 1.5.0, ui 1.13.1) | OK, требует compileSdk ≥ 37.1 |
| Navigation Compose | 2.10.2 | 2.10.2 | OK, требует compileSdk ≥ 37 |
| Activity Compose | 1.13.1 | 1.13.1 | OK |
| Lifecycle | 2.11.1 | 2.11.1 | OK, требует compileSdk ≥ 37 |
| KSP | 2.3.16 | 2.3.16 | OK |
| DataStore | 1.3.0 | 1.3.0 | OK |
| Room | **3.0.3 (`androidx.room3`)** | **не существует (404)**; принят `androidx.room` **2.8.5** (решение владельца) | ИСПРАВЛЕНО |
| CameraX / MapLibre / GeographicLib | 1.7.0 / 13.8.1 / 2.1 | версии существуют в репозиториях | OK (проверка координат) |
| JDK | 21 | JBR 25 для запуска Gradle; `jvmToolchain(21)` для `:core` (JDK 21 подтянут Gradle в `~/.gradle/jdks`) | OK |
| compileSdk | 36 | **37 + `compileSdkMinor = 1`**; targetSdk 36, minSdk 26 без изменений | ИСПРАВЛЕНО |

## Что найдено и как решено

1. **Room 3.0.3 не существует.** Группа `androidx.room3` в Google Maven возвращает 404, в `androidx.room`
   последняя стабильная — 2.8.5. Координата пришла из ИИ-обзора v0.4 (DeepSeek/ChatGPT), не проверена.
   Владелец 26.12.2026 выбрал `androidx.room` 2.8.5; Room/KSP подключены и собираются.
2. **Compose BOM 2026.12.00 (material3 1.5.0, ui/foundation/animation 1.13.1), Navigation 2.10.2,
   Lifecycle 2.11.1, core-ktx 1.20.0 требуют compileSdk ≥ 37.1** (14 ошибок `checkDebugAarMetadata`
   при compileSdk 36, затем 4 ошибки при 37.0). Установлен SDK `platforms/android-37.1` через
   `android.exe sdk install`, в `app/build.gradle.kts` задано `compileSdk = 37`, `compileSdkMinor = 1`.
   `targetSdk` остался 36 по спеке.
3. **Конфликт JVM target при JBR 25:** `compileJava` (25) vs `compileKotlin` (21) в `:core`.
   Решено `kotlin { jvmToolchain(21) }` — Gradle использует JDK 21 из `~/.gradle/jdks`.
4. **AGP 9 встроенный Kotlin:** `org.jetbrains.kotlin.android` не подключается (по спеке); чтобы
   зафиксировать KGP 2.5.0 (а не дефолт AGP 9.4.1 = 2.2.10), подключён
   `org.jetbrains.kotlin.plugin.compose` версии 2.5.0 в корневом `plugins`.

## Команды и результаты

- `./gradlew :core:test :app:testDebugUnitTest` — BUILD SUCCESSFUL (2 теста в `:core`, 1 в `:app`).
- `./gradlew :app:assembleDebug` — BUILD SUCCESSFUL, `app-debug.apk` = 13,75 МБ.
- `./gradlew :app:assembleRelease` — BUILD SUCCESSFUL (R8, без подписи — по спеке §17).
- `./gradlew :app:lintRelease` — BUILD SUCCESSFUL.
- `./gradlew --version` — Gradle 9.8.1, Launcher JVM 25.0.4.1 (JBR).

## Контроль `:core`

`:core` — Kotlin/JVM без Android SDK и без сети; на этом этапе содержит `GeoPoint` и JUnit-тест.
Проверка запрета `android.*`: модуль не имеет зависимости от Android Gradle plugin, компиляция
импорта `android.*` в `:core` невозможна на уровне classpath.
