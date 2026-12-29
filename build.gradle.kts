plugins {
    id("dev.kikugie.loom-back-compat")
    alias(ft.plugins.default)
    alias(ft.plugins.fabric)
}

class ModData {
    val version = property("mod.version") as String
    val group = property("mod.group") as String
    val id = property("mod.id") as String
    val name = property("mod.name") as String
    val authors = property("mod.authors") as String
    val description = property("mod.description") as String
    val homepage = property("mod.homepage") as String
    val sources = property("mod.sources") as String
    val issues = property("mod.issues") as String
    val license = property("mod.license") as String
}

class ModDeps {
    val fabricLoader = property("deps.fabric_loader") as String
    val minecraft = property("deps.minecraft") as String
    val minecraftRange = property("deps.minecraft_range") as String

    val fabricApi = property("deps.fabric_api") as String
    val yacl = property("deps.yacl") as String
    val placeholderApi = property("deps.placeholder_api") as String

    val modmenu = property("deps.modmenu") as String

    val java = when {
        minecraft >= "26" -> JavaVersion.VERSION_25
        minecraft >= "1.20.6" -> JavaVersion.VERSION_21
        minecraft >= "1.18" -> JavaVersion.VERSION_17
        minecraft >= "1.17" -> JavaVersion.VERSION_16
        else -> JavaVersion.VERSION_1_8
    }
}

val mod = ModData()
val deps = ModDeps()

version = "${mod.version}+${deps.minecraft}"
base.archivesName = mod.id

loom {
    accessWidenerPath = sc.process(
        file("../../src/main/resources/${mod.id}.classtweaker"),
        "build/processed/${mod.id}.classtweaker"
    )

    runs.named("client") {
        preferGradleTask = true
        generateRunConfig = true
        ideConfigFolder
        runDirectory = file("../../run")
        jvmArguments.add("-Dmixin.debug.export=true")
    }
}

fletchingTable {
    mixins.configure(sourceSets.main) {
        mixin("${mod.id}.mixins.json") {
            env("CLIENT")
        }
    }
}

repositories {
    mavenLocal()
    maven("https://maven.isxander.dev/releases")
    maven("https://maven.terraformersmc.com/")
    maven("https://maven.nucleoid.xyz/")
}

dependencies {
    minecraft("com.mojang:minecraft:${deps.minecraft}")

    loomx.applyMojangMappings()

    modImplementation("net.fabricmc:fabric-loader:${deps.fabricLoader}")
    modApi("net.fabricmc.fabric-api:fabric-api:${deps.fabricApi}")
    modImplementation("dev.isxander:yet-another-config-lib:${deps.yacl}-fabric")
    modImplementation("eu.pb4:placeholder-api:${deps.placeholderApi}")

    modCompileOnly("com.terraformersmc:modmenu:${deps.modmenu}")
}

java {
    targetCompatibility = deps.java
    sourceCompatibility = deps.java

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(deps.java.majorVersion)
    }
}

tasks {
    processResources {
        fun inputProps(props: Map<String, Any>): Map<String, Any> {
            inputs.properties(*props.map { entry -> entry.key to entry.value }.toTypedArray() )
            return props
        }

        val props = inputProps(mapOf(
            "mod_id" to mod.id,
            "mod_name" to mod.name,
            "mod_version" to "${mod.version}+${deps.minecraft}",
            "mod_group" to mod.group,
            "mod_author" to mod.authors,
            "mod_license" to mod.license,
            "mod_description" to mod.description,
            "mod_homepage" to mod.homepage,
            "mod_sources" to mod.sources,
            "mod_issues" to mod.issues,
            "mod_author_list" to mod.authors.split(", ").joinToString("\",\""),
            "minecraft" to deps.minecraft,
            "minecraft_range" to deps.minecraftRange
        ))
        filesMatching("fabric.mod.json") { expand(props) }

        val mixinJava = "JAVA_${deps.java.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }
    }

    named("validateAccessWidener") {
        dependsOn("processResources")
    }

    register<Copy>("buildAndCollect") {
        description = "Builds the mod, then copies the jar into the root libs folder"
        group = "build"

        from(layout.buildDirectory.dir("libs"))
        include("*.jar")
        into(rootProject.layout.buildDirectory.file("libs/${mod.version}"))

        dependsOn("build")
    }

    register<Delete>("buildCollectAndClean") {
        description = "Builds the mod, then moves the jar into the root libs folder"
        group = "build"

        delete(layout.buildDirectory.dir("libs"))
        delete(layout.buildDirectory.dir("devlibs"))

        dependsOn("buildAndCollect")
    }
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "ccm_test"
        enableGameTests = false
        eula = true
    }
}
