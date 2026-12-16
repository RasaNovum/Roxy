import net.neoforged.moddevgradle.internal.RunGameTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.tasks.Jar
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.language.jvm.tasks.ProcessResources
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.Opcodes
import java.io.File
import java.nio.file.Path
import java.security.MessageDigest
import java.util.TreeMap
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

plugins {
    id("dev.prism")
    id("java-base")
}

group = "net.rasanovum"
version = "0.5.0-d-7"

val roxyTestWorld = providers.gradleProperty("roxyTestWorld")
val roxyGlaJar = providers.gradleProperty("roxyGlaJar").map { file(it) }

val macGlaProbe by configurations.creating
val macOsArm64Natives by configurations.creating {
    isTransitive = false
}
repositories { mavenCentral() }
dependencies {
    for (component in listOf("lwjgl", "lwjgl-opengl", "lwjgl-glfw")) {
        add(macGlaProbe.name, "org.lwjgl:$component:3.3.3")
        add(macGlaProbe.name, "org.lwjgl:$component:3.3.3:natives-macos-arm64")
    }
    add(macOsArm64Natives.name, "org.lwjgl:lwjgl-lmdb:3.3.3:natives-macos-arm64")
    add(macOsArm64Natives.name, "org.lwjgl:lwjgl-zstd:3.3.3:natives-macos-arm64")
    add(macOsArm64Natives.name, "org.rocksdb:rocksdbjni:10.2.1")
}

val generateMacGlaProbeRunner = tasks.register("generateMacGlaProbeRunner") {
    val outputDir = layout.buildDirectory.dir("macos-gla-probe/src")
    outputs.dir(outputDir)
    doLast {
        val dir = outputDir.get().asFile
        dir.mkdirs()
        dir.resolve("GlaCapabilityProbeRunner.java").writeText(
            """
            public final class GlaCapabilityProbeRunner {
                public static void main(String[] args) throws Exception {
                    Class.forName("dev.rdh.gla.GlaLoader").getMethod("load").invoke(null);
                    GlCapabilityProbe.main(args);
                }
            }
            """.trimIndent(),
            Charsets.UTF_8
        )
    }
}

val compileMacGlaProbe = tasks.register<JavaCompile>("compileMacGlaProbe") {
    dependsOn(generateMacGlaProbeRunner)
    source(fileTree("scripts/macos") { include("GlCapabilityProbe.java", "VoxyShaderProbe.java") })
    source(generateMacGlaProbeRunner.map { layout.buildDirectory.dir("macos-gla-probe/src").get() })
    classpath = macGlaProbe
    destinationDirectory.set(layout.buildDirectory.dir("macos-gla-probe/classes"))
    javaCompiler.set(project.extensions.getByType<JavaToolchainService>().compilerFor {
        languageVersion.set(JavaLanguageVersion.of(21))
    })
}

tasks.register<JavaExec>("probeMacGlaGraphics") {
    group = "verification"
    description = "Executes Voxy's graphics contract and actual shaders on macOS using GLA."
    dependsOn(compileMacGlaProbe)
    mainClass.set("GlaCapabilityProbeRunner")
    workingDir = rootDir
    jvmArgs("-XstartOnFirstThread")
    args(providers.gradleProperty("roxyVoxyJar")
        .orElse(".roxy-macos/artifacts/voxy-0.2.16-beta+1.21.11.jar").get())
    doFirst {
        check(System.getProperty("os.name").lowercase().contains("mac")
                && System.getProperty("os.arch") in listOf("aarch64", "arm64")) {
            "GLA graphics verification requires a native arm64 macOS JVM."
        }
        check(roxyGlaJar.isPresent && roxyGlaJar.get().isFile) {
            "Pass -ProxyGlaJar=/path/to/gla-*.jar to run probeMacGlaGraphics."
        }
        classpath = macGlaProbe + files(compileMacGlaProbe.flatMap { it.destinationDirectory }, roxyGlaJar.get())
    }
}

