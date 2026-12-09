pluginManagement {
  repositories {
    mavenCentral()
    gradlePluginPortal()

    maven("https://maven.neoforged.net") {
      name = "NeoForge"
      content {
        includeGroup("net.neoforged")
      }
    }
  }
}

plugins {
  id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "CC-Holo"
