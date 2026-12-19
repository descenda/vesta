pluginManagement {
    repositories {
        // KSP artifacts are large and not served reliably by every mirror.
        // Pin them to a mirror that does serve them.
        maven("https://mirrors.cloud.tencent.com/nexus/repository/maven-public") {
            content { includeGroupByRegex("com\\.google\\.devtools\\.ksp.*") }
        }
        // Google's Maven repository is not reachable from every network; this
        // mirror serves the same artifacts. It is filtered to the Google-owned
        // groups so that plugins hosted on Maven Central (Kotlin, Compose) are
        // never routed through it.
        maven("https://maven.aliyun.com/repository/google") {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("androidx\\..*")
                includeGroupByRegex("com\\.google\\..*")
                excludeGroup("com.google.devtools.ksp")
            }
        }
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("androidx\\..*")
                includeGroupByRegex("com\\.google\\..*")
                excludeGroup("com.google.devtools.ksp")
            }
        }
        maven("https://maven.aliyun.com/repository/public") {
            content { excludeGroup("com.google.devtools.ksp") }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://mirrors.cloud.tencent.com/nexus/repository/maven-public") {
            content { includeGroupByRegex("com\\.google\\.devtools\\.ksp.*") }
        }
        maven("https://maven.aliyun.com/repository/google") {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("androidx\\..*")
                includeGroupByRegex("com\\.google\\..*")
                excludeGroup("com.google.devtools.ksp")
            }
        }
        maven("https://maven.aliyun.com/repository/public") {
            content { excludeGroup("com.google.devtools.ksp") }
        }
        maven("https://jitpack.io") {
            content { includeGroup("com.github.k2-fsa.sherpa-onnx") }
        }
        mavenCentral()
    }
}

rootProject.name = "vesta"
include(":composeApp")
