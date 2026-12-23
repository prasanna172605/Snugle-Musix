import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.android.kotlin.multiplatform.library)
  alias(libs.plugins.kotlin.serialization)
}

kotlin {
  jvmToolchain(21)

  androidLibrary {
    namespace = "com.music.lrclib"
    compileSdk = 37
    minSdk = 26
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  jvm()

  sourceSets {
    val commonMain by getting {
      kotlin.srcDir("src/main/kotlin")
      dependencies {
        implementation(libs.ktor.client.core)
        implementation(libs.ktor.client.okhttp)
        implementation(libs.ktor.client.cio)
        implementation(libs.ktor.client.content.negotiation)
        implementation(libs.ktor.serialization.json)
        implementation(libs.ktor.client.encoding)
        implementation(project(":metadata"))
      }
    }
    val jvmTest by getting {
      dependencies { implementation(libs.junit) }
    }
  }
}
