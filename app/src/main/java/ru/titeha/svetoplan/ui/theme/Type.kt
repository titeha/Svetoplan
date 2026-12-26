package ru.titeha.svetoplan.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Типографика по 05-UI-UX.md §3.4.
 * Переопределены только нужные компоненты; остальные — дефолтные из Material 3.
 */
val SvetoplanTypography = Typography(
  // Заголовок экрана: 24 sp, medium.
  headlineMedium = TextStyle(
    fontSize = 24.sp,
    fontWeight = FontWeight.Medium,
  ),
  // Заголовок карточки: 14 sp, medium, letterSpacing 0.5.
  // Uppercase применяется в вызове Text (textTransform недоступен в TextStyle здесь).
  titleSmall = TextStyle(
    fontSize = 14.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.5.sp,
  ),
  // Обычный текст: 16 sp; подпись: 13 sp.
  bodyMedium = TextStyle(fontSize = 16.sp),
  bodySmall = TextStyle(fontSize = 13.sp),
  // Кнопка: 16 sp.
  labelLarge = TextStyle(fontSize = 16.sp),
)

/**
 * Главное число: 36 sp (в диапазоне 32–40), medium, tabular figures
 * (`featureSettings = "tn01"`), чтобы цифры стояли столбиком.
 */
val LargeNumberTextStyle = TextStyle(
  fontSize = 36.sp,
  fontWeight = FontWeight.Medium,
  fontFeatureSettings = "tn01",
)
