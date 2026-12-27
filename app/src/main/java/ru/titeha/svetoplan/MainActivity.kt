package ru.titeha.svetoplan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ru.titeha.svetoplan.ui.navigation.SvetoplanNavHost
import ru.titeha.svetoplan.ui.theme.AppTheme
import ru.titeha.svetoplan.ui.theme.SvetoplanTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent {
      // Тема переживает поворот (замечание аудита M0-03a п.2): rememberSaveable, а не remember.
      var theme by rememberSaveable { mutableStateOf(AppTheme.DARK) }
      SvetoplanTheme(theme = theme) {
        // Фон и цвет текста даёт сама тема (SvetoplanTheme); вторая Surface здесь — только
        // «холст» на всю высоту, как и раньше. Лишней обёртки MaterialTheme не добавляем.
        Surface(modifier = Modifier.fillMaxSize()) {
          SvetoplanNavHost()
        }
      }
    }
  }
}
