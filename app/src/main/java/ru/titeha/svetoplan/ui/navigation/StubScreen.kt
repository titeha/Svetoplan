package ru.titeha.svetoplan.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.titeha.svetoplan.R

/**
 * Заготовка экрана: заголовок + сообщение «в разработке» (M0-03b).
 * Используется всеми вкладками до подключения реального контента.
 *
 * Поверхностный фон здесь намеренно дублирует фон темы: каждый экран-заготовка
 * самодостаточен и корректно смотрится даже без внешнего `Surface` из навигации.
 */
@Composable
fun StubScreen(title: String, modifier: Modifier = Modifier) {
  Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(
      modifier = Modifier.fillMaxSize().padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = title,
          style = MaterialTheme.typography.headlineMedium,
        )
        Text(
          text = stringResource(R.string.coming_soon),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 8.dp),
        )
      }
    }
  }
}