val prepareMacOsArm64Natives = tasks.register("prepareMacOsArm64Natives") {
    inputs.files(macOsArm64Natives)
    val outputDir = layout.buildDirectory.dir("roxy-macos-natives")
    outputs.dir(outputDir)

    doLast {
        data class NativeSpec(
            val sourcePrefix: String,
            val expectedSha256: String,
            val entryPath: String,
            val outputName: String
        )

        val specs = listOf(
            NativeSpec(
                "lwjgl-lmdb-3.3.3-natives-macos-arm64.jar",
                "c4d934abebe76bfbb701750022bd2469859fc9cf206e4703d4f9e09819a13485",
                "macos/arm64/org/lwjgl/lmdb/liblwjgl_lmdb.dylib",
                "roxy-lwjgl-lmdb-natives-macos-arm64.jar"
            ),
            NativeSpec(
                "lwjgl-zstd-3.3.3-natives-macos-arm64.jar",
                "ee62522e0471babc30e3c9b33c8d176e8930485f618ce7478a9f101890a83889",
                "macos/arm64/org/lwjgl/zstd/liblwjgl_zstd.dylib",
                "roxy-lwjgl-zstd-natives-macos-arm64.jar"
            ),
            NativeSpec(
                "rocksdbjni-10.2.1.jar",
                "4358a08bb96652dca35247137ec42db26e6b71f0a02633a3d7508cf2971f2f8b",
                "librocksdbjni-osx-arm64.jnilib",
                "roxy-rocksdbjni-10.2.1-natives-macos-arm64.jar"
            )
        )

        val outRoot = outputDir.get().asFile
        outRoot.deleteRecursively()
        val targetDir = outRoot.resolve("META-INF/roxy-macos-natives")
        targetDir.mkdirs()

        val resolved = macOsArm64Natives.files
        for (spec in specs) {
            val sourceFile = resolved.firstOrNull { it.name == spec.sourcePrefix }
                ?: error("Missing macOS arm64 native source artifact: ${spec.sourcePrefix}")
            val actualSha = MessageDigest.getInstance("SHA-256")
                .digest(sourceFile.readBytes())
                .joinToString("") { "%02x".format(it) }
            check(actualSha == spec.expectedSha256) {
                "SHA-256 mismatch for ${sourceFile.name}: expected ${spec.expectedSha256}, got $actualSha"
            }

            val payload = ZipFile(sourceFile).use { zip ->
                val entry = zip.getEntry(spec.entryPath)
                    ?: error("Missing entry ${spec.entryPath} in ${sourceFile.name}")
                zip.getInputStream(entry).readBytes()
            }

            val destination = targetDir.resolve(spec.outputName)
            ZipOutputStream(destination.outputStream().buffered()).use { out ->
                val entry = ZipEntry(spec.entryPath)
                entry.time = 315532800000L
                out.putNextEntry(entry)
                out.write(payload)
                out.closeEntry()
            }
        }
    }
}

prism {
    metadata {
        modId = "roxy"
        name = "Roxy"
        description = "Loads Voxy 0.2.16-beta on NeoForge, Forge, and older Fabric versions through runtime bytecode patching."
        license = "MIT"
        author("RasaNovum")
    }

    modrinthMaven()
    maven("NeoForged", "https://maven.neoforged.net/releases")
    maven("Forge", "https://maven.minecraftforge.net/")
    maven("Sinytra", "https://maven.su5ed.dev/releases")
    maven("Fabric", "https://maven.fabricmc.net/")
    maven("Terraformers", "https://maven.terraformersmc.com/releases/")
    maven("Rosetta", "https://raw.githubusercontent.com/Rasa-Novum/Rosetta_Library/maven/")

    version("1.21.11") {
        javaVersion = 21
        neoforge {
            loaderVersion = "21.11.44"

            dependencies {
                compileOnly("maven.modrinth:sodium:mc1.21.11-0.8.12-neoforge")
                runtimeOnly("maven.modrinth:sodium:mc1.21.11-0.8.12-neoforge")
                compileOnly("net.neoforged.fancymodloader:loader:4.0.42")
            }
        }
    }

    version("1.21.1") {
        javaVersion = 21
        neoforge {
            loaderVersion = "21.1.241"

            dependencies {
                compileOnly("maven.modrinth:sodium:mc1.21.1-0.8.12-neoforge")
                runtimeOnly("maven.modrinth:sodium:mc1.21.1-0.8.12-neoforge")
                compileOnly("net.neoforged.fancymodloader:loader:4.0.42")
            }
        }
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
        forge {
            loaderVersion = "47.4.28"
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
            dependencies {
                modImplementation("maven.modrinth:embeddium:AYqEbec0")
                modRuntimeOnly("maven.modrinth:oculus:Mw8aFpWF")
            }
        }
    }
}

