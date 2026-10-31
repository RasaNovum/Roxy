import java.io.File
import net.neoforged.moddevgradle.internal.RunGameTask
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.bundling.Jar
import org.gradle.language.jvm.tasks.ProcessResources

plugins {
    id("dev.prism")
    id("java-base")
}

group = "net.rasanovum"
version = "0.4.1"
val currentVersion = "$version-d-1"
val legacyVersion = "$version-d-2"

prism {
    metadata {
        modId = "roxy"
        name = "Roxy"
        description = "Loads Voxy on Forge through a Fabric and renderer translation layer."
        license = "MIT"
        author("RasaNovum")
        expand("current_version", currentVersion)
        expand("legacy_version", legacyVersion)
    }

    modrinthMaven()
    maven("Forge", "https://maven.minecraftforge.net/")
    maven("Fabric", "https://maven.fabricmc.net/")

    version("1.20.1") {
        javaVersion = 17
        forge {
            loaderVersion = "47.4.28"
            rawProject { version = currentVersion }
            dependencies {
                modImplementation("maven.modrinth:embeddium:UTbfe5d1")
                modRuntimeOnly("maven.modrinth:oculus:iQ1SwGc3")
            }
        }
    }
    version("1.19.2") {
        javaVersion = 17
        forge {
            loaderVersion = "43.5.2"
            rawProject { version = legacyVersion }
            dependencies {
                modImplementation("maven.modrinth:embeddium:AYqEbec0")
                modRuntimeOnly("maven.modrinth:oculus:Mw8aFpWF")
            }
        }
    }
}

