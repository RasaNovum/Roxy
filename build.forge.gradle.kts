import net.neoforged.moddevgradle.internal.RunGameTask
import org.gradle.api.GradleException
import org.gradle.api.tasks.JavaExec
import org.gradle.jvm.tasks.Jar
import org.gradle.language.jvm.tasks.ProcessResources
import java.io.File

plugins {
    id("net.neoforged.moddev.legacyforge")
}

val mcVersion = property("deps.minecraft") as String
val forgeVersion = property("deps.forge_version") as String
val javaVersion = (property("deps.java") as String).toInt()
val roxyGlaJar = rootProject.providers.gradleProperty("roxyGlaJar").map { rootProject.file(it) }

group = rootProject.property("mod.group") as String
version = rootProject.property("mod.version") as String
base.archivesName.set("${rootProject.property("mod.id")}-$mcVersion-Forge")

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
    maven("https://maven.minecraftforge.net/")
    maven("https://maven.fabricmc.net/")
    maven("https://maven.su5ed.dev/releases")
    maven("https://repo.spongepowered.org/repository/maven-public/")
    maven("https://raw.githubusercontent.com/Rasa-Novum/Rosetta_Library/maven/")
    mavenCentral()
}

legacyForge {
    version = "$mcVersion-$forgeVersion"

    runs {
        register("client") {
            client()
        }
        register("server") {
            server()
        }
    }

    mods {
        register(rootProject.property("mod.id") as String) {
            sourceSet(sourceSets.main.get())
        }
    }
}

mixin {
    add(sourceSets.main.get(), "${rootProject.property("mod.id")}.refmap.json")
    config("${rootProject.property("mod.id")}.mixins.json")
}

