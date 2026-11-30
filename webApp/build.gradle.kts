import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

ktlint {
    version = libs.versions.ktlintCli.get()
    filter {
        val buildPath =
            layout.buildDirectory
                .get()
                .asFile
                .toPath()
        exclude { it.file.toPath().startsWith(buildPath) }
    }
}

detekt {
    source.setFrom("src")
    buildUponDefaultConfig = true
    config.setFrom(rootProject.files("config/detekt/detekt.yml"))
}

val supabaseUrl = providers.gradleProperty("leafarium.supabase.url")
val supabasePublishableKey = providers.gradleProperty("leafarium.supabase.publishableKey")

val generateSupabaseConfig by tasks.registering {
    val url = supabaseUrl
    val publishableKey = supabasePublishableKey
    val outputDirectory = layout.buildDirectory.dir("generated/supabaseConfig/kotlin")
    inputs.property("url", url)
    inputs.property("publishableKey", publishableKey)
    outputs.dir(outputDirectory)
    doLast {
        val file = outputDirectory.get().file("dev/yuyuyuyuyu/leafarium/SupabaseConfig.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package dev.yuyuyuyuyu.leafarium
            |
            |internal object SupabaseConfig {
            |    const val URL = "${url.get()}"
            |    const val PUBLISHABLE_KEY = "${publishableKey.get()}"
            |}
            |
            """.trimMargin(),
        )
    }
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        wasmJsMain {
            kotlin.srcDir(generateSupabaseConfig)
            dependencies {
                implementation(project(":shared"))

                implementation(libs.compose.ui)
                implementation(libs.ktor.client.js)
            }
        }
    }
}
