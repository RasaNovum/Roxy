import org.gradle.api.Project
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.tasks.Jar
import org.gradle.language.jvm.tasks.ProcessResources
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.Opcodes
import java.io.File
import java.nio.file.Path
import java.util.TreeMap
import java.util.zip.ZipFile

plugins {
    id("dev.prism")
    id("java-base")
}

group = "net.rasanovum"
version = "0.5.0-fabric-rc-9"

prism {
    metadata {
        modId = "roxy"
        name = "Roxy"
        description = "Loads Voxy 0.2.16-beta on older Fabric versions through runtime bytecode patching."
        license = "MIT"
        author("RasaNovum")
    }

    modrinthMaven()
    maven("Fabric", "https://maven.fabricmc.net/")
    maven("Terraformers", "https://maven.terraformersmc.com/releases/")
    maven("Rosetta", "https://raw.githubusercontent.com/Rasa-Novum/Rosetta_Library/maven/")

    version("1.21.1") {
        javaVersion = 21
        fabric {
            loaderVersion = "0.19.2"
            fabricApi("0.116.18+1.21.1")
            dependencies {
                modImplementation("net.rasanovum.rosetta:rosetta-1.21.1-fabric:0.2.0")
                modCompileOnly("maven.modrinth:sodium:mc1.21.1-0.8.12-fabric")
                modRuntimeOnly("maven.modrinth:sodium:mc1.21.1-0.8.12-fabric")
                modCompileOnly("com.terraformersmc:modmenu:11.0.3")
            }
            rawLoom {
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
        }
    }

    version("1.20.1") {
        javaVersion = 17
        fabric {
            loaderVersion = "0.19.2"
            fabricApi("0.92.11+1.20.1")
            dependencies {
                modImplementation("net.rasanovum.rosetta:rosetta-1.20.1-fabric:0.2.0")
                modCompileOnly("maven.modrinth:sodium:mc1.20.1-0.5.13-fabric")
                modRuntimeOnly("maven.modrinth:sodium:mc1.20.1-0.5.13-fabric")
                modCompileOnly("com.terraformersmc:modmenu:7.2.2")
            }
            rawLoom {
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
        }
    }
}

fun findLoomTinyMappings(project: Project, mcVersion: String): File {
    val loomExt = project.extensions.findByName("loom")
    if (loomExt != null) {
        val fromExt = runCatching {
            val mappingConfig = loomExt.javaClass.getMethod("getMappingConfiguration").invoke(loomExt)
            val path = mappingConfig.javaClass.getMethod("getTinyMappings").invoke(mappingConfig)
            when (path) {
                is Path -> path.toFile()
                is File -> path
                else -> null
            }
        }.getOrNull()
        if (fromExt != null && fromExt.isFile) return fromExt
    }
    val loomCache = project.rootProject.gradle.gradleUserHomeDir.resolve("caches/fabric-loom/$mcVersion")
    val match = loomCache.walkTopDown()
        .filter { it.isFile && it.name == "mappings.tiny" && it.parentFile.name.contains("layered") }
        .firstOrNull()
    return match ?: error("Missing Fabric Loom layered mappings.tiny for $mcVersion under ${loomCache.absolutePath}")
}

fun findNamedMinecraftJar(project: Project): File {
    val sourceSets = project.extensions.getByType<SourceSetContainer>()
    val classpath = sourceSets.getByName("main").compileClasspath.files
    for (file in classpath) {
        if (!file.isFile || !file.name.endsWith(".jar")) continue
        if (!file.name.contains("minecraft")) continue
        val hasClient = runCatching {
            ZipFile(file).use { zip -> zip.getEntry("net/minecraft/client/Minecraft.class") != null }
        }.getOrDefault(false)
        if (hasClient) return file
    }
    error("Missing named Minecraft jar on compileClasspath for ${project.path}")
}

fun Project.configureFabricRoxyTarget(mcVersion: String) {
    evaluationDependsOn(":core")
    plugins.withId("java") {
        dependencies {
            add("implementation", project(":core"))
            add("testImplementation", "org.junit.jupiter:junit-jupiter:5.11.4")
            add("testRuntimeOnly", "org.junit.platform:junit-platform-launcher:1.11.4")
        }
        plugins.withId("fabric-loom") {
            dependencies {
                add("include", "net.rasanovum.rosetta:rosetta-$mcVersion-fabric:0.2.0")
            }
        }

        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
        }

        val coreProject = rootProject.project(":core")
        val coreMainOutput = coreProject.extensions.getByType<SourceSetContainer>().getByName("main").output
        val generatedDir = layout.buildDirectory.dir("roxy-generated-resources")

        val generateRuntimeMappings = tasks.register("generateRuntimeMappings") {
            val tinyFileProvider = providers.provider { findLoomTinyMappings(project, mcVersion) }
            val outFile = generatedDir.map { it.file("roxy/mappings/runtime-$mcVersion-fabric.map") }
            inputs.file(tinyFileProvider)
            outputs.file(outFile)
            doLast {
                val tinyFile = tinyFileProvider.get()
                val officialToIntermediary = HashMap<String, String>(16384)
                val classes = LinkedHashMap<String, String>(16384)
                data class TinyMember(
                    val field: Boolean,
                    val intermediaryOwner: String,
                    val officialDesc: String,
                    val intermediaryName: String,
                    val namedName: String
                )
                val members = ArrayList<TinyMember>(131072)

                tinyFile.bufferedReader(Charsets.UTF_8).use { reader ->
                    val header = reader.readLine() ?: error("Empty mappings.tiny: ${tinyFile.absolutePath}")
                    val headerParts = header.split('\t')
                    check(headerParts.size >= 6 && headerParts[0] == "tiny" && headerParts[1] == "2") {
                        "Unsupported tiny header in ${tinyFile.absolutePath}: $header"
                    }
                    val namespaces = headerParts.drop(3)
                    val officialIdx = namespaces.indexOf("official")
                    val intermediaryIdx = namespaces.indexOf("intermediary")
                    val namedIdx = namespaces.indexOf("named")
                    check(officialIdx == 0 && intermediaryIdx > 0 && namedIdx > 0) {
                        "Expected official/intermediary/named namespaces in ${tinyFile.absolutePath}: $namespaces"
                    }

                    var currentIntermediary: String? = null
                    reader.forEachLine { line ->
                        if (line.isEmpty()) return@forEachLine
                        val parts = line.split('\t')
                        if (parts[0] == "c" && parts.size > maxOf(officialIdx, intermediaryIdx, namedIdx) + 1) {
                            val official = parts[1 + officialIdx]
                            val intermediary = parts[1 + intermediaryIdx]
                            val named = parts[1 + namedIdx].ifEmpty { intermediary }
                            officialToIntermediary[official] = intermediary
                            classes[intermediary] = named
                            currentIntermediary = intermediary
                        } else if (parts[0].isEmpty() && parts.size > maxOf(officialIdx, intermediaryIdx, namedIdx) + 3) {
                            val kind = parts[1]
                            val owner = currentIntermediary
                            if (owner != null && (kind == "f" || kind == "m")) {
                                val officialDesc = parts[2]
                                val intermediaryName = parts[3 + intermediaryIdx]
                                val namedName = parts[3 + namedIdx].ifEmpty { intermediaryName }
                                members.add(TinyMember(kind == "f", owner, officialDesc, intermediaryName, namedName))
                            }
                        }
                    }
                }

                fun mapDescriptor(desc: String): String {
                    val sb = StringBuilder(desc.length)
                    var i = 0
                    while (i < desc.length) {
                        val c = desc[i]
                        sb.append(c)
                        if (c == 'L') {
                            val end = desc.indexOf(';', i + 1)
                            if (end < 0) break
                            val cls = desc.substring(i + 1, end)
                            sb.append(officialToIntermediary[cls] ?: cls)
                            sb.append(';')
                            i = end
                        }
                        i++
                    }
                    return sb.toString()
                }

                check(classes["net/minecraft/class_2561"] == "net/minecraft/network/chat/Component") {
                    "Invalid $mcVersion mappings: class_2561 mapped to ${classes["net/minecraft/class_2561"]}"
                }
                check(classes["net/minecraft/class_2960"] == "net/minecraft/resources/ResourceLocation") {
                    "Invalid $mcVersion mappings: class_2960 mapped to ${classes["net/minecraft/class_2960"]}"
                }

                val target = outFile.get().asFile
                target.parentFile.mkdirs()
                target.bufferedWriter(Charsets.UTF_8).use { writer ->
                    for ((intermediary, named) in classes) {
                        writer.write("C\t")
                        writer.write(intermediary)
                        writer.write("\t")
                        writer.write(named)
                        writer.newLine()
                    }
                    for (member in members) {
                        writer.write(if (member.field) "F\t" else "M\t")
                        writer.write(member.intermediaryOwner)
                        writer.write("\t")
                        writer.write(member.intermediaryName)
                        writer.write("\t")
                        writer.write(mapDescriptor(member.officialDesc))
                        writer.write("\t")
                        writer.write(member.namedName)
                        writer.newLine()
                    }
                }
            }
        }

        val generateClassHierarchy = tasks.register("generateClassHierarchy") {
            val mcJarProvider = providers.provider { findNamedMinecraftJar(project) }
            val outFile = generatedDir.map { it.file("roxy/mappings/hierarchy-$mcVersion-fabric.txt") }
            inputs.file(mcJarProvider)
            outputs.file(outFile)
            doLast {
                val mcJar = mcJarProvider.get()
                val hierarchy = TreeMap<String, List<String>>()
                ZipFile(mcJar).use { zip ->
                    val entries = zip.entries()
                    while (entries.hasMoreElements()) {
                        val entry = entries.nextElement()
                        if (entry.isDirectory || !entry.name.endsWith(".class")) continue
                        zip.getInputStream(entry).use { stream ->
                            val reader = ClassReader(stream)
                            val parents = ArrayList<String>(4)
                            var className = ""
                            reader.accept(object : ClassVisitor(Opcodes.ASM9) {
                                override fun visit(
                                    version: Int,
                                    access: Int,
                                    name: String,
                                    signature: String?,
                                    superName: String?,
                                    interfaces: Array<out String>?
                                ) {
                                    className = name
                                    if (superName != null && superName != "java/lang/Object") {
                                        parents.add(superName)
                                    }
                                    if (interfaces != null) {
                                        for (iface in interfaces) parents.add(iface)
                                    }
                                }
                            }, ClassReader.SKIP_CODE or ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES)
                            if (className.isNotEmpty() && parents.isNotEmpty()) {
                                hierarchy[className] = parents
                            }
                        }
                    }
                }
                check(hierarchy.containsKey("net/minecraft/client/multiplayer/ClientLevel")) {
                    "Invalid $mcVersion hierarchy: missing ClientLevel"
                }
                val target = outFile.get().asFile
                target.parentFile.mkdirs()
                target.bufferedWriter(Charsets.UTF_8).use { writer ->
                    for ((cls, parents) in hierarchy) {
                        writer.write(cls)
                        for (parent in parents) {
                            writer.write("\t")
                            writer.write(parent)
                        }
                        writer.newLine()
                    }
                }
            }
        }

        val sharedFabricJava = rootProject.file("core/fabric/src/main/java")
        val sharedFabricResources = rootProject.file("core/fabric/src/main/resources")
        extensions.getByType<SourceSetContainer>().named("main") {
            java.srcDir(sharedFabricJava)
            resources.srcDir(sharedFabricResources)
        }

        val packFormat = when (mcVersion) {
            "1.20.1" -> 15
            "1.21.1" -> 34
            else -> error("Unsupported resource-pack format for $mcVersion")
        }

        tasks.named<ProcessResources>("processResources") {
            dependsOn(generateRuntimeMappings, generateClassHierarchy)
            from(generatedDir)
            inputs.property("rosettaPackFormat", packFormat)
            filesMatching("pack.mcmeta") {
                expand("pack_format" to packFormat)
            }
        }

        tasks.named<Jar>("jar") {
            dependsOn(coreProject.tasks.named("classes"))
            from(coreMainOutput)
        }
    }
}

project(":1.21.1") {
    configureFabricRoxyTarget("1.21.1")
}

project(":1.20.1") {
    configureFabricRoxyTarget("1.20.1")
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.lwjgl") {
                useVersion("3.3.1")
            }
        }
    }
}

tasks.named("assemble") {
    dependsOn(":core:jar", ":1.21.1:remapJar", ":1.20.1:remapJar")
}

tasks.named("check") {
    dependsOn(":core:check", ":1.21.1:check", ":1.20.1:check")
}

tasks.named("build") {
    dependsOn(":core:build", ":1.21.1:build", ":1.20.1:build")
}
