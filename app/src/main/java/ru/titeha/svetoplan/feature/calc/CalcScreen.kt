package ru.titeha.svetoplan.feature.calc

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.titeha.svetoplan.R
import ru.titeha.svetoplan.ui.navigation.StubScreen

/**
 * Экран-заготовка вкладки «Расчёт» (M0-03b).
 * Калькуляторы — по `05-UI-UX.md` §4.6 (M3+).
 */
@Composable
fun CalcScreen(modifier: Modifier = Modifier) {
  StubScreen(
    title = stringResource(R.string.title_calc),
    modifier = modifier,
  )
}
