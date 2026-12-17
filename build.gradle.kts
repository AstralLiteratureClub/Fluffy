import java.net.URI
import org.gradle.api.DefaultTask
import org.gradle.api.artifacts.ExternalModuleDependency
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

plugins {
    java
    `maven-publish`
    alias(libs.plugins.lombok)
    alias(libs.plugins.paperweight.userdev)
    alias(libs.plugins.run.paper)
}

val baseVersion = providers.gradleProperty("baseVersion").get()
val isDevBuild = gradle.startParameter.taskNames.any {
    it.equals("buildDev", ignoreCase = true) || it.endsWith(":buildDev", ignoreCase = true)
}

group = providers.gradleProperty("group").get()
version = if (isDevBuild) "$baseVersion-development" else baseVersion

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(libs.versions.java.get().toInt()))
}

// Runtime libraries resolved automatically on server startup by FluffyLoader (Paper PluginLoader)
val paperLibrary = configurations.create("paperLibrary") {
    description = "Runtime libraries downloaded by FluffyLoader instead of shaded into the jar."
    isCanBeConsumed = false
    isCanBeResolved = true
}

configurations {
    compileClasspath.get().extendsFrom(paperLibrary)
    testCompileClasspath.get().extendsFrom(paperLibrary)
    testRuntimeClasspath.get().extendsFrom(paperLibrary)
}

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://oss.sonatype.org/content/repositories/snapshots/")
    maven("https://jitpack.io")
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
    maven("https://repo.lunarclient.dev") { name = "lunarclient" }
    maven("https://maven.enginehub.org/repo/")
    maven("https://maven.citizensnpcs.co/repo") { name = "citizens-repo" }
    maven("https://repo.codemc.io/repository/nms/")
}

// --- External GitHub Release Hook Downloads ---

abstract class DownloadGitHubRelease : DefaultTask() {
    @get:Input
    abstract val repo: Property<String>

    @get:Input
    abstract val tag: Property<String>

    @get:Input
    abstract val assetName: Property<String>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun download() {
        val target = outputFile.get().asFile
        target.parentFile.mkdirs()

        val url = URI.create("https://github.com/${repo.get()}/releases/download/${tag.get()}/${assetName.get()}").toURL()
        logger.lifecycle("Downloading ${assetName.get()} from $url...")
        url.openStream().use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        }
    }
}

val gsitVersion = libs.versions.gsit.get()
val downloadGSit = tasks.register<DownloadGitHubRelease>("downloadGSit") {
    group = "setup"
    repo.set("gecolay/GSit")
    tag.set(gsitVersion)
    assetName.set("GSit-$gsitVersion.jar")
    outputFile.set(layout.projectDirectory.file("libs/GSit-$gsitVersion.jar"))
}

val downloadHooks = tasks.register("downloadHooks") {
    group = "setup"
    description = "Downloads external hook jars from GitHub releases."
    dependsOn(downloadGSit)
}

// --- Dependencies ---
dependencies {
    // Paper server & NMS dev bundle
    paperweight.paperDevBundle(libs.versions.paper.dev.bundle.get())

    // Runtime libraries (automatically synced into FluffyLoader via generateLoaderDependencies)
    paperLibrary(libs.bundles.astral)
    paperLibrary(libs.bundles.cloud)
    paperLibrary(libs.bundles.jeff.media)
    paperLibrary(libs.classgraph)

//    implementation("bet.astral:messenger:2.5.1-8")

    // External server plugins (compileOnly)
    compileOnly(libs.placeholderapi)
    compileOnly(libs.worldedit.bukkit) {
        exclude(group = "com.google.guava")
        exclude(group = "com.google.code.gson")
        exclude(group = "org.apache.logging.log4j")
    }
    compileOnly(libs.worldguard.bukkit) {
        exclude(group = "com.google.guava")
        exclude(group = "com.google.code.gson")
        exclude(group = "org.apache.logging.log4j")
        exclude(group = "it.unimi.dsi")
    }
    compileOnly(libs.citizens) { isTransitive = false }
    compileOnly(libs.sentinel) { isTransitive = false }
    compileOnly(files(downloadGSit.map { it.outputFile }))
}

