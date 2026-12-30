package ru.titeha.svetoplan

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumentation smoke-тест (M0-05).
 *
 * Проверяет базовую целостность приложения: MainActivity запускается, а метка
 * нижней вкладки стартовой вкладки «Сейчас» (R.string.nav_now) видна сразу после
 * старта. Compose-текст экспонируется в accessibility-semantics на реальном
 * устройстве, поэтому проверку делаем plain Espresso — без дополнительных
 * зависимостей UI Test (достаточно компиляции androidTest).
 *
 * Запуск на эмуляторе/устройстве — задача владельца.
 */
@LargeTest
@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {

  @get:Rule
  val activityRule = ActivityScenarioRule(MainActivity::class.java)

  @Test
  fun smoke_startTabLabelIsDisplayed() {
    // Метка стартовой вкладки «Сейчас» должна быть отображена сразу после запуска.
    onView(withText(R.string.nav_now)).check(matches(isDisplayed()))
  }
}
