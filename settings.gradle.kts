dependencyResolutionManagement {
    repositories {
        maven("https://maven.kikugie.dev/snapshots")
    }

    versionCatalogs {
        create("ft") { from("dev.kikugie.fletching-table:fletching-table.catalog:0.2-SNAPSHOT") }
    }
}

pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.kikugie.dev/releases")
        maven("https://maven.kikugie.dev/snapshots")
    }
}

plugins {
    kotlin("jvm") version "2.4.20" apply false
    id("com.google.devtools.ksp") version "2.3.12" apply false
    id("dev.kikugie.stonecutter") version "0.10.1"
    id("dev.kikugie.loom-back-compat") version "0.4.4"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"

}

stonecutter {
    create(rootProject) {
        versions(
            "26.4",
            "26.3",
            "26.2",
            "26.1"
        )

        vcsVersion = "26.4"
    }
}

rootProject.name = "CreativeCraftingMenus"
