import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.android.kotlin.multiplatform.library)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

kotlin {
  jvmToolchain(21)

  compilerOptions {
    freeCompilerArgs.add("-Xexpect-actual-classes")
  }

  androidLibrary {
    namespace = "snuggle.musix.aberrant.shared"
    compileSdk = 37
    minSdk = 26
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  jvm()

  // Opt-in iOS targets (matching SimpMusic Reference's pattern) so Windows/Linux
  // builds are never blocked by missing macOS/Xcode toolchains.
  if (providers.gradleProperty("enableIos").map(String::toBoolean).getOrElse(false)) {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { iosTarget ->
      iosTarget.binaries.framework {
        baseName = "SnuggleShared"
        isStatic = true
      }
    }
  }

  applyDefaultHierarchyTemplate()

  sourceSets {
    val commonMain by getting {
      dependencies {
        implementation(compose.runtime)
        implementation(compose.foundation)
        implementation(compose.material3)
        implementation(compose.ui)
        implementation(compose.animation)
        implementation(compose.materialIconsExtended)
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:${libs.versions.coroutinesGuava.get()}")
        implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
      }
    }

    val androidMain by getting {
      dependencies {
        implementation(libs.coil)
        implementation(libs.coil.network.okhttp)
        implementation(project(":innertube"))
        implementation(project(":lrclib"))
        implementation(project(":kugou"))
        implementation(project(":betterlyrics"))
        implementation(project(":snugglemusix"))
        implementation(project(":youlyplus"))
        implementation(project(":metadata"))
      }
    }

    val jvmMain by getting {
      dependencies {
        implementation(compose.desktop.currentOs)
        implementation(libs.kotlinx.coroutines.swing)
        implementation(libs.vlcj)
        implementation(libs.ktor.client.core)
        implementation(libs.ktor.client.okhttp)
        implementation(libs.ktor.client.cio)
        implementation(libs.ktor.client.content.negotiation)
        implementation(libs.ktor.serialization.json)
        implementation(libs.ktor.client.encoding)
        implementation(libs.json)
        implementation(project(":innertube"))
        implementation(project(":lrclib"))
        implementation(project(":kugou"))
        implementation(project(":betterlyrics"))
        implementation(project(":snugglemusix"))
        implementation(project(":youlyplus"))
        implementation(project(":metadata"))
        implementation(project(":dsp-core"))
      }
    }
  }
}
