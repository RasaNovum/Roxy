import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.artifacts.Configuration
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.TaskProvider
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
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

object RoxyBuildSupport {
    fun registerMacOsArm64NativesTask(
        rootProject: Project,
        macOsArm64Natives: Configuration
    ): TaskProvider<Task> {
        return rootProject.tasks.register("prepareMacOsArm64Natives") {
            inputs.files(macOsArm64Natives)
            val outputDir = rootProject.layout.buildDirectory.dir("roxy-macos-natives")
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
    }

    fun registerMacGlaProbeTasks(
        rootProject: Project,
        macGlaProbe: Configuration,
        roxyGlaJar: Provider<File>
    ) {
        val generateMacGlaProbeRunner = rootProject.tasks.register("generateMacGlaProbeRunner") {
            val outputDir = rootProject.layout.buildDirectory.dir("macos-gla-probe/src")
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

        val compileMacGlaProbe = rootProject.tasks.register("compileMacGlaProbe", JavaCompile::class.java) {
            dependsOn(generateMacGlaProbeRunner)
            source(rootProject.fileTree("scripts/macos") { include("GlCapabilityProbe.java", "VoxyShaderProbe.java") })
            source(generateMacGlaProbeRunner.map { rootProject.layout.buildDirectory.dir("macos-gla-probe/src").get() })
            classpath = macGlaProbe
            destinationDirectory.set(rootProject.layout.buildDirectory.dir("macos-gla-probe/classes"))
            javaCompiler.set(rootProject.extensions.getByType(JavaToolchainService::class.java).compilerFor {
                languageVersion.set(JavaLanguageVersion.of(21))
            })
        }

        rootProject.tasks.register("probeMacGlaGraphics", JavaExec::class.java) {
            group = "verification"
            description = "Executes Voxy's graphics contract and actual shaders on macOS using GLA."
            dependsOn(compileMacGlaProbe)
            mainClass.set("GlaCapabilityProbeRunner")
            workingDir = rootProject.rootDir
            jvmArgs("-XstartOnFirstThread")
            args(rootProject.providers.gradleProperty("roxyVoxyJar")
                .orElse(".roxy-macos/artifacts/voxy-0.2.16-beta+1.21.11.jar").get())
            doFirst {
                check(System.getProperty("os.name").lowercase().contains("mac")
                        && System.getProperty("os.arch") in listOf("aarch64", "arm64")) {
                    "GLA graphics verification requires a native arm64 macOS JVM."
                }
                check(roxyGlaJar.isPresent && roxyGlaJar.get().isFile) {
                    "Pass -ProxyGlaJar=/path/to/gla-*.jar to run probeMacGlaGraphics."
                }
                classpath = macGlaProbe + rootProject.files(
                    compileMacGlaProbe.flatMap { it.destinationDirectory },
                    roxyGlaJar.get()
                )
            }
        }
    }

    fun registerNeoForgeRuntimeMappingsTask(
        project: Project,
        mcVersion: String,
        intermediaryConfig: Configuration
    ): TaskProvider<Task> {
        return project.tasks.register("generateRuntimeMappings") {
            dependsOn(project.tasks.named("createMinecraftArtifacts"))
            val outputDir = project.layout.buildDirectory.dir("roxy-runtime-mappings")
            val mojmapFile = project.rootProject.gradle.gradleUserHomeDir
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
        val sourceSets = project.extensions.getByType(SourceSetContainer::class.java)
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

    fun registerFabricRuntimeMappingsTask(
        project: Project,
        mcVersion: String,
        generatedDir: Provider<Directory>
    ): TaskProvider<Task> {
        return project.tasks.register("generateRuntimeMappings") {
            val tinyFileProvider = project.providers.provider { findLoomTinyMappings(project, mcVersion) }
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
    }

    fun registerFabricClassHierarchyTask(
        project: Project,
        mcVersion: String,
        generatedDir: Provider<Directory>
    ): TaskProvider<Task> {
        return project.tasks.register("generateClassHierarchy") {
            val mcJarProvider = project.providers.provider { findNamedMinecraftJar(project) }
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
    }

    fun fixFabricRemapJarManifest(jarFile: File, mcVersion: String) {
        val needsFix = ZipFile(jarFile).use { zip ->
            val entry = zip.getEntry("META-INF/MANIFEST.MF") ?: return@use false
            val text = zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).readText()
            text.contains("Fabric-Minecraft-Version:") && !text.contains("Fabric-Minecraft-Version: $mcVersion")
        }
        if (!needsFix) return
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
