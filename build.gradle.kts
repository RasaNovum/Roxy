import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.bundling.Jar
import org.gradle.language.jvm.tasks.ProcessResources

plugins {
    id("dev.prism")
    id("java-base")
}

group = "net.rasanovum"
version = "0.4.1"

prism {
    metadata {
        modId = "roxy"
        name = "Roxy"
        description = "Loads Voxy on Forge through a Fabric and renderer translation layer."
        license = "MIT"
        author("RasaNovum")
    }

    modrinthMaven()
    maven("Forge", "https://maven.minecraftforge.net/")
    maven("Fabric", "https://maven.fabricmc.net/")

    version("1.20.1") {
        javaVersion = 17
        forge {
            loaderVersion = "47.4.28"
            dependencies {
                modImplementation("maven.modrinth:embeddium:UTbfe5d1")
                modRuntimeOnly("maven.modrinth:oculus:iQ1SwGc3")
                compileOnly("io.github.llamalad7:mixinextras-common:0.5.4")
            }
        }
    }
    version("1.19.2") {
        javaVersion = 17
        forge {
            loaderVersion = "43.5.2"
            dependencies {
                modImplementation("maven.modrinth:embeddium:AYqEbec0")
                modRuntimeOnly("maven.modrinth:oculus:Mw8aFpWF")
                compileOnly("io.github.llamalad7:mixinextras-common:0.5.4")
                implementation("org.joml:joml:1.10.8")
            }
        }
    }
}

subprojects {
    plugins.withId("java") {
        val minecraftVersion = project.name
        val intermediary = configurations.create("roxyIntermediary")
        val mcp = configurations.create("roxyMcp")
        val mixinExtras = configurations.create("roxyMixinExtras")
        val joml = configurations.create("roxyJoml")
        dependencies.add(intermediary.name, "net.fabricmc:intermediary:$minecraftVersion")
        val mcpVersion = if (minecraftVersion == "1.20.1") "20230612.114412" else "20220805.130853"
        dependencies.add(mcp.name, "de.oceanlabs.mcp:mcp_config:$minecraftVersion-$mcpVersion@zip")
        dependencies.add(mixinExtras.name, "io.github.llamalad7:mixinextras-forge:0.5.4")
        if (minecraftVersion == "1.19.2") dependencies.add(joml.name, "org.joml:joml:1.10.8")
        val mainSourceSet = extensions.getByType<SourceSetContainer>().getByName("main")
        val mainOutput = mainSourceSet.output
        val patchRuntimeReflection = tasks.register<JavaExec>("patchRuntimeReflection") {
            dependsOn(tasks.named("compileJava"))
            classpath = files(mainOutput.classesDirs, mainSourceSet.compileClasspath)
            mainClass.set("net.rasanovum.roxy.loader.RoxyMappings")
            args(mainOutput.classesDirs.singleFile.absolutePath)
        }
        val fabricStubsJar = tasks.register<Jar>("fabricStubsJar") {
            dependsOn(patchRuntimeReflection)
            archiveFileName.set("roxy-fabric-stubs.jar")
            from(mainOutput.classesDirs) { include("net/fabricmc/**") }
            manifest.attributes("FMLModType" to "GAMELIBRARY")
        }

        tasks.named<ProcessResources>("processResources") {
            from(mixinExtras) {
                into("roxy")
                rename { "mixinextras-forge.jar" }
            }
            from(joml) {
                into("roxy")
                rename { "joml.jar" }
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
            exclude("net/fabricmc/**", "net/rasanovum/roxyhost/**", "net/rasanovum/roxy/client/**")
            from(fabricStubsJar.flatMap { it.archiveFile }) { into("META-INF/jars") }
            manifest.attributes("MixinConfigs" to "roxy.mixins.json", "FMLModType" to "MOD")
        }
    }
}