sourceSets.named("main") {
    java.srcDir(project.file("src/main/java"))
    resources.srcDir(project.file("src/main/resources"))
    java.exclude(
        "net/rasanovum/roxy/fabric/**",
        "net/rasanovum/roxy/RoxyNeoForge.java",
        "net/rasanovum/roxy/RoxyNeoForgePlatform.java",
        "net/rasanovum/roxy/loader/RoxyFabricMetadataCompat.java",
        "net/rasanovum/roxy/loader/RoxyJarContents.java",
        "net/rasanovum/roxy/loader/SeedGenVoxyJarPatch.java",
        "net/rasanovum/roxyhost/RoxyVoxyNeoForge.java",
        "net/rasanovum/roxyhost/RoxySodiumOptions.java",
        "net/rasanovum/roxyhost/RoxyTerrainSlabs.java",
        "net/rasanovum/roxyhost/RoxyCopycatsHost.java",
        "net/rasanovum/roxyhost/RoxyCopycatShapeFallback.java",
        "net/rasanovum/roxy/bridge/RoxyPoseStackBridge.java",
        "net/rasanovum/roxy/bridge/RoxyResourceLocationBridge.java",
        "net/rasanovum/roxy/bridge/RoxySurfaceSamplesBridge.java",
        "net/rasanovum/roxy/client/RoxyMacOSWarningScreen.java",
        "net/rasanovum/roxy/client/RoxySodiumOptions.java",
        "net/rasanovum/roxy/compat/RoxyCompatConfig.java",
        "net/rasanovum/roxy/compat/RoxyTerrainSlabsCompat.java",
        "net/rasanovum/roxy/mixin/RoxyBetterFogVoxyBridgeMixin.java",
        "net/rasanovum/roxy/mixin/RoxyChunkyNeoForgeWorldMixin.java",
        "net/rasanovum/roxy/mixin/RoxyCopycatsBlockEntityPacketMixin.java",
        "net/rasanovum/roxy/mixin/RoxyGPUBoosterConfigMixin.java",
        "net/rasanovum/roxy/mixin/RoxyMinecraftLevelMixin.java",
        "net/rasanovum/roxy/mixin/RoxyPackRepositoryMixin.java",
        "net/rasanovum/roxy/mixin/RoxyReesesSodiumOptionsMixin.java",
        "net/rasanovum/roxy/mixin/RoxySodiumOptionsGuiMixin.java",
        "net/rasanovum/roxy/mixin/RoxySystemReportMixin.java",
        "net/rasanovum/roxy/mixin/RoxyVoxyWorldgenSectionMixin.java"
    )
    if (mcVersion == "1.19.2") {
        java.exclude(
            "net/fabricmc/loader/**",
            "net/rasanovum/roxyhost/tfc/**",
            "net/rasanovum/roxy/tfc/**",
            "net/rasanovum/roxy/loader/RoxyTfcBytecodePatch.java",
            "net/rasanovum/roxy/compat/RoxyPowerGridCompat.java",
            "net/rasanovum/roxy/mixin/tfc/**",
            "net/rasanovum/roxy/mixin/RoxyChunksmithVoxyRadiusMixin.java",
            "net/rasanovum/roxy/mixin/RoxyChunksmithVoxyTargetMixin.java",
            "net/rasanovum/roxy/mixin/RoxyChunkyForgeWorldMixin.java",
            "net/rasanovum/roxy/mixin/RoxyClientLevelEntityMixin.java",
            "net/rasanovum/roxy/mixin/RoxyFogDawnMixin.java",
            "net/rasanovum/roxy/mixin/RoxyFogHorizonMixin.java",
            "net/rasanovum/roxy/mixin/RoxyFogWeatherMixin.java",
            "net/rasanovum/roxy/mixin/RoxyLodColorwheelProgramMixin.java",
            "net/rasanovum/roxy/mixin/RoxyLodColorwheelSourcesMixin.java",
            "net/rasanovum/roxy/mixin/RoxyTheSiftSkyMixin.java"
        )
    } else {
        java.exclude(
            "net/rasanovum/roxyhost/RoxyCameraPositionState.java",
            "net/rasanovum/roxyhost/RoxyEmbeddiumIngest.java",
            "net/rasanovum/roxyhost/RoxyGsonBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyClientBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyLightBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyMatrixBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyUniformBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyWorkerGate.java",
            "net/rasanovum/roxy/bridge/RoxyEmbeddiumBridge.java",
            "net/rasanovum/roxy/bridge/RoxyMatrixBridge.java",
            "net/rasanovum/roxy/bridge/RoxyOculusBridge.java",
            "net/rasanovum/roxy/client/RoxyEmbeddiumOptionsScreen.java",
            "net/rasanovum/roxy/mixin/RoxyEmbeddiumOptionsMixin.java",
            "net/rasanovum/roxy/mixin/RoxyEmbeddiumSectionMixin.java",
            "net/rasanovum/roxy/mixin/RoxyEmbeddiumWorkerMixin.java",
            "net/rasanovum/roxy/mixin/RoxyIrisPostprocessSamplersMixin.java",
            "net/rasanovum/roxy/mixin/RoxyIrisSetupSamplersMixin.java",
            "net/rasanovum/roxy/mixin/tfc/RoxyTfcWorldGenMixin.java"
        )
    }
}

val roxyIntermediary by configurations.creating
val roxyMcp by configurations.creating
val roxyMixinExtras by configurations.creating
val roxyJoml by configurations.creating

dependencies {
    modImplementation("maven.modrinth:embeddium:${property("deps.embeddium")}")
    modImplementation("net.rasanovum.rosetta:rosetta-$mcVersion-forge:${property("deps.rosetta")}")
    jarJar("net.rasanovum.rosetta:rosetta-$mcVersion-forge:${property("deps.rosetta")}")
    modRuntimeOnly("maven.modrinth:oculus:${property("deps.oculus")}")
    compileOnly("io.github.llamalad7:mixinextras-common:0.5.4")
    annotationProcessor("io.github.llamalad7:mixinextras-common:0.5.4")
    annotationProcessor("org.spongepowered:mixin:0.8.5:processor")

    add(roxyIntermediary.name, "net.fabricmc:intermediary:$mcVersion")
    add(roxyMcp.name, "de.oceanlabs.mcp:mcp_config:$mcVersion-${property("deps.mcp_version")}@zip")
    add(roxyMixinExtras.name, "io.github.llamalad7:mixinextras-forge:0.5.4")
    if (mcVersion == "1.19.2") {
        add(roxyJoml.name, "org.joml:joml:1.10.8")
        compileOnly("org.joml:joml:1.10.8")
    }
}

