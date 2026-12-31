import dev.yuyuyuyuyu.composepwa.ExperimentalInjectManifest
import dev.yuyuyuyuyu.composepwa.WorkboxMode
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composePwa)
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

@OptIn(ExperimentalInjectManifest::class)
composePwa {
    workboxMode = WorkboxMode.InjectManifest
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

val pushPublicKey = providers.gradleProperty("leafarium.push.publicKey")

val generatePushConfig =
    tasks.register("generatePushConfig") {
        val publicKey = pushPublicKey
        val outputDirectory = layout.buildDirectory.dir("generated/pushConfig/kotlin")
        inputs.property("publicKey", publicKey)
        outputs.dir(outputDirectory)
        doLast {
            val file = outputDirectory.get().file("dev/yuyuyuyuyu/leafarium/PushConfig.kt").asFile
            file.parentFile.mkdirs()
            file.writeText(
                """
                |package dev.yuyuyuyuyu.leafarium
                |
                |internal object PushConfig {
                |    const val PUBLIC_KEY = "${publicKey.get()}"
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
            kotlin.srcDir(generatePushConfig)
            dependencies {
                implementation(project(":shared"))

                implementation(libs.compose.ui)
                implementation(libs.ktor.client.js)
            }
        }
    }
}
