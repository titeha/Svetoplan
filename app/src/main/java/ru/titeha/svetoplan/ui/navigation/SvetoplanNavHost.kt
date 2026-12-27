package ru.titeha.svetoplan.ui.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.titeha.svetoplan.R
import ru.titeha.svetoplan.feature.ar.ArScreen
import ru.titeha.svetoplan.feature.calc.CalcScreen
import ru.titeha.svetoplan.feature.more.MoreScreen
import ru.titeha.svetoplan.feature.now.NowScreen
import ru.titeha.svetoplan.feature.planner.PlannerScreen
import ru.titeha.svetoplan.ui.theme.AppTheme

/**
 * Навигация: нижняя панель из 5 вкладок + NavHost (M0-03b, 05-UI-UX.md §2).
 *
 * Каждая вкладка — экран-заглушка. Выбор вкладки и стек назад сохраняются при повороте:
 * это делает `rememberNavController()` (nav controller держит back stack в savedState),
 * поэтому после поворота восстанавливается та же вкладка.
 *
 * Тема передаётся сверху из `MainActivity`: переключатель в «Ещё» меняет тему всего
 * приложения (M0-03c п.1), а не свой локальный вариант состояния.
 */
@Composable
fun SvetoplanNavHost(
  navController: NavHostController = rememberNavController(),
  theme: AppTheme = AppTheme.DARK,
  onThemeChange: (AppTheme) -> Unit = {},
) {
  val currentEntry by navController.currentBackStackEntryAsState()
  val currentRoute = currentEntry?.destination?.route

  Scaffold(
    bottomBar = {
      BottomNav(
        currentRoute = currentRoute,
        onTabSelected = { route ->
          navController.navigate(route) {
            // Новая вкладка: не дублируем её в стеке, возвращаемся на первую.
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
          }
        },
      )
    },
  ) { innerPadding ->
    NavHost(
      navController = navController,
      startDestination = NavRoute.NOW.route,
      modifier = Modifier.padding(innerPadding),
    ) {
      composable(NavRoute.NOW.route) { NowScreen() }
      composable(NavRoute.PLANNER.route) { PlannerScreen() }
      composable(NavRoute.AR.route) { ArScreen() }
      composable(NavRoute.CALC.route) { CalcScreen() }
      composable(NavRoute.MORE.route) { MoreScreen(current = theme, onThemeChange = onThemeChange) }
    }
  }
}

/** Описание одной вкладки нижней панели. */
data class NavTab(
  val route: String,
  val labelRes: Int,
  val icon: Painter,
)

/** Пять вкладок: Сейчас, План, AR (центральная), Расчёт, Ещё. Иконки — Material Design (векторные drawables). */
@Composable
private fun bottomNavTabs(): List<NavTab> = listOf(
  NavTab(NavRoute.NOW.route, R.string.nav_now, painterResource(R.drawable.ic_nav_now)),
  NavTab(NavRoute.PLANNER.route, R.string.nav_planner, painterResource(R.drawable.ic_nav_planner)),
  NavTab(NavRoute.AR.route, R.string.nav_ar, painterResource(R.drawable.ic_nav_ar)),
  NavTab(NavRoute.CALC.route, R.string.nav_calc, painterResource(R.drawable.ic_nav_calc)),
  NavTab(NavRoute.MORE.route, R.string.nav_more, painterResource(R.drawable.ic_nav_more)),
)

@Composable
private fun BottomNav(currentRoute: String?, onTabSelected: (String) -> Unit) {
  NavigationBar {
    for (tab in bottomNavTabs()) {
      NavigationBarItem(
        selected = currentRoute == tab.route,
        onClick = { onTabSelected(tab.route) },
        icon = { Icon(painter = tab.icon, contentDescription = null) },
        label = { Text(stringResource(tab.labelRes)) },
      )
    }
  }
}

/** Маршруты вкладок. */
internal enum class NavRoute(val route: String) {
  NOW("now"),
  PLANNER("planner"),
  AR("ar"),
  CALC("calc"),
  MORE("more"),
}
