pluginManagement {
    repositories {
        maven { url = uri("https://maven.leclowndu93150.dev/releases") }
        gradlePluginPortal()
        mavenCentral()
        maven { url = uri("https://maven.fabricmc.net/") }
        maven { url = uri("https://maven.minecraftforge.net/") }
        maven { url = uri("https://maven.neoforged.net/releases") }
        maven { url = uri("https://repo.spongepowered.org/repository/maven-public/") }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.9.0"
    id("dev.prism.settings") version "0.5.17"
}

rootProject.name = "Roxy"

include(":core")

prism {
    version("1.21.11") {
        neoforge()
    }
    version("1.21.1") {
        neoforge()
        fabric()
    }
    version("1.20.1") {
        fabric()
        forge()
    }
    version("1.19.2") {
        forge()
    }
}
