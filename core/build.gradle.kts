plugins {
  alias(libs.plugins.kotlin.jvm)
}

// В ядре запрещены android.* импорты и сеть (AGENTS.md §5, 02-TECH-SPEC.md §1).
// targetSdk/JVM 21: toolchain выравнивает Java и Kotlin (JDK 21 подтягивается Gradle).
kotlin {
  jvmToolchain(21)
}

dependencies {
  testImplementation(libs.junit)
}
