package ru.titeha.svetoplan.feature.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.titeha.svetoplan.R
import ru.titeha.svetoplan.ui.theme.AppTheme
import ru.titeha.svetoplan.ui.theme.LargeNumberTextStyle

/**
 * Экран-заготовка вкладки «Ещё» (M0-03b).
 *
 * Содержимое: заголовок раздела + «в разработке» и временный переключатель тем.
 * Состояние темы и колбэк передачи изменения держит `MainActivity` и прокидывается
 * через `SvetoplanNavHost` — переключатель меняет тему всего приложения (M0-03c п.1),
 * а не свой локальный вариант состояния. Переключатель тем удаляется в M7, когда тема
 * будет сохраняться в DataStore.
 */
@Composable
fun MoreScreen(
  current: AppTheme,
  onThemeChange: (AppTheme) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
  ) {
    StubHeader(title = stringResource(R.string.title_more), modifier = Modifier.fillMaxWidth())
    ThemeSwitcher(current = current, onThemeChange = onThemeChange)
  }
}

/** Верхняя часть заглушки: заголовок + «в разработке». Фон не занимает всё пространство — размеры задаёт родитель. */
@Composable
private fun StubHeader(title: String, modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.fillMaxWidth().padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(text = title, style = MaterialTheme.typography.headlineMedium)
      Text(
        text = stringResource(R.string.coming_soon),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
      )
    }
  }
}

/** Временный переключатель тем (M0-03a → удалить в M7). Меняет тему всего приложения через onThemeChange. */
@Composable
private fun ThemeSwitcher(current: AppTheme, onThemeChange: (AppTheme) -> Unit) {
  Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
    Box(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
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

private fun themeNameRes(current: AppTheme): Int = when (current) {
  AppTheme.DARK -> R.string.theme_dark
  AppTheme.LIGHT -> R.string.theme_light
  AppTheme.RED_NIGHT -> R.string.theme_red
}
