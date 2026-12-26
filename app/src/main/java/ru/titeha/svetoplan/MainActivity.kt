package ru.titeha.svetoplan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.titeha.svetoplan.ui.theme.AppTheme
import ru.titeha.svetoplan.ui.theme.LargeNumberTextStyle
import ru.titeha.svetoplan.ui.theme.SvetoplanTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent {
      var theme by remember { mutableStateOf(AppTheme.DARK) }
      SvetoplanTheme(theme = theme) {
        ThemeDemoScreen(current = theme, onThemeChange = { theme = it })
      }
    }
  }
}

/**
 * Временный экран-заготовка для переключателя тем (M0-03a).
 * Удалить в M7 после подключения сохранения темы в DataStore.
 */
@Composable
private fun ThemeDemoScreen(current: AppTheme, onThemeChange: (AppTheme) -> Unit) {
  MaterialTheme {
    Surface(modifier = Modifier.fillMaxSize()) {
      Box(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = stringResource(R.string.theme_current, stringResource(themeNameRes(current))),
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = stringResource(R.string.app_name),
            style = LargeNumberTextStyle,
          )
          Button(onClick = { onThemeChange(AppTheme.DARK) }) {
            Text(stringResource(R.string.theme_dark))
          }
          Button(onClick = { onThemeChange(AppTheme.LIGHT) }) {
            Text(stringResource(R.string.theme_light))
          }
          Button(onClick = { onThemeChange(AppTheme.RED_NIGHT) }) {
            Text(stringResource(R.string.theme_red))
          }
        }
      }
    }
  }
}

/** Ресурс подписи режима по её типу (используется и в кнопке, и в заголовке). */
private fun themeNameRes(current: AppTheme): Int = when (current) {
  AppTheme.DARK -> R.string.theme_dark
  AppTheme.LIGHT -> R.string.theme_light
  AppTheme.RED_NIGHT -> R.string.theme_red
}
