package ru.titeha.svetoplan.feature.ar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.titeha.svetoplan.R
import ru.titeha.svetoplan.ui.navigation.StubScreen

/**
 * Экран-заготовка центральной вкладки «AR» (M0-03b).
 * Визир с оверлеем — по `05-UI-UX.md` §4.5 и M0-06a (EXP-05).
 */
@Composable
fun ArScreen(modifier: Modifier = Modifier) {
  StubScreen(
    title = stringResource(R.string.title_ar),
    modifier = modifier,
  )
}