fun Project.registerNeoForgeRuntimeMappingsTask(mcVersion: String, intermediaryConfig: Configuration) =
    tasks.register("generateRuntimeMappings") {
        dependsOn(tasks.named("createMinecraftArtifacts"))
        val outputDir = layout.buildDirectory.dir("roxy-runtime-mappings")
        val mojmapFile = rootProject.gradle.gradleUserHomeDir
            .resolve("caches/neoformruntime/artifacts/minecraft_${mcVersion}_client_mappings.txt")
        inputs.files(intermediaryConfig)
        inputs.file(mojmapFile)
        outputs.dir(outputDir)

        doLast {
            check(mojmapFile.isFile) { "Missing NeoFormRuntime client mappings: ${mojmapFile.absolutePath}" }
            val intermediaryJar = intermediaryConfig.files.firstOrNull { it.isFile }
                ?: error("Missing Fabric intermediary jar for $mcVersion")

            val mojToOfficial = HashMap<String, String>(16384)
            val officialToMojmap = HashMap<String, String>(16384)
            val mojMembers = HashMap<String, String>(131072)

            fun stripLineRange(raw: String): String {
                val firstColon = raw.indexOf(':')
                if (firstColon <= 0) return raw
                for (i in 0 until firstColon) if (!raw[i].isDigit()) return raw
                val secondColon = raw.indexOf(':', firstColon + 1)
                if (secondColon <= firstColon + 1) return raw
                for (i in (firstColon + 1) until secondColon) if (!raw[i].isDigit()) return raw
                return raw.substring(secondColon + 1).trim()
            }

            fun typeDescriptor(raw: String): String {
                var type = raw.trim().replace("...", "[]")
                var arrayDepth = 0
                while (type.endsWith("[]")) {
                    arrayDepth++
                    type = type.substring(0, type.length - 2).trim()
                }
                val generic = type.indexOf('<')
                if (generic >= 0) type = type.substring(0, generic).trim()
                val base = when (type) {
                    "byte" -> "B"
                    "char" -> "C"
                    "double" -> "D"
                    "float" -> "F"
                    "int" -> "I"
                    "long" -> "J"
                    "short" -> "S"
                    "boolean" -> "Z"
                    "void" -> "V"
                    else -> "L" + (mojToOfficial[type] ?: type).replace('.', '/') + ";"
                }
                return "[".repeat(arrayDepth) + base
            }

            fun splitTypes(input: String): List<String> {
                if (input.isBlank()) return emptyList()
                val result = ArrayList<String>()
                var depth = 0
                var start = 0
                for (i in input.indices) {
                    val c = input[i]
                    if (c == '<') depth++
                    else if (c == '>') depth--
                    else if (c == ',' && depth == 0) {
                        result.add(input.substring(start, i).trim())
                        start = i + 1
                    }
                }
                result.add(input.substring(start).trim())
                return result
            }

            fun mapDescriptorWith(descriptor: String, classMap: Map<String, String>): String {
                val sb = StringBuilder(descriptor.length)
                var i = 0
                while (i < descriptor.length) {
                    val c = descriptor[i]
                    sb.append(c)
                    if (c == 'L') {
                        val end = descriptor.indexOf(';', i + 1)
                        if (end < 0) break
                        val cls = descriptor.substring(i + 1, end)
                        sb.append(classMap[cls] ?: cls)
                        sb.append(';')
                        i = end
                    }
                    i++
                }
                return sb.toString()
            }

            val mojLines = mojmapFile.readLines(Charsets.UTF_8)
            for (line in mojLines) {
                if (line.isBlank() || line.startsWith("#") || line.startsWith(" ") || !line.endsWith(":")) continue
                val arrow = line.indexOf(" -> ")
                if (arrow <= 0) continue
                val moj = line.substring(0, arrow).trim()
                val official = line.substring(arrow + 4, line.length - 1).trim().replace('.', '/')
                mojToOfficial[moj] = official
                officialToMojmap[official] = moj.replace('.', '/')
            }

            var currentOfficial: String? = null
            for (line in mojLines) {
                if (line.isBlank() || line.startsWith("#")) continue
                if (!line.startsWith(" ") && line.endsWith(":")) {
                    val arrow = line.indexOf(" -> ")
                    if (arrow > 0) {
                        currentOfficial = line.substring(arrow + 4, line.length - 1).trim().replace('.', '/')
                        continue
                    }
                }
                val owner = currentOfficial ?: continue
                if (!line.startsWith(" ")) continue
                val arrow = line.lastIndexOf(" -> ")
                if (arrow < 0) continue
                val source = stripLineRange(line.substring(0, arrow).trim())
                val officialName = line.substring(arrow + 4).trim()
                if (officialName.isEmpty()) continue
                val open = source.indexOf('(')
                val memberName: String
                val descriptor: String
                if (open >= 0) {
                    val close = source.lastIndexOf(')')
                    val nameEnd = source.lastIndexOf(' ', open)
                    if (close < open || nameEnd < 0) continue
                    val retType = source.substring(0, nameEnd).trim()
                    memberName = source.substring(nameEnd + 1, open).trim()
                    val params = splitTypes(source.substring(open + 1, close).trim())
                    val sb = StringBuilder("(")
                    for (p in params) sb.append(typeDescriptor(p))
                    sb.append(')').append(typeDescriptor(retType))
                    descriptor = sb.toString()
                } else {
                    val space = source.lastIndexOf(' ')
                    if (space < 0) continue
                    memberName = source.substring(space + 1).trim()
                    descriptor = typeDescriptor(source.substring(0, space).trim())
                }
                mojMembers["$owner\u0000$officialName\u0000$descriptor"] = memberName
            }

            val classes = LinkedHashMap<String, String>(16384)
            val officialToIntermediary = HashMap<String, String>(16384)
            val targetToIntermediary = HashMap<String, String>(16384)
            data class TinyMember(
                val field: Boolean,
                val officialOwner: String,
                val intermediaryOwner: String,
                val officialDesc: String,
                val officialName: String,
                val intermediaryName: String
            )
            val tinyMembers = ArrayList<TinyMember>(131072)

            ZipFile(intermediaryJar).use { zip ->
                val entry = zip.getEntry("mappings/mappings.tiny")
                    ?: error("Missing mappings/mappings.tiny in ${intermediaryJar.name}")
                zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { reader ->
                    var officialOwner: String? = null
                    var intermediaryOwner: String? = null
                    reader.forEachLine { line ->
                        val parts = line.split('\t')
                        if (parts.isEmpty()) return@forEachLine
                        if ((parts[0] == "c" || parts[0] == "CLASS") && parts.size >= 3) {
                            officialOwner = parts[1]
                            intermediaryOwner = parts[2]
                            val targetOwner = officialToMojmap[parts[1]] ?: parts[1]
                            classes[parts[2]] = targetOwner
                            officialToIntermediary[parts[1]] = parts[2]
                            targetToIntermediary[targetOwner] = parts[2]
                        } else if (parts.size >= 5 && parts[0].isEmpty() && (parts[1] == "f" || parts[1] == "m")) {
                            val oOwner = officialOwner
                            val iOwner = intermediaryOwner
                            if (oOwner != null && iOwner != null) {
                                tinyMembers.add(TinyMember(parts[1] == "f", oOwner, iOwner, parts[2], parts[3], parts[4]))
                            }
                        } else if (parts.size >= 5 && (parts[0] == "FIELD" || parts[0] == "METHOD")) {
                            val owner = parts[1]
                            var oOwner = owner
                            var iOwner = officialToIntermediary[owner] ?: targetToIntermediary[owner]
                            if (iOwner == null) {
                                oOwner = mojToOfficial[owner.replace('/', '.')] ?: owner
                                iOwner = officialToIntermediary[oOwner]
                            }
                            tinyMembers.add(TinyMember(parts[0] == "FIELD", oOwner, iOwner ?: owner, parts[2], parts[3], parts[4]))
                        }
                    }
                }
            }

            val component = classes["net/minecraft/class_2561"]
            check(component == "net/minecraft/network/chat/Component") {
                "Invalid $mcVersion runtime mappings: Component mapped to $component"
            }

            val outFile = outputDir.get().file("roxy/mappings/runtime-$mcVersion.map").asFile
            outFile.parentFile.mkdirs()
            outFile.bufferedWriter(Charsets.UTF_8).use { writer ->
                for ((intermediary, target) in classes) {
                    writer.write("C\t")
                    writer.write(intermediary)
                    writer.write("\t")
                    writer.write(target)
                    writer.newLine()
                }
                for (member in tinyMembers) {
                    val intermediaryDesc = mapDescriptorWith(member.officialDesc, officialToIntermediary)
                    val targetName = mojMembers["${member.officialOwner}\u0000${member.officialName}\u0000${member.officialDesc}"]
                        ?: member.officialName
                    writer.write(if (member.field) "F\t" else "M\t")
                    writer.write(member.intermediaryOwner)
                    writer.write("\t")
                    writer.write(member.intermediaryName)
                    writer.write("\t")
                    writer.write(intermediaryDesc)
                    writer.write("\t")
                    writer.write(targetName)
                    writer.newLine()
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
            from(prepareMacOsArm64Natives)
            inputs.property("rosettaPackFormat", packFormat)
            filesMatching("pack.mcmeta") {
                expand("pack_format" to packFormat)
            }
        }

        tasks.named<Jar>("jar") {
            dependsOn(coreProject.tasks.named("classes"))
            from(coreMainOutput)
        }

        tasks.matching { it.name == "remapJar" }.configureEach {
            doLast {
                val jarFile = outputs.files.files.firstOrNull { it.isFile && it.name.endsWith(".jar") } ?: return@doLast
                val needsFix = ZipFile(jarFile).use { zip ->
                    val entry = zip.getEntry("META-INF/MANIFEST.MF") ?: return@use false
                    val text = zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).readText()
                    text.contains("Fabric-Minecraft-Version:") && !text.contains("Fabric-Minecraft-Version: $mcVersion")
                }
                if (!needsFix) return@doLast
                val temp = File(jarFile.parentFile, jarFile.name + ".tmp")
                ZipFile(jarFile).use { zip ->
                    ZipOutputStream(temp.outputStream()).use { out ->
                        val entries = zip.entries()
                        while (entries.hasMoreElements()) {
                            val entry = entries.nextElement()
                            val next = ZipEntry(entry.name)
                            if (entry.time >= 0) next.time = entry.time
                            out.putNextEntry(next)
                            if (!entry.isDirectory) {
                                if (entry.name == "META-INF/MANIFEST.MF") {
                                    val text = zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).readText()
                                    val fixed = text.replace(
                                        Regex("Fabric-Minecraft-Version: [^\\r\\n]+"),
                                        "Fabric-Minecraft-Version: $mcVersion"
                                    )
                                    out.write(fixed.toByteArray(Charsets.UTF_8))
                                } else {
                                    zip.getInputStream(entry).use { it.copyTo(out) }
                                }
                            }
                            out.closeEntry()
                        }
                    }
                }
                if (!jarFile.delete() || !temp.renameTo(jarFile)) {
                    temp.copyTo(jarFile, overwrite = true)
                    temp.delete()
                }
            }
        }
    }
}

