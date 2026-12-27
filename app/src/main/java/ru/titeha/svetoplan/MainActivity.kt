package ru.titeha.svetoplan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ru.titeha.svetoplan.ui.navigation.SvetoplanNavHost
import ru.titeha.svetoplan.ui.theme.AppTheme
import ru.titeha.svetoplan.ui.theme.SvetoplanTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent {
      // Тема переживает поворот (M0-03a п.2): rememberSaveable. Состояние поднято сюда,
      // чтобы переключатель в «Ещё» менял тему всего приложения (M0-03c п.1).
      var theme by rememberSaveable { mutableStateOf(AppTheme.DARK) }
      SvetoplanTheme(theme = theme) {
        // Тема уже даёт Surface (SvetoplanTheme) — вторая Surface здесь лишняя (M0-03c п.3).
        SvetoplanNavHost(theme = theme, onThemeChange = { theme = it })
      }
    }
  }
}
