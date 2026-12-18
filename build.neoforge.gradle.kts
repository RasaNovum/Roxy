import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.Sync
import org.gradle.jvm.tasks.Jar
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.language.jvm.tasks.ProcessResources
import java.io.File
import java.util.zip.ZipFile

plugins {
    id("net.neoforged.moddev")
}

val mcVersion = property("deps.minecraft") as String
val neoforgeVersion = property("deps.neoforge_version") as String
val javaVersion = (property("deps.java") as String).toInt()
val isNativeVoxy = mcVersion == "1.21.11"
val roxyTestWorld = rootProject.providers.gradleProperty("roxyTestWorld")
val roxyGlaJar = rootProject.providers.gradleProperty("roxyGlaJar").map { rootProject.file(it) }

group = rootProject.property("mod.group") as String
version = rootProject.property("mod.version") as String
base.archivesName.set("${rootProject.property("mod.id")}-$mcVersion-NeoForge")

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
    maven("https://maven.neoforged.net/releases")
    maven("https://maven.fabricmc.net/")
    maven("https://maven.su5ed.dev/releases")
    mavenCentral()
}

neoForge {
    version = neoforgeVersion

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

sourceSets.named("main") {
    java.srcDir(project.file("src/main/java"))
    resources.srcDir(project.file("src/main/resources"))
    java.exclude(
        "net/fabricmc/loader/api/RoxyFabricLoaderImpl.java",
        "net/rasanovum/roxy/fabric/**",
        "net/rasanovum/roxy/RoxyForge.java",
        "net/rasanovum/roxy/bridge/RoxyEmbeddiumBridge.java",
        "net/rasanovum/roxy/bridge/RoxyJava17Bridge.java",
        "net/rasanovum/roxy/bridge/RoxyMatrixBridge.java",
        "net/rasanovum/roxy/bridge/RoxyOculusBridge.java",
        "net/rasanovum/roxy/bridge/RoxyResourceBridge.java",
        "net/rasanovum/roxy/bridge/RoxyResourceLocationBridge.java",
        "net/rasanovum/roxy/client/RoxyButton.java",
        "net/rasanovum/roxy/client/RoxyConfigScreen.java",
        "net/rasanovum/roxy/client/RoxyEmbeddiumOptions.java",
        "net/rasanovum/roxy/client/RoxyEmbeddiumOptionsScreen.java",
        "net/rasanovum/roxy/client/RoxyMacOSWarningScreen.java",
        "net/rasanovum/roxy/client/RoxySodiumOptions.java",
        "net/rasanovum/roxy/client/RoxyVoxyOptions.java",
        "net/rasanovum/roxy/mixin/RoxyChunkyForgeWorldMixin.java",
        "net/rasanovum/roxy/mixin/RoxyEmbeddiumOptionsMixin.java",
        "net/rasanovum/roxy/mixin/RoxyEmbeddiumSectionMixin.java",
        "net/rasanovum/roxy/mixin/RoxyEmbeddiumWorkerMixin.java",
        "net/rasanovum/roxy/mixin/RoxyIrisPostprocessSamplersMixin.java",
        "net/rasanovum/roxy/mixin/RoxyIrisSetupSamplersMixin.java",
        "net/rasanovum/roxy/mixin/RoxyPackRepositoryMixin.java",
        "net/rasanovum/roxy/mixin/RoxyReesesSodiumOptionsMixin.java",
        "net/rasanovum/roxy/mixin/RoxySodiumOptionsGuiMixin.java",
        "net/rasanovum/roxy/mixin/RoxySystemReportMixin.java"
    )
    if (isNativeVoxy) {
        java.exclude(
            "net/fabricmc/loader/api/RoxyFabricLoaderBridge.java",
            "net/rasanovum/roxyhost/**",
            "net/rasanovum/roxy/fog/**",
            "net/rasanovum/roxy/shader/**",
            "net/rasanovum/roxy/patch/**",
            "net/rasanovum/roxy/render/**",
            "net/rasanovum/roxy/util/**",
            "net/rasanovum/roxy/tfc/**",
            "net/rasanovum/roxy/mixin/Roxy*.java",
            "net/rasanovum/roxy/mixin/tfc/**",
            "net/rasanovum/roxy/bridge/RoxyBakedQuadBridge.java",
            "net/rasanovum/roxy/bridge/RoxyBlockStateBridge.java",
            "net/rasanovum/roxy/bridge/RoxyCompoundTagBridge.java",
            "net/rasanovum/roxy/bridge/RoxyDynamicTreesBridge.java",
            "net/rasanovum/roxy/bridge/RoxyFluidStateBridge.java",
            "net/rasanovum/roxy/bridge/RoxyFramebufferBridge.java",
            "net/rasanovum/roxy/bridge/RoxyIceModelBridge.java",
            "net/rasanovum/roxy/bridge/RoxyLightMapBridge.java",
            "net/rasanovum/roxy/bridge/RoxyModelTintBridge.java",
            "net/rasanovum/roxy/bridge/RoxyPoseStackBridge.java",
            "net/rasanovum/roxy/bridge/RoxyRenderTypeBridge.java",
            "net/rasanovum/roxy/bridge/RoxySurfaceSamplesBridge.java",
            "net/rasanovum/roxy/bridge/RoxyTextureAtlasBridge.java",
            "net/rasanovum/roxy/bridge/RoxyTextureBridge.java",
            "net/rasanovum/roxy/bridge/RoxyTextureTintBridge.java",
            "net/rasanovum/roxy/RoxyNeoForgePlatform.java",
            "net/rasanovum/roxy/loader/RoxyCrashReportHeader.java",
            "net/rasanovum/roxy/loader/RoxyFabricMetadataCompat.java",
            "net/rasanovum/roxy/loader/RoxyFabricRuntime.java",
            "net/rasanovum/roxy/loader/RoxyJarContents.java",
            "net/rasanovum/roxy/loader/RoxyMacOSGraphicsPatch.java",
            "net/rasanovum/roxy/loader/RoxyTfcBytecodePatch.java",
            "net/rasanovum/roxy/loader/SeedGenVoxyJarPatch.java",
            "net/rasanovum/roxy/core/RoxyBootstrapState.java",
            "net/rasanovum/roxy/core/RoxyBytecodePipeline.java",
            "net/rasanovum/roxy/core/RoxyMappings.java",
            "net/rasanovum/roxy/core/RoxyNativePlatform.java",
            "net/rasanovum/roxy/core/RoxyPlatform.java",
            "net/rasanovum/roxy/core/RoxyTargetProfile.java",
            "net/rasanovum/roxy/core/RoxyVoxyLocator.java",
            "net/rasanovum/roxy/core/RoxyVoxyNodePatches.java",
            "net/rasanovum/roxy/core/RoxyVoxyPatcher.java",
            "net/rasanovum/roxy/compat/CopycatMaterialPolicy.java",
            "net/rasanovum/roxy/compat/RoxyAcediumCompat.java",
            "net/rasanovum/roxy/compat/RoxyBetterFogCompat.java",
            "net/rasanovum/roxy/compat/RoxyChunksmithCompat.java",
            "net/rasanovum/roxy/compat/RoxyCompatConfig.java",
            "net/rasanovum/roxy/compat/RoxyCopycatsCompat.java",
            "net/rasanovum/roxy/compat/RoxyCreateStaticModelCompat.java",
            "net/rasanovum/roxy/compat/RoxyFogModCompat.java",
            "net/rasanovum/roxy/compat/RoxyIrisCompat.java",
            "net/rasanovum/roxy/compat/RoxyIrisViewportCompat.java",
            "net/rasanovum/roxy/compat/RoxyLodEntityOcclusion.java",
            "net/rasanovum/roxy/compat/RoxyPowerGridCompat.java",
            "net/rasanovum/roxy/compat/RoxyTerrainSlabsCompat.java",
            "net/rasanovum/roxy/compat/RoxyVoxyImportCompat.java",
            "net/rasanovum/roxy/compat/RoxyVoxyRendererReloadCompat.java",
            "net/rasanovum/roxy/compat/RoxyVoxyWorldgenCompat.java"
        )
    } else {
        java.exclude(
            "net/rasanovum/roxyhost/RoxyVoxyForge.java",
            "net/rasanovum/roxyhost/RoxyFabricMetadataCompat.java",
            "net/rasanovum/roxyhost/RoxyArchiveBridge.java",
            "net/rasanovum/roxyhost/RoxyDataResultBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyNativeBridge.java",
            "net/rasanovum/roxyhost/RoxyCameraPositionState.java",
            "net/rasanovum/roxyhost/RoxyEmbeddiumIngest.java",
            "net/rasanovum/roxyhost/RoxyGsonBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyClientBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyLightBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyMatrixBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyUniformBridge.java",
            "net/rasanovum/roxyhost/RoxyLegacyWorkerGate.java",
            "net/rasanovum/roxy/loader/RoxyFabricLoaderImpl.java",
            "net/rasanovum/roxy/loader/RoxyGpuCompat.java",
            "net/rasanovum/roxy/mixin/SodiumGpuTextureMixin.java",
            "net/rasanovum/roxy/mixin/SodiumShaderTextureMixin.java"
        )
    }
}

val roxyIntermediary by configurations.creating
val prepareMacOsArm64Natives = rootProject.tasks.named("prepareMacOsArm64Natives")

dependencies {
    compileOnly("maven.modrinth:sodium:${property("deps.sodium")}")
    runtimeOnly("maven.modrinth:sodium:${property("deps.sodium")}")
    compileOnly("net.neoforged.fancymodloader:loader:${property("deps.fml_loader")}")
    add(roxyIntermediary.name, "net.fabricmc:intermediary:$mcVersion")
}

val generateRuntimeMappings = RoxyBuildSupport.registerNeoForgeRuntimeMappingsTask(project, mcVersion, roxyIntermediary)

val tomlProps = mapOf(
    "mod_id" to rootProject.property("mod.id"),
    "mod_name" to rootProject.property("mod.name"),
    "version" to project.version,
    "description" to rootProject.property("mod.description"),
    "license" to rootProject.property("mod.license"),
    "minecraft_version" to mcVersion,
    "neoforge_loader_version_range" to "[4,)",
    "neoforge_version" to neoforgeVersion
)

tasks.named<Jar>("sourcesJar") {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

if (isNativeVoxy) {
    tasks.named<ProcessResources>("processResources") {
        dependsOn(generateRuntimeMappings, prepareMacOsArm64Natives)
        includeEmptyDirs = false
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        val packFormat = project.property("deps.pack_format") as String
        inputs.properties(tomlProps)
        inputs.property("pack_format", packFormat)
        filesMatching("META-INF/neoforge.mods.toml") {
            expand(tomlProps)
        }
        filesMatching("pack.mcmeta") {
            expand("pack_format" to packFormat)
        }
        from(generateRuntimeMappings)
        from(prepareMacOsArm64Natives)
    }

    afterEvaluate {
        tasks.named<JavaExec>("runClient") {
            doFirst {
                val modsDir = layout.projectDirectory.dir("runs/client/mods").asFile
                modsDir.mkdirs()
                modsDir.listFiles { f -> f.name.startsWith("gla-") && f.name.endsWith(".jar") }?.forEach { it.delete() }
                if (roxyGlaJar.isPresent) {
                    val gla = roxyGlaJar.get()
                    check(gla.isFile) { "Missing GLA jar: ${gla.absolutePath}" }
                    gla.copyTo(modsDir.resolve(gla.name), overwrite = true)
                }
                if (roxyTestWorld.isPresent) args("--quickPlaySingleplayer", roxyTestWorld.get())
                else args("--quickPlaySingleplayer", "RoxyProofWorld")
            }
        }
    }
} else {
    val sodiumCompileApi by configurations.creating
    dependencies {
        add(sodiumCompileApi.name, "maven.modrinth:sodium:${property("deps.sodium")}")
    }

    val sodiumApiDirectory = layout.buildDirectory.dir("roxy-sodium-api")
    val extractSodiumCompileApi = tasks.register<Copy>("extractSodiumCompileApi") {
        from({ sodiumCompileApi.files.map { zipTree(it) } })
        include("META-INF/jarjar/net.caffeinemc.sodium-*-mod.jar")
        eachFile { path = "sodium-api.jar" }
        includeEmptyDirs = false
        into(sodiumApiDirectory)
    }

    dependencies {
        compileOnly(files(sodiumApiDirectory.map { it.file("sodium-api.jar") }).builtBy(extractSodiumCompileApi))
    }

    val prepareEmbeddedHostClasses = tasks.register("prepareEmbeddedHostClasses") {
        dependsOn(tasks.named("compileJava"))
        val classesRoot = layout.buildDirectory.dir("classes/java/main")
        val outputDir = layout.buildDirectory.dir("roxy-embedded")
        inputs.dir(classesRoot)
        outputs.dir(outputDir)
        doLast {
            val root = classesRoot.get().asFile
            val out = outputDir.get().asFile
            out.deleteRecursively()
            val embeddedDir = out.resolve("roxy/embedded")
            embeddedDir.mkdirs()

            val selected = fileTree(root) {
                include("net/rasanovum/roxyhost/**/*.class")
                include("net/rasanovum/roxy/client/RoxyClientWarnings*.class")
                include("net/rasanovum/roxy/client/RoxyWarningScreen*.class")
            }.files.sortedBy { it.relativeTo(root).invariantSeparatorsPath }

            check(selected.isNotEmpty()) { "No embedded host classes found under ${root.absolutePath}" }
            val usedNames = HashSet<String>()
            val manifestLines = ArrayList<String>(selected.size)
            for (file in selected) {
                val rel = file.relativeTo(root).invariantSeparatorsPath
                val simpleBin = file.name.removeSuffix(".class") + ".bin"
                val binName = if (usedNames.add(simpleBin)) {
                    simpleBin
                } else {
                    rel.removeSuffix(".class").replace('/', '_') + ".bin"
                }
                file.copyTo(embeddedDir.resolve(binName), overwrite = true)
                manifestLines.add("$rel\troxy/embedded/$binName")
            }
            embeddedDir.resolve("manifest.txt").writeText(
                manifestLines.joinToString("\n") + "\n",
                Charsets.UTF_8
            )
        }
    }

    tasks.named<ProcessResources>("processResources") {
        dependsOn(generateRuntimeMappings, prepareEmbeddedHostClasses, prepareMacOsArm64Natives)
        includeEmptyDirs = false
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        val packFormat = project.property("deps.pack_format") as String
        inputs.properties(tomlProps)
        inputs.property("pack_format", packFormat)
        filesMatching("META-INF/neoforge.mods.toml") {
            expand(tomlProps)
        }
        filesMatching("pack.mcmeta") {
            expand("pack_format" to packFormat)
        }
        from(generateRuntimeMappings)
        from(prepareEmbeddedHostClasses)
        from(prepareMacOsArm64Natives)
    }

    val mainSourceSet = sourceSets.getByName("main")
    val mainOutput = mainSourceSet.output
    val fabricStubsJar = tasks.register<Jar>("fabricStubsJar") {
        archiveFileName.set("roxy-fabric-stubs.jar")
        from(mainOutput) {
            include("net/fabricmc/**")
        }
        manifest {
            attributes["FMLModType"] = "LIBRARY"
        }
    }

    tasks.named<Jar>("jar") {
        dependsOn(fabricStubsJar)
        exclude("net/fabricmc/**")
        exclude("net/rasanovum/roxyhost/**")
        exclude("net/rasanovum/roxy/client/RoxyClientWarnings*.class")
        exclude("net/rasanovum/roxy/client/RoxyWarningScreen*.class")
        from(fabricStubsJar.map { it.archiveFile }) {
            into("META-INF/jars")
        }
    }

    afterEvaluate {
        sourceSets.named("test") {
            compileClasspath += mainSourceSet.compileClasspath
            runtimeClasspath += mainSourceSet.runtimeClasspath
        }

        tasks.named<JavaExec>("runClient") {
            doFirst {
                if (roxyTestWorld.isPresent) args("--quickPlaySingleplayer", roxyTestWorld.get())
                else args("--quickPlaySingleplayer", "RoxyOCLProofWorld-1.21.1")
            }
        }

        val runClient = tasks.named<JavaExec>("runClient")
        val runtimeClasspath = configurations.named("runtimeClasspath")
        val prepareClientRun = tasks.named("prepareClientRun")
        val packagedLegacyClasspath = layout.buildDirectory.file("moddev/clientLegacyClasspath-packaged.txt")
        val packagedMainClassesDir = layout.buildDirectory.dir("moddev/packaged-roxy-classes")
        val packagedMainClasses = tasks.register<Sync>("copyPackagedRoxyClasses") {
            dependsOn(tasks.named("classes"))
            from(mainOutput) {
                exclude("net/fabricmc/**")
                exclude("net/rasanovum/roxyhost/**")
                exclude("net/rasanovum/roxy/client/RoxyClientWarnings*.class")
                exclude("net/rasanovum/roxy/client/RoxyWarningScreen*.class")
            }
            into(packagedMainClassesDir)
        }
        val packagedRoxy = tasks.register<Copy>("copyPackagedRoxyToRunMods") {
            dependsOn(prepareClientRun, tasks.named<Jar>("jar"), fabricStubsJar, packagedMainClasses)
            from(tasks.named<Jar>("jar"))
            if (roxyGlaJar.isPresent) from(roxyGlaJar)
            into(layout.projectDirectory.dir("runs/client/mods"))
            outputs.upToDateWhen { false }
            doFirst {
                fileTree(layout.projectDirectory.dir("runs/client/mods")) {
                    include("roxy-*.jar")
                    include("gla-*.jar")
                }.files.forEach { it.delete() }
                layout.projectDirectory.file("runs/client/mods/roxy-fabric-stubs.jar").asFile.delete()
                if (roxyGlaJar.isPresent) {
                    check(roxyGlaJar.get().isFile) { "Missing GLA jar: ${roxyGlaJar.get().absolutePath}" }
                }
            }
        }

        if (System.getProperty("os.name").lowercase().contains("mac")) {
            val copyMacSodium = tasks.register<Copy>("copyMacSodiumToRunMods") {
                from(runtimeClasspath.map { files -> files.filter { it.name.startsWith("sodium-") } })
                into(layout.projectDirectory.dir("runs/client/mods"))
            }
            packagedRoxy.configure { dependsOn(copyMacSodium) }
        }

        tasks.register<JavaExec>("runClientPackaged") {
            group = "mod development"
            description = "Runs the 1.21.1 client with Roxy loaded as a packaged mod."
            dependsOn(packagedRoxy)
            if (System.getenv("ROXY_OCL_JAVA_HOME") != null) {
                javaLauncher.set(project.extensions.getByType<JavaToolchainService>().launcherFor {
                    languageVersion.set(JavaLanguageVersion.of(25))
                })
            }
            doFirst {
                val devRun = runClient.get()
                val bundledLibraryNames = fileTree(layout.projectDirectory.dir("runs/client/mods"))
                    .matching { include("voxy*.jar") }
                    .files
                    .flatMap { mod ->
                        ZipFile(mod).use { zip ->
                            zip.entries().asSequence()
                                .filter { it.name.startsWith("META-INF/jars/") && it.name.endsWith(".jar") }
                                .map { it.name.substringAfterLast('/') }
                                .toList()
                        }
                    }
                    .filterNot { it.startsWith("lz4-java-") && it.endsWith(".jar") }
                    .toSet()
                val installedModNames = fileTree(layout.projectDirectory.dir("runs/client/mods"))
                    .matching { include("*.jar") }.files.map { it.name }.toSet()
                val mainClassDirectories = mainOutput.classesDirs.files + packagedMainClassesDir.get().asFile
                val mainResourceDirectory = mainOutput.resourcesDir
                    ?: error("Roxy main resources directory is unavailable")
                val legacyClasspath = layout.buildDirectory.file("moddev/clientLegacyClasspath.txt").get().asFile
                val filteredLegacyClasspath = legacyClasspath.readLines()
                    .filter { line ->
                        val file = File(line.trim())
                        file.name !in bundledLibraryNames
                            && file.name !in installedModNames
                            && file != mainResourceDirectory
                            && file !in mainClassDirectories
                    }
                    .joinToString(System.lineSeparator())
                packagedLegacyClasspath.get().asFile.writeText(filteredLegacyClasspath)
                mainClass.set(devRun.mainClass)
                val packagedClasspath = runtimeClasspath.get().files.filter { file ->
                    file != mainOutput.resourcesDir
                        && !mainOutput.classesDirs.files.contains(file)
                        && file.name !in bundledLibraryNames
                        && file.name !in installedModNames
                }
                classpath = files(packagedClasspath)
                workingDir = layout.projectDirectory.dir("runs/client").asFile
                environment = devRun.environment
                environment.remove("CLASSPATH")
                environment.remove("MOD_CLASSES")
                jvmArgs = (devRun.jvmArgs + jvmArgs.orEmpty())
                    .filterNot { it.startsWith("-DlegacyClassPath.file=") }
                    .distinct()
                    .plus("-DlegacyClassPath.file=${packagedLegacyClasspath.get().asFile.absolutePath}")
                args = devRun.args.toMutableList().apply {
                    if (roxyTestWorld.isPresent && !contains("--quickPlaySingleplayer")) {
                        add("--quickPlaySingleplayer")
                        add(roxyTestWorld.get())
                    } else if (!contains("--quickPlaySingleplayer")) {
                        add("--quickPlaySingleplayer")
                        add("RoxyOCLProofWorld-1.21.1")
                    }
                }
            }
        }
    }
}