fun Project.configureForgeRoxyTarget(mcVersion: String) {
    plugins.withId("java") {
        dependencies.add("compileOnly", "io.github.llamalad7:mixinextras-common:0.5.4")
        dependencies.add("annotationProcessor", "io.github.llamalad7:mixinextras-common:0.5.4")
        val intermediary = configurations.create("roxyIntermediary")
        val mcp = configurations.create("roxyMcp")
        val mixinExtras = configurations.create("roxyMixinExtras")
        val joml = configurations.create("roxyJoml")
        dependencies.add(intermediary.name, "net.fabricmc:intermediary:$mcVersion")
        val mcpVersion = if (mcVersion == "1.20.1") "20230612.114412" else "20220805.130853"
        dependencies.add(mcp.name, "de.oceanlabs.mcp:mcp_config:$mcVersion-$mcpVersion@zip")
        dependencies.add(mixinExtras.name, "io.github.llamalad7:mixinextras-forge:0.5.4")
        if (mcVersion == "1.19.2") {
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
        val forgeVersion = if (mcVersion == "1.20.1") "47.4.28" else "43.5.2"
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
            args("--shade-joml", joml.singleFile.absolutePath, shadedJoml.get().asFile.absolutePath)
            inputs.files(joml)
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
            dependsOn(tasks.named("createMinecraftArtifacts"), generateHierarchy)
            from(hierarchyOutput) { into("roxy/mappings") }
            from(prepareMacOsArm64Natives)
            from(rootProject.file("core/shared/src/main/resources/META-INF/licenses/roxy-macos-natives")) {
                into("META-INF/licenses/roxy-macos-natives")
            }
            from(mixinExtras) {
                into("roxy")
                rename { "mixinextras-forge.jar" }
            }
            from({ intermediary.files.map { zipTree(it) } }) {
                include("mappings/mappings.tiny")
                eachFile { path = "roxy/mappings/intermediary-$mcVersion.tiny" }
            }
            from({ mcp.files.map { zipTree(it) } }) {
                include("config/joined.tsrg")
                eachFile { path = "roxy/mappings/joined-$mcVersion.tsrg" }
            }
            from(rootProject.gradle.gradleUserHomeDir.resolve("caches/neoformruntime/artifacts/minecraft_${mcVersion}_client_mappings.txt")) {
                into("roxy/mappings")
                rename { "client-$mcVersion.txt" }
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
            dependsOn(patchRuntimeReflection, fabricStubsJar)
            if (shadeJoml != null) {
                dependsOn(shadeJoml)
                from({ zipTree(shadedJoml.get().asFile) })
            }
            exclude("net/fabricmc/**", "net/rasanovum/roxyhost/**", "net/rasanovum/roxy/client/**")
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
                    legacyClasspath.writeText(legacyClasspath.readLines()
                        .filterNot { line -> outputs.any { it.equals(file(line.trim()).absoluteFile.normalize().path, ignoreCase = true) } }
                        .joinToString(System.lineSeparator(), postfix = System.lineSeparator()))
                }
            }
        }
    }
}