val mainSourceSet = sourceSets.getByName("main")
val mainOutput = mainSourceSet.output
val prepareMacOsArm64Natives = rootProject.tasks.named("prepareMacOsArm64Natives")

val patchRuntimeReflection = tasks.register<JavaExec>("patchRuntimeReflection") {
    dependsOn(tasks.named("compileJava"))
    classpath = files(mainOutput.classesDirs, mainSourceSet.compileClasspath)
    mainClass.set("net.rasanovum.roxy.loader.RoxyMappings")
    args(mainOutput.classesDirs.singleFile.absolutePath)
}

val namedMinecraft = layout.buildDirectory.file("moddev/artifacts/forge-$mcVersion-$forgeVersion-merged.jar")
val hierarchyOutput = layout.buildDirectory.file("roxy-mappings/hierarchy-$mcVersion.txt")
val generateHierarchy = tasks.register<JavaExec>("generateRoxyHierarchy") {
    dependsOn(tasks.named("createMinecraftArtifacts"), tasks.named("compileJava"))
    classpath = files(mainOutput.classesDirs, mainSourceSet.compileClasspath)
    mainClass.set("net.rasanovum.roxy.loader.RoxyMappings")
    args("--hierarchy", namedMinecraft.get().asFile.absolutePath, hierarchyOutput.get().asFile.absolutePath)
    inputs.file(namedMinecraft)
    outputs.file(hierarchyOutput)
}

val shadedJoml = layout.buildDirectory.file("roxy-dependencies/shaded-joml.jar")
val shadeJoml = if (mcVersion == "1.19.2") tasks.register<JavaExec>("shadeRoxyJoml") {
    dependsOn(tasks.named("compileJava"))
    classpath = files(mainOutput.classesDirs, mainSourceSet.compileClasspath)
    mainClass.set("net.rasanovum.roxy.loader.RoxyMappings")
    args("--shade-joml", roxyJoml.singleFile.absolutePath, shadedJoml.get().asFile.absolutePath)
    inputs.files(roxyJoml)
    outputs.file(shadedJoml)
} else null

val fabricStubsJar = tasks.register<Jar>("fabricStubsJar") {
    dependsOn(patchRuntimeReflection)
    archiveFileName.set("roxy-fabric-stubs.jar")
    from(mainOutput.classesDirs) {
        include("net/fabricmc/**")
    }
    manifest.attributes("FMLModType" to "GAMELIBRARY")
}

tasks.named<ProcessResources>("processResources") {
    dependsOn(tasks.named("createMinecraftArtifacts"), generateHierarchy, patchRuntimeReflection, prepareMacOsArm64Natives)
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    val props = mapOf(
        "mod_id" to rootProject.property("mod.id"),
        "mod_name" to rootProject.property("mod.name"),
        "version" to project.version,
        "description" to rootProject.property("mod.description"),
        "license" to rootProject.property("mod.license"),
        "minecraft_version" to mcVersion
    )
    val packFormat = project.property("deps.pack_format") as String
    inputs.properties(props)
    inputs.property("pack_format", packFormat)
    filesMatching("META-INF/mods.toml") {
        expand(props)
    }
    filesMatching("pack.mcmeta") {
        expand("pack_format" to packFormat)
    }
    from(hierarchyOutput) { into("roxy/mappings") }
    from(prepareMacOsArm64Natives)
    from(roxyMixinExtras) {
        into("roxy")
        rename { "mixinextras-forge.jar" }
    }
    from({ roxyIntermediary.files.map { zipTree(it) } }) {
        include("mappings/mappings.tiny")
        eachFile { path = "roxy/mappings/intermediary-$mcVersion.tiny" }
    }
    from({ roxyMcp.files.map { zipTree(it) } }) {
        include("config/joined.tsrg")
        eachFile { path = "roxy/mappings/joined-$mcVersion.tsrg" }
    }
    from(rootProject.gradle.gradleUserHomeDir.resolve("caches/neoformruntime/artifacts/minecraft_${mcVersion}_client_mappings.txt")) {
        into("roxy/mappings")
        rename { "client-$mcVersion.txt" }
    }
    from(mainOutput.classesDirs) {
        include("net/rasanovum/roxyhost/**", "net/rasanovum/roxy/client/**", "net/rasanovum/roxyfabric/**")
        eachFile { path = "roxy/embedded/" + path.removeSuffix(".class") + ".bin" }
    }
    doLast {
        val classes = mainOutput.classesDirs.asFileTree.matching {
            include("net/rasanovum/roxyhost/**/*.class", "net/rasanovum/roxy/client/**/*.class", "net/rasanovum/roxyfabric/**/*.class")
        }
        val names = classes.files.map { file ->
            mainOutput.classesDirs.files.first { file.toPath().startsWith(it.toPath()) }
                .toPath().relativize(file.toPath()).toString().replace('\\', '/')
        }.sorted()
        destinationDir.resolve("roxy/embedded-classes.txt").writeText(names.joinToString("\n"))
    }
}

