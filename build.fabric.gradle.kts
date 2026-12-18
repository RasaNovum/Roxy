import org.gradle.jvm.tasks.Jar
import org.gradle.language.jvm.tasks.ProcessResources

plugins {
    id("fabric-loom")
}

val mcVersion = property("deps.minecraft") as String
val javaVersion = (property("deps.java") as String).toInt()
val packFormat = (property("deps.pack_format") as String).toInt()

group = rootProject.property("mod.group") as String
version = rootProject.property("mod.version") as String
base.archivesName.set("${rootProject.property("mod.id")}-$mcVersion-Fabric")

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersion))
    }
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaVersion)
}

repositories {
    maven("https://api.modrinth.com/maven")
    maven("https://maven.fabricmc.net/")
    maven("https://maven.terraformersmc.com/releases/")
    maven("https://raw.githubusercontent.com/Rasa-Novum/Rosetta_Library/maven/")
    mavenCentral()
}

loom {
    accessWidenerPath.set(project.file("src/main/resources/roxy.accesswidener"))
    runs {
        configureEach {
            val voxyJar = providers.gradleProperty("roxyVoxyJar").orNull
            if (voxyJar != null) {
                vmArg("-Droxy.voxyJar=$voxyJar")
            }
        }
        named("client") {
            runDir = "run/fabric-client"
        }
        named("server") {
            runDir = "run/fabric-server"
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$mcVersion")
    mappings(loom.officialMojangMappings())

    modImplementation("net.fabricmc:fabric-loader:${property("deps.fabric_loader")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${property("deps.fabric_api")}")
    modImplementation("net.rasanovum.rosetta:rosetta-$mcVersion-fabric:${property("deps.rosetta")}")
    include("net.rasanovum.rosetta:rosetta-$mcVersion-fabric:${property("deps.rosetta")}")
    modCompileOnly("maven.modrinth:sodium:${property("deps.sodium")}")
    modRuntimeOnly("maven.modrinth:sodium:${property("deps.sodium")}")
    modCompileOnly("com.terraformersmc:modmenu:${property("deps.modmenu")}")
}

if (mcVersion == "1.20.1") {
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.lwjgl") {
                useVersion("3.3.1")
            }
        }
    }
}

