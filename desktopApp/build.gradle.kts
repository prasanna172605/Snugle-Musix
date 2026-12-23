import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.multiplatform)
}

version = "1.0.5"

kotlin {
  jvmToolchain(21)

  jvm {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  sourceSets {
    val jvmMain by getting {
      dependencies {
        implementation(project(":shared"))
        implementation(compose.desktop.currentOs)
        implementation(libs.kotlinx.coroutines.swing)
        implementation(libs.json)
      }
    }
  }
}

compose.desktop {
  application {
    mainClass = "snuggle.musix.desktop.MainKt"
    jvmArgs += listOf(
      "--add-opens=java.base/java.lang=ALL-UNNAMED",
      "--add-opens=java.base/java.nio=ALL-UNNAMED",
      "--add-opens=java.desktop/sun.awt=ALL-UNNAMED",
      "--enable-native-access=ALL-UNNAMED",
    )

    nativeDistributions {
      appResourcesRootDir.set(project.file("vlc-natives"))
      outputBaseDir.set(layout.buildDirectory.dir("compose/dist"))
      targetFormats(TargetFormat.Exe)
      packageName = "Snuggle Musix"
      packageVersion = "1.0.5"
      vendor = "Aberrant"
      description = "Snuggle Musix Desktop Music Player"
      copyright = "Copyright (c) 2026 Aberrant. GPL-3.0."

      modules(
        "java.sql",
        "java.naming",
        "java.management",
        "java.instrument",
        "java.security.jgss",
        "java.net.http",
        "jdk.httpserver",
        "jdk.unsupported",
        "jdk.crypto.ec",
      )

      windows {
        iconFile.set(project.file("src/jvmMain/resources/snuggle_icon.ico"))
        menuGroup = "Snuggle Musix"
        shortcut = true
        dirChooser = true
        perUserInstall = true
        upgradeUuid = "4c3b6f7e-2e21-4d8a-9b81-5f4c12a07e11"
      }
    }

    buildTypes.release.proguard {
      isEnabled.set(true)
      obfuscate.set(false)
      optimize.set(true)
      configurationFiles.from(project.file("proguard-rules.pro"))
    }
  }
}