tasks.named<Jar>("sourcesJar") {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.named<Jar>("jar") {
    dependsOn(patchRuntimeReflection, fabricStubsJar)
    if (shadeJoml != null) {
        dependsOn(shadeJoml)
        from({ zipTree(shadedJoml.get().asFile) })
    }
    exclude("net/fabricmc/**", "net/rasanovum/roxyhost/**", "net/rasanovum/roxy/client/**", "net/rasanovum/roxyfabric/**")
    from(fabricStubsJar.flatMap { it.archiveFile }) { into("META-INF/jars") }
    manifest.attributes("MixinConfigs" to "roxy.mixins.json", "FMLModType" to "MOD")
}

afterEvaluate {
    val packagedJar = tasks.named<Jar>("jar")
    val gameDirectory = layout.projectDirectory.dir("runs/client")
    tasks.withType<RunGameTask>().matching { it.name == "runClient" }.configureEach {
        dependsOn(packagedJar)
        this.gameDirectory.set(gameDirectory)
        classpathProvider.setFrom(configurations.named("runtimeClasspath"))
        environmentProperty.put("MOD_CLASSES", File.pathSeparator)
        jvmArgumentProviders.removeIf { it.javaClass.name.contains("ModFoldersProvider") }
        doFirst {
            val mods = gameDirectory.dir("mods").asFile
            val voxyPath = providers.gradleProperty("roxyVoxyJar").orNull
            val voxyJar = voxyPath?.let { file(it) }
            if (voxyJar != null && !voxyJar.isFile) {
                throw GradleException("Voxy jar does not exist: $voxyJar")
            }
            mods.mkdirs()
            mods.listFiles { f -> f.name.startsWith("gla-") && f.name.endsWith(".jar") }?.forEach { it.delete() }
            if (roxyGlaJar.isPresent) {
                val gla = roxyGlaJar.get()
                if (!gla.isFile) {
                    throw GradleException("GLA jar does not exist: $gla")
                }
                gla.copyTo(mods.resolve(gla.name), overwrite = true)
            }
            copy {
                from(packagedJar.flatMap { it.archiveFile })
                into(mods)
            }
            if (voxyJar != null && voxyJar.absoluteFile.normalize() != mods.resolve(voxyJar.name).absoluteFile.normalize()) {
                copy {
                    from(voxyJar)
                    into(mods)
                }
            }
            val legacyClasspath = layout.buildDirectory.file("moddev/clientLegacyClasspath.txt").get().asFile
            val outputs = mainOutput.files.map { it.absoluteFile.normalize().path }.toSet()
            legacyClasspath.writeText(
                legacyClasspath.readLines()
                    .filterNot { line -> outputs.any { it.equals(file(line.trim()).absoluteFile.normalize().path, ignoreCase = true) } }
                    .joinToString(System.lineSeparator(), postfix = System.lineSeparator())
            )
        }
    }
}
