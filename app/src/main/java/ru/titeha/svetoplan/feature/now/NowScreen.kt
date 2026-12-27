package ru.titeha.svetoplan.feature.now

import androidx.compose.foundation.layout.Box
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
import ru.titeha.svetoplan.ui.navigation.StubScreen

/**
 * Экран-заготовка вкладки «Сейчас» (M0-03b).
 * Полное содержимое — по `05-UI-UX.md` §4.2 (M1+).
 */
@Composable
fun NowScreen() {
  StubScreen(
    title = stringResource(R.string.title_now),
    modifier = Modifier.fillMaxSize(),
  )
}
