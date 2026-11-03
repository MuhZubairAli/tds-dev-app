pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
        maven (url = "https://jitpack.io")
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven (url = "https://jitpack.io")
    }
}

rootProject.name = "TDS Development"
include(":app")
include(":Utils")
include(":Database")
include(":FormBuilder")
include(":GeoMap")
include(":TDS")
include(":DatabaseSchemaGenerator")
project(":Utils").projectDir = File(rootDir, "modules/utils/Utils/")
project(":Database").projectDir = File(rootDir, "modules/database/Database/")
project(":FormBuilder").projectDir = File(rootDir, "modules/formBuilder/FormBuilder/")
project(":GeoMap").projectDir = File(rootDir, "modules/geoMap/GeoMap/")
project(":TDS").projectDir = File(rootDir, "modules/main/TDS/")
project(":DatabaseSchemaGenerator").projectDir = File(rootDir, "modules/schema/DatabaseSchemaGenerator/")