sourceSets.named("main") {
    java.srcDir(project.file("src/main/java"))
    resources.srcDir(project.file("src/main/resources"))
    java.exclude(
        "net/fabricmc/**",
        "net/rasanovum/roxy/RoxyForge.java",
        "net/rasanovum/roxy/RoxyNeoForge.java",
        "net/rasanovum/roxy/RoxyNeoForgePlatform.java",
        "net/rasanovum/roxy/loader/RoxyCrashReportHeader.java",
        "net/rasanovum/roxy/loader/RoxyDependencyLocator.java",
        "net/rasanovum/roxy/loader/RoxyFabricLoaderImpl.java",
        "net/rasanovum/roxy/loader/RoxyFabricMetadataCompat.java",
        "net/rasanovum/roxy/loader/RoxyFabricModReader.java",
        "net/rasanovum/roxy/loader/RoxyFabricRuntime.java",
        "net/rasanovum/roxy/loader/RoxyGpuCompat.java",
        "net/rasanovum/roxy/loader/RoxyJarContents.java",
        "net/rasanovum/roxy/loader/RoxyLocator.java",
        "net/rasanovum/roxy/loader/RoxyMappings.java",
        "net/rasanovum/roxy/loader/RoxyNativePlatform.java",
        "net/rasanovum/roxy/loader/SeedGenVoxyJarPatch.java",
        "net/rasanovum/roxyhost/RoxyVoxyForge.java",
        "net/rasanovum/roxyhost/RoxyVoxyNeoForge.java",
        "net/rasanovum/roxyhost/RoxyFabricMetadataCompat.java",
        "net/rasanovum/roxyhost/RoxyTerrainSlabs.java",
        "net/rasanovum/roxyhost/tfc/**",
        "net/rasanovum/roxyhost/RoxyCameraPositionState.java",
        "net/rasanovum/roxyhost/RoxyEmbeddiumIngest.java",
        "net/rasanovum/roxyhost/RoxyGsonBridge.java",
        "net/rasanovum/roxyhost/RoxyLegacyClientBridge.java",
        "net/rasanovum/roxyhost/RoxyLegacyLightBridge.java",
        "net/rasanovum/roxyhost/RoxyLegacyMatrixBridge.java",
        "net/rasanovum/roxyhost/RoxyLegacyUniformBridge.java",
        "net/rasanovum/roxyhost/RoxyLegacyWorkerGate.java",
        "net/rasanovum/roxy/bridge/RoxyDynamicTreesBridge.java",
        "net/rasanovum/roxy/bridge/RoxyEmbeddiumBridge.java",
        "net/rasanovum/roxy/bridge/RoxyMatrixBridge.java",
        "net/rasanovum/roxy/bridge/RoxyOculusBridge.java",
        "net/rasanovum/roxy/bridge/RoxyResourceBridge.java",
        "net/rasanovum/roxy/bridge/RoxySurfaceSamplesBridge.java",
        "net/rasanovum/roxy/client/RoxyButton.java",
        "net/rasanovum/roxy/client/RoxyConfigScreen.java",
        "net/rasanovum/roxy/client/RoxyEmbeddiumOptions.java",
        "net/rasanovum/roxy/client/RoxyEmbeddiumOptionsScreen.java",
        "net/rasanovum/roxy/tfc/**",
        "net/rasanovum/roxy/loader/RoxyTfcBytecodePatch.java",
        "net/rasanovum/roxy/compat/RoxyCompatConfig.java",
        "net/rasanovum/roxy/compat/RoxyPowerGridCompat.java",
        "net/rasanovum/roxy/compat/RoxyTerrainSlabsCompat.java",
        "net/rasanovum/roxy/mixin/tfc/**",
        "net/rasanovum/roxy/mixin/CommandSourceStackMixin.java",
        "net/rasanovum/roxy/mixin/RoxyChunkyForgeWorldMixin.java",
        "net/rasanovum/roxy/mixin/RoxyChunkyNeoForgeWorldMixin.java",
        "net/rasanovum/roxy/mixin/RoxyClientLevelEntityMixin.java",
        "net/rasanovum/roxy/mixin/RoxyEmbeddiumOptionsMixin.java",
        "net/rasanovum/roxy/mixin/RoxyEmbeddiumSectionMixin.java",
        "net/rasanovum/roxy/mixin/RoxyEmbeddiumWorkerMixin.java",
        "net/rasanovum/roxy/mixin/RoxyIrisPostprocessSamplersMixin.java",
        "net/rasanovum/roxy/mixin/RoxyIrisSetupSamplersMixin.java",
        "net/rasanovum/roxy/mixin/RoxyVoxyIngestSnapshotMixin.java",
        "net/rasanovum/roxy/mixin/SodiumGpuTextureMixin.java",
        "net/rasanovum/roxy/mixin/SodiumShaderTextureMixin.java"
    )
    if (mcVersion == "1.20.1") {
        java.exclude(
            "net/rasanovum/roxyhost/RoxySodiumOptions.java",
            "net/rasanovum/roxy/fabric/RoxySodiumConfigEntrypoint.java"
        )
    } else {
        java.exclude(
            "net/rasanovum/roxyhost/RoxyArchiveBridge.java",
            "net/rasanovum/roxyhost/RoxyDataResultBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyNativeBridge.java",
            "net/rasanovum/roxy/bridge/RoxyJava17Bridge.java",
            "net/rasanovum/roxy/bridge/RoxyResourceLocationBridge.java",
            "net/rasanovum/roxy/client/RoxySodiumOptions.java",
            "net/rasanovum/roxy/client/RoxyVoxyOptions.java",
            "net/rasanovum/roxy/mixin/RoxyReesesSodiumOptionsMixin.java",
            "net/rasanovum/roxy/mixin/RoxySodiumOptionsGuiMixin.java"
        )
    }
}

val generatedDir = layout.buildDirectory.dir("roxy-generated-resources")
val generateRuntimeMappings = RoxyBuildSupport.registerFabricRuntimeMappingsTask(project, mcVersion, generatedDir)
val generateClassHierarchy = RoxyBuildSupport.registerFabricClassHierarchyTask(project, mcVersion, generatedDir)
val prepareMacOsArm64Natives = rootProject.tasks.named("prepareMacOsArm64Natives")

tasks.named<ProcessResources>("processResources") {
    dependsOn(generateRuntimeMappings, generateClassHierarchy, prepareMacOsArm64Natives)
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(generatedDir)
    from(prepareMacOsArm64Natives)
    inputs.property("version", project.version)
    inputs.property("rosettaPackFormat", packFormat)
    filesMatching("fabric.mod.json") {
        expand("version" to project.version)
    }
    filesMatching("pack.mcmeta") {
        expand("pack_format" to packFormat)
    }
}

tasks.named<Jar>("sourcesJar") {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.matching { it.name == "remapJar" }.configureEach {
    doLast {
        val jarFile = outputs.files.files.firstOrNull { it.isFile && it.name.endsWith(".jar") } ?: return@doLast
        RoxyBuildSupport.fixFabricRemapJarManifest(jarFile, mcVersion)
    }
}