subprojects {
    plugins.withId("java") {
        dependencies.add("compileOnly", "io.github.llamalad7:mixinextras-common:0.5.4")
        dependencies.add("annotationProcessor", "io.github.llamalad7:mixinextras-common:0.5.4")
        val minecraftVersion = project.name
        val intermediary = configurations.create("roxyIntermediary")
        val mcp = configurations.create("roxyMcp")
        val mixinExtras = configurations.create("roxyMixinExtras")
        val joml = configurations.create("roxyJoml")
        dependencies.add(intermediary.name, "net.fabricmc:intermediary:$minecraftVersion")
        val mcpVersion = if (minecraftVersion == "1.20.1") "20230612.114412" else "20220805.130853"
        dependencies.add(mcp.name, "de.oceanlabs.mcp:mcp_config:$minecraftVersion-$mcpVersion@zip")
        dependencies.add(mixinExtras.name, "io.github.llamalad7:mixinextras-forge:0.5.4")
        if (minecraftVersion == "1.19.2") {
            dependencies.add(joml.name, "org.joml:joml:1.10.8")
            dependencies.add("compileOnly", "org.joml:joml:1.10.8")
        }
        val mainSourceSet = extensions.getByType<SourceSetContainer>().getByName("main")
        val mainOutput = mainSourceSet.output
        val patchRuntimeReflection = tasks.register<JavaExec>("patchRuntimeReflection") {
            dependsOn(tasks.named("compileJava"))
            classpath = files(mainOutput.classesDirs, mainSourceSet.compileClasspath)
            mainClass.set("net.rasanovum.roxy.loader.RoxyMappings")
            args(mainOutput.classesDirs.singleFile.absolutePath)
        }
        val forgeVersion = if (minecraftVersion == "1.20.1") "47.4.28" else "43.5.2"
        val namedMinecraft = layout.buildDirectory.file("moddev/artifacts/forge-$minecraftVersion-$forgeVersion-merged.jar")
        val hierarchyOutput = layout.buildDirectory.file("roxy-mappings/hierarchy-$minecraftVersion.txt")
        val generateHierarchy = tasks.register<JavaExec>("generateRoxyHierarchy") {
            dependsOn(tasks.named("compileJava"))
            classpath = files(mainOutput.classesDirs, mainSourceSet.compileClasspath)
            mainClass.set("net.rasanovum.roxy.loader.RoxyMappings")
            args("--hierarchy", namedMinecraft.get().asFile.absolutePath, hierarchyOutput.get().asFile.absolutePath)
            inputs.file(namedMinecraft)
            outputs.file(hierarchyOutput)
        }
        val shadedJoml = layout.buildDirectory.file("roxy-dependencies/shaded-joml.jar")
        val shadeJoml = if (minecraftVersion == "1.19.2") tasks.register<JavaExec>("shadeRoxyJoml") {
            dependsOn(tasks.named("compileJava"))
            classpath = files(mainOutput.classesDirs, mainSourceSet.compileClasspath)
            mainClass.set("net.rasanovum.roxy.loader.RoxyMappings")
            args("--shade-joml", joml.singleFile.absolutePath, shadedJoml.get().asFile.absolutePath)
            inputs.files(joml)
            outputs.file(shadedJoml)
        } else null
        val fabricStubsJar = tasks.register<Jar>("fabricStubsJar") {
            dependsOn(patchRuntimeReflection)
            archiveFileName.set("roxy-fabric-stubs.jar")
            from(mainOutput.classesDirs) {
                include("net/fabricmc/**")
                if (minecraftVersion == "1.19.2") include("net/rasanovum/roxyfabric/**")
            }
            manifest.attributes("FMLModType" to "GAMELIBRARY")
        }

        tasks.named<ProcessResources>("processResources") {
            dependsOn(generateHierarchy)
            from(hierarchyOutput) { into("roxy/mappings") }
            from(mixinExtras) {
                into("roxy")
                rename { "mixinextras-forge.jar" }
            }
            from({ intermediary.files.map { zipTree(it) } }) {
                include("mappings/mappings.tiny")
                eachFile { path = "roxy/mappings/intermediary-$minecraftVersion.tiny" }
            }
            from({ mcp.files.map { zipTree(it) } }) {
                include("config/joined.tsrg")
                eachFile { path = "roxy/mappings/joined-$minecraftVersion.tsrg" }
            }
            from(rootProject.gradle.gradleUserHomeDir.resolve("caches/neoformruntime/artifacts/minecraft_${minecraftVersion}_client_mappings.txt")) {
                into("roxy/mappings")
                rename { "client-$minecraftVersion.txt" }
            }
            dependsOn(patchRuntimeReflection)
            from(mainOutput.classesDirs) {
                include("net/rasanovum/roxyhost/**", "net/rasanovum/roxy/client/**")
                eachFile { path = "roxy/embedded/" + path.removeSuffix(".class") + ".bin" }
            }
            doLast {
                val classes = mainOutput.classesDirs.asFileTree.matching {
                    include("net/rasanovum/roxyhost/**/*.class", "net/rasanovum/roxy/client/**/*.class")
                }
                val names = classes.files.map { file ->
                    mainOutput.classesDirs.files.first { file.toPath().startsWith(it.toPath()) }
                        .toPath().relativize(file.toPath()).toString().replace('\\', '/')
                }.sorted()
                destinationDir.resolve("roxy/embedded-classes.txt").writeText(names.joinToString("\n"))
            }
        }

        tasks.named<Jar>("jar") {
            dependsOn(fabricStubsJar)
            if (shadeJoml != null) {
                dependsOn(shadeJoml)
                from({ zipTree(shadedJoml.get().asFile) })
            }
            exclude("net/fabricmc/**", "net/rasanovum/roxyhost/**", "net/rasanovum/roxy/client/**")
            if (minecraftVersion == "1.19.2") exclude("net/rasanovum/roxyfabric/**")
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
                    legacyClasspath.writeText(legacyClasspath.readLines()
                        .filterNot { line -> outputs.any { it.equals(file(line.trim()).absoluteFile.normalize().path, ignoreCase = true) } }
                        .joinToString(System.lineSeparator(), postfix = System.lineSeparator()))
                }
            }
        }
    }
}

