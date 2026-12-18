plugins {
    id("dev.kikugie.stonecutter")
    id("fabric-loom") version "1.16.1" apply false
    id("net.neoforged.moddev") version "2.0.141" apply false
    id("net.neoforged.moddev.legacyforge") version "2.0.141" apply false
}

group = property("mod.group") as String
version = property("mod.version") as String

stonecutter.active("1.21.1-neoforge")

stonecutter {
    parameters {
        val loader = node.metadata.project.substringAfterLast('-')
        constants.match(loader, "fabric", "forge", "neoforge")
        constants["forgelike"] = loader != "fabric"
        constants["backport"] = eval(node.metadata.version, "<1.21.11")
        constants["native_voxy"] = eval(node.metadata.version, ">=1.21.11")
    }
}

val roxyGlaJar = providers.gradleProperty("roxyGlaJar").map { file(it) }

val macGlaProbe by configurations.creating
val macOsArm64Natives by configurations.creating {
    isTransitive = false
}

repositories {
    mavenCentral()
}

dependencies {
    for (component in listOf("lwjgl", "lwjgl-opengl", "lwjgl-glfw")) {
        add(macGlaProbe.name, "org.lwjgl:$component:3.3.3")
        add(macGlaProbe.name, "org.lwjgl:$component:3.3.3:natives-macos-arm64")
    }
    add(macOsArm64Natives.name, "org.lwjgl:lwjgl-lmdb:3.3.3:natives-macos-arm64")
    add(macOsArm64Natives.name, "org.lwjgl:lwjgl-zstd:3.3.3:natives-macos-arm64")
    add(macOsArm64Natives.name, "org.rocksdb:rocksdbjni:10.2.1")
}

RoxyBuildSupport.registerMacGlaProbeTasks(project, macGlaProbe, roxyGlaJar)
RoxyBuildSupport.registerMacOsArm64NativesTask(project, macOsArm64Natives)

tasks.register("chiseledBuild") {
    group = "build"
    dependsOn(
        ":1.21.11-neoforge:build",
        ":1.21.1-neoforge:build",
        ":1.21.1-fabric:build",
        ":1.20.1-fabric:build",
        ":1.20.1-forge:build",
        ":1.19.2-forge:build"
    )
}

tasks.register("assemble") {
    group = "build"
    dependsOn(
        ":1.21.11-neoforge:jar",
        ":1.21.1-neoforge:jar",
        ":1.21.1-fabric:remapJar",
        ":1.20.1-fabric:remapJar",
        ":1.20.1-forge:reobfJar",
        ":1.19.2-forge:reobfJar"
    )
}

tasks.register("check") {
    group = "verification"
    dependsOn(
        ":1.21.11-neoforge:check",
        ":1.21.1-neoforge:check",
        ":1.21.1-fabric:check",
        ":1.20.1-fabric:check",
        ":1.20.1-forge:check",
        ":1.19.2-forge:check"
    )
}

tasks.register("build") {
    group = "build"
    dependsOn("chiseledBuild")
}
