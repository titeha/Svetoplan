package ru.titeha.svetoplan.feature.planner

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.titeha.svetoplan.R
import ru.titeha.svetoplan.ui.navigation.StubScreen

/**
 * Экран-заготовка вкладки «План» (M0-03b).
 * Полное содержимое — по `05-UI-UX.md` §4.3 (M2+).
 */
@Composable
fun PlannerScreen(modifier: Modifier = Modifier) {
  StubScreen(
    title = stringResource(R.string.title_planner),
    modifier = modifier,
  )
}
