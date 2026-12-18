pluginManagement {
    repositories {
        maven("https://maven.kikugie.dev/releases")
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.minecraftforge.net/")
        maven("https://maven.neoforged.net/releases")
        maven("https://repo.spongepowered.org/repository/maven-public/")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.9.0"
    id("dev.kikugie.stonecutter") version "0.9.8"
}

rootProject.name = "Roxy"

stonecutter {
    create(rootProject) {
        fun match(version: String, vararg loaders: String) = loaders
            .forEach { loader -> version("$version-$loader", version).buildscript = "build.$loader.gradle.kts" }

        match("1.21.11", "neoforge")
        match("1.21.1", "neoforge", "fabric")
        match("1.20.1", "fabric", "forge")
        match("1.19.2", "forge")

        vcsVersion = "1.21.1-neoforge"
    }
}
