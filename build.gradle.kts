// Top-level build file. AGP 9 includes Kotlin support: org.jetbrains.kotlin.android is NOT applied.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.jvm) apply false
  alias(libs.plugins.compose.compiler) apply false
  alias(libs.plugins.ksp) apply false
}