project(":1.21.11") {
    evaluationDependsOn(":core")
    plugins.apply("java")
    repositories {
        maven { url = uri("https://maven.fabricmc.net/") }
    }

    val roxyIntermediary by configurations.creating
    val coreProject = rootProject.project(":core")
    val coreMainOutput = coreProject.extensions.getByType<SourceSetContainer>().getByName("main").output
    val coreFilteredDir = layout.buildDirectory.dir("roxy-core-classes")
    val prepareCoreClasses = tasks.register<Sync>("prepareCoreClasses") {
        dependsOn(coreProject.tasks.named("classes"))
        from(coreMainOutput) {
            include("net/rasanovum/roxy/loader/RoxyFramebufferResizePatch*.class")
            include("net/rasanovum/roxy/loader/RoxyVertigoIngestPatch*.class")
            include("net/rasanovum/roxy/compat/RoxyVertigoCompat*.class")
            include("net/rasanovum/roxy/loader/RoxyJomlMemory*.class")
            include("net/rasanovum/roxy/loader/RoxyMacOSGraphics*.class")
            include("net/rasanovum/roxy/core/RoxyInstanceLockPatch*.class")
            include("net/rasanovum/roxy/core/RoxyIrisSamplerPatch*.class")
            include("META-INF/licenses/roxy-macos-natives/**")
        }
        into(coreFilteredDir)
    }
    dependencies {
        add("compileOnly", files(coreFilteredDir).builtBy(prepareCoreClasses))
        add("runtimeOnly", files(coreFilteredDir).builtBy(prepareCoreClasses))
        add(roxyIntermediary.name, "net.fabricmc:intermediary:1.21.11")
    }

    afterEvaluate {
        tasks.named<Jar>("jar") {
            dependsOn(prepareCoreClasses)
            from(coreFilteredDir)
        }
        val generateRuntimeMappings = registerNeoForgeRuntimeMappingsTask("1.21.11", roxyIntermediary)
        tasks.named<ProcessResources>("processResources") {
            includeEmptyDirs = false
            from(generateRuntimeMappings)
            from(prepareMacOsArm64Natives)
        }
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
}

project(":1.21.1:neoforge") {
    evaluationDependsOn(":core")
    plugins.apply("java")
    val sodiumCompileApi by configurations.creating
    dependencies {
        add("implementation", project(":core"))
        add(sodiumCompileApi.name, "maven.modrinth:sodium:mc1.21.1-0.8.12-neoforge")
        add("testImplementation", "org.junit.jupiter:junit-jupiter:5.11.4")
        add("testRuntimeOnly", "org.junit.platform:junit-platform-launcher:1.11.4")
    }
    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        workingDir = layout.buildDirectory.get().asFile
    }
    val sodiumApiDirectory = layout.buildDirectory.dir("roxy-sodium-api")
    val extractSodiumCompileApi = tasks.register<Copy>("extractSodiumCompileApi") {
        from({ sodiumCompileApi.files.map { zipTree(it) } })
        include("META-INF/jarjar/net.caffeinemc.sodium-*-mod.jar")
        eachFile { path = "sodium-api.jar" }
        includeEmptyDirs = false
        into(sodiumApiDirectory)
    }
    repositories {
        maven { url = uri("https://maven.fabricmc.net/") }
    }

    val roxyIntermediary by configurations.creating
    dependencies {
        add(roxyIntermediary.name, "net.fabricmc:intermediary:1.21.1")
    }

    afterEvaluate {
        val sourceSets = extensions.getByType<SourceSetContainer>()
        val minecraftSources = sourceSets.getByName("main")
        sourceSets.named("test") {
            compileClasspath += minecraftSources.compileClasspath
            runtimeClasspath += minecraftSources.runtimeClasspath
        }
        val generateRuntimeMappings = registerNeoForgeRuntimeMappingsTask("1.21.1", roxyIntermediary)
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
            includeEmptyDirs = false
            from(generateRuntimeMappings)
            from(prepareEmbeddedHostClasses)
            from(prepareMacOsArm64Natives)
        }
        dependencies {
            add("compileOnly", files(sodiumApiDirectory.map { it.file("sodium-api.jar") }).builtBy(extractSodiumCompileApi))
        }
        tasks.named<JavaExec>("runClient") {
            doFirst {
                if (roxyTestWorld.isPresent) args("--quickPlaySingleplayer", roxyTestWorld.get())
                else args("--quickPlaySingleplayer", "RoxyOCLProofWorld-1.21.1")
            }
        }

        val runClient = tasks.named<JavaExec>("runClient")
        val mainSourceSet = extensions
            .getByType<SourceSetContainer>()
            .getByName("main")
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
        val coreProject = rootProject.project(":core")
        val coreMainOutput = coreProject.extensions.getByType<SourceSetContainer>().getByName("main").output
        tasks.named<Jar>("jar") {
            dependsOn(coreProject.tasks.named("classes"), fabricStubsJar)
            from(coreMainOutput)
            exclude("net/fabricmc/**")
            exclude("net/rasanovum/roxyhost/**")
            exclude("net/rasanovum/roxy/client/RoxyClientWarnings*.class")
            exclude("net/rasanovum/roxy/client/RoxyWarningScreen*.class")
            from(fabricStubsJar.map { it.archiveFile }) {
                into("META-INF/jars")
            }
        }
        val runtimeClasspath = configurations.named("runtimeClasspath")
        val prepareClientRun = tasks.named("prepareClientRun")
        val packagedLegacyClasspath = layout.buildDirectory.file("moddev/clientLegacyClasspath-packaged.txt")
        val packagedMainClassesDir = layout.buildDirectory.dir("moddev/packaged-roxy-classes")
        val packagedMainClasses = tasks.register<Sync>("copyPackagedRoxyClasses") {
            dependsOn(coreProject.tasks.named("classes"), tasks.named("classes"))
            from(coreMainOutput)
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

project(":1.21.1:fabric") {
    configureFabricRoxyTarget("1.21.1")
}

project(":1.20.1:fabric") {
    configureFabricRoxyTarget("1.20.1")
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.lwjgl") {
                useVersion("3.3.1")
            }
        }
    }
}

project(":1.20.1:forge") {
    configureForgeRoxyTarget("1.20.1")
}

project(":1.19.2") {
    configureForgeRoxyTarget("1.19.2")
}

tasks.named("assemble") {
    dependsOn(":core:jar", ":1.21.11:jar", ":1.21.1:neoforge:jar", ":1.21.1:fabric:remapJar", ":1.20.1:fabric:remapJar", ":1.20.1:forge:jar", ":1.19.2:jar")
}

tasks.named("check") {
    dependsOn(":core:check", ":1.21.11:check", ":1.21.1:neoforge:check", ":1.21.1:fabric:check", ":1.20.1:fabric:check", ":1.20.1:forge:check", ":1.19.2:check")
}

tasks.named("build") {
    dependsOn(":core:build", ":1.21.11:build", ":1.21.1:neoforge:build", ":1.21.1:fabric:build", ":1.20.1:fabric:build", ":1.20.1:forge:build", ":1.19.2:build")
}
