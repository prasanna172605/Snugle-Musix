import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.android.kotlin.multiplatform.library)
  alias(libs.plugins.kotlin.serialization)
}

kotlin {
  jvmToolchain(21)

  androidLibrary {
    namespace = "com.music.innertube"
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
        implementation(libs.ktor.client.content.negotiation)
        implementation(libs.ktor.serialization.json)
        implementation(libs.ktor.client.encoding)
        implementation(libs.brotli)
        implementation(libs.newpipeextractor.get().toString()) {
          exclude(group = "com.google.protobuf", module = "protobuf-java")
        }
        implementation(libs.pipepipe.extractor.get().toString()) {
          exclude(group = "com.google.protobuf", module = "protobuf-java")
        }
        implementation("com.github.TeamNewPipe:nanojson:c7a6c1c08d16b6d5ecded34758e6415e07be2166")
        implementation(project(":metadata"))
      }
    }
    val jvmTest by getting {
      dependencies { implementation(libs.junit) }
    }
  }
}
