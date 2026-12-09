import java.text.SimpleDateFormat
import java.util.*
import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  java
  idea
  `maven-publish`
  alias(libs.plugins.moddev)
  alias(libs.plugins.kotlin.jvm)
  alias(libs.plugins.modrinth.minotaur)
}

val modId: String by project
val modVersion: String by project

group = "sh.lem"
version = modVersion

java {
  toolchain {
    languageVersion.set(JavaLanguageVersion.of(libs.versions.java.get()))
  }
}

repositories {
  mavenCentral()

  maven("https://thedarkcolour.github.io/KotlinForForge/") {
    content {
      includeGroup("thedarkcolour")
    }
  }

  maven("https://maven.squiddev.cc/") {
    content {
      includeGroup("cc.tweaked")
    }
  }
  
  // Add NeoForge maven repository
  maven("https://maven.neoforged.net/releases/") {
    content {
      includeGroup("net.neoforged")
    }
  }
}

neoForge {
  version = libs.versions.neoforge.get()
  validateAccessTransformers = true

  runs {
    register("client") {
      client()
    }
    create("server") {
      server()
      programArgument("--nogui")
    }
    create("data") {
      clientData()
      programArguments.addAll("--mod", modId)
      programArguments.addAll("--all")
      programArguments.addAll("--output", file("src/generated/resources/").absolutePath)
      programArguments.addAll("--existing", file("src/main/resources/").absolutePath)
    }
  }

  mods {
    register(modId) {
      sourceSet(sourceSets.main.get())
    }
  }
}

sourceSets.main {
  resources.srcDir("src/generated/resources")
}

dependencies {
  implementation(libs.kotlinforforge)

  // compileOnly(libs.cc.core)
  compileOnly(libs.cc.api.core)
  compileOnly(libs.cc.api.forge)
  runtimeOnly(libs.cc.runtime)
}

kotlin {
  jvmToolchain(libs.versions.java.get().toInt())

  compilerOptions {
    jvmTarget.set(JvmTarget.fromTarget(libs.versions.java.get()))
    jvmDefault.set(JvmDefaultMode.NO_COMPATIBILITY)
  }
}

tasks.processResources {
  inputs.property("version", project.version)
  inputs.property("neoForgeVersion", libs.versions.neoforge)

  var props = mapOf(
    "neoForgeVersion" to libs.versions.neoforge.get(),
    "minecraftVersion" to libs.versions.minecraft.get(),
    "ccTweakedVersion" to libs.versions.cc.get(),
    "file" to mapOf("jarVersion" to project.version),
  )

  filesMatching("META-INF/neoforge.mods.toml") {
    expand(props)
  }
}

// Ensure the produced jar has proper metadata
tasks.jar {
  manifest {
    attributes(
      mapOf(
        "Specification-Title" to project.name,
        "Specification-Vendor" to "lem",
        "Specification-Version" to project.version,
        "Implementation-Title" to project.name,
        "Implementation-Version" to project.version,
        "Implementation-Vendor" to "lem",
        "Implementation-Timestamp" to SimpleDateFormat("yyyy-MM-dd").format(Date())
      )
    )
  }

  // Ship the licenses with the mod
  from("LICENSES") {
    into("META-INF/LICENSES")
  }
}

(findProperty("modrinthApiKey") as? String?)?.let { modrinthKey ->
  modrinth {
    token.set(modrinthKey)
    projectId.set("DuhavUpy")
    versionNumber.set("${libs.versions.minecraft.get()}-$modVersion")
    versionName.set(modVersion)
    versionType.set("release")
    uploadFile.set(tasks.named("jar"))
    changelog.set("Release notes can be found on the [GitHub repository](https://github.com/Lemmmy/CC-Holo/commits/${libs.versions.minecraft.get()}).")
    gameVersions.add(libs.versions.minecraft.get())
    loaders.add("neoforge")

    syncBodyFrom.set(provider { file("README.md").readText() })

    dependencies {
      required.project("cc-tweaked")
    }
  }

  tasks.modrinth { dependsOn(tasks.modrinthSyncBody) }
  tasks.publish { dependsOn(tasks.modrinth) }
}

publishing {
  publications {
    register("mavenJava", MavenPublication::class) {
      from(components["java"])
    }
  }

  repositories {
    maven {
      name = "lemmmyRepo"
      url = uri("https://repo.lem.sh/releases")

      if (!System.getenv("MAVEN_USERNAME").isNullOrEmpty()) {
        credentials {
          username = System.getenv("MAVEN_USERNAME")
          password = System.getenv("MAVEN_PASSWORD")
        }
      } else {
        credentials(PasswordCredentials::class)
      }

      authentication {
        create<BasicAuthentication>("basic")
      }
    }
  }
}