// --- Automatic FluffyLoader Dependency Generation ---

abstract class GenerateLoaderDependencies : DefaultTask() {
    @get:Input
    abstract val coordinates: ListProperty<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val packageDir = outputDir.get().dir("bet/astral/fluffy").asFile
        packageDir.mkdirs()

        val libsList = coordinates.get().distinct()
        val source = buildString {
            appendLine("package bet.astral.fluffy;")
            appendLine()
            appendLine("import java.util.List;")
            appendLine()
            appendLine("/**")
            appendLine(" * Auto-generated from the Gradle 'paperLibrary' configuration. Do not edit manually.")
            appendLine(" */")
            appendLine("public final class FluffyDependencies {")
            for (coord in libsList) {
                val parts = coord.split(":")
                val constName = parts[1]
                    .replace(Regex("([a-z0-9])([A-Z])"), "$1_$2")
                    .replace(Regex("[^A-Za-z0-9]+"), "_")
                    .uppercase() + "_VERSION"
                appendLine("    public static final String $constName = \"${parts[2]}\";")
            }
            appendLine()
            appendLine("    public static final List<String> LIBRARIES = List.of(")
            libsList.forEachIndexed { index, coord ->
                val suffix = if (index < libsList.lastIndex) "," else ""
                appendLine("            \"$coord\"$suffix")
            }
            appendLine("    );")
            appendLine()
            appendLine("    private FluffyDependencies() {")
            appendLine("    }")
            appendLine("}")
        }

        packageDir.resolve("FluffyDependencies.java").writeText(source)
    }
}

val generateLoaderDependencies = tasks.register<GenerateLoaderDependencies>("generateLoaderDependencies") {
    group = "build"
    description = "Generates FluffyDependencies.java from the paperLibrary configuration."
    coordinates.set(provider {
        paperLibrary.dependencies
            .withType<ExternalModuleDependency>()
            .map { dep ->
                val depVersion = requireNotNull(dep.version) {
                    "paperLibrary dependency ${dep.group}:${dep.name} is missing a version"
                }
                "${dep.group}:${dep.name}:$depVersion"
            }
    })
    outputDir.set(layout.buildDirectory.dir("generated/sources/fluffyLoader/java/main"))
}

sourceSets.named("main") {
    java.srcDir(generateLoaderDependencies)
}

// --- Packaging, Resources, Publishing & Dev Servers ---

tasks {
    compileJava {
        options.encoding = Charsets.UTF_8.name()
        dependsOn(downloadHooks)
    }

    processResources {
        val props = mapOf(
            "version" to project.version.toString(),
            "debug" to isDevBuild
        )
        inputs.properties(props)
        filteringCharset = Charsets.UTF_8.name()

        filesMatching(listOf("*.yml", "*.json")) {
            expand(props)
        }
        filesMatching("upload/config.yml") {
            filter { line ->
                line.replaceFirst(Regex("""^(\s*debug\s*:\s*)\w+"""), "$1$isDevBuild")
            }
        }
    }

    runServer {
        minecraftVersion(libs.versions.minecraft.get())
    }
}

tasks.register("buildProduction") {
    group = "build"
    description = "Assembles the production jar without suffix and debug disabled by default."
    dependsOn(tasks.assemble)
}

tasks.register("buildDev") {
    group = "build"
    description = "Assembles the development jar with -development suffix and debug enabled by default."
    dependsOn(tasks.assemble)
}

runPaper.folia.registerTask {
    minecraftVersion(libs.versions.minecraft.get())
    runDirectory(file("run-folia"))
    jvmArgs("-Xms4G", "-Xmx4G")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
        }
    }
}
