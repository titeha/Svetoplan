package ru.titeha.svetoplan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

/**
 * Instrumentation smoke-тест (M0-05-fix, DL-21).
 *
 * Проверяет базовую целостность приложения: MainActivity запускается, а метка
 * нижней вкладки стартовой вкладки «Сейчас» (R.string.nav_now) видна сразу после
 * старта. Проверку выполняем Compose UI Test (`onNodeWithText` + `assertIsDisplayed`),
 * потому что Compose рисует содержимое в одном `AndroidComposeView` и не создаёт
 * отдельных `View`/`TextView` — на них не сработает Espresso ViewMatchers.
 *
 * Запуск на эмуляторе/устройстве — задача владельца.
 */
class MainActivitySmokeTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun smoke_startTabLabelIsDisplayed() {
    // Метка стартовой вкладки «Сейчас» должна быть отображена сразу после запуска.
    val label = composeTestRule.activity.getString(R.string.nav_now)
    composeTestRule.onNodeWithText(label).assertIsDisplayed()
  }
}
