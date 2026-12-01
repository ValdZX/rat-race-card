import java.util.Properties
import org.gradle.api.provider.Provider
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.hot.reload)
    alias(libs.plugins.android.application)
    alias(libs.plugins.buildConfig)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    jvm()
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core"))
            implementation(project(":card"))
            implementation(project(":board"))
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.androidx.ui.android)
}
version = "3.5"
android {
    namespace = "ua.vald_zx.game.rat.race.card"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    compileSdkMinor = libs.versions.android.compileSdkMinor.get().toInt()

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()

        applicationId = "ua.vald_zx.game.rat.race.card.androidApp"
        versionCode = version.toString().let {
            val split = it.split(".")
            split[0].toInt() * 100 + split[1].toInt()
        }
        versionName = version.toString()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildOutputs.all {
            val variantOutputImpl =
                this as com.android.build.gradle.internal.api.BaseVariantOutputImpl
            variantOutputImpl.outputFileName = "RatRaceCard.apk"
        }
    }
    sourceSets["main"].apply {
        manifest.srcFile("src/androidMain/AndroidManifest.xml")
        res.srcDirs("src/androidMain/res")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    val localProps = Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) file.inputStream().use(::load)
    }
    fun secret(name: String): String? =
        localProps.getProperty(name)?.takeIf { it.isNotBlank() }
            ?: System.getenv(name)?.takeIf { it.isNotBlank() }

    val releaseStorePassword = secret("RELEASE_STORE_PASSWORD")
    val releaseKeyPassword = secret("RELEASE_KEY_PASSWORD")
    val releaseKeyAlias = secret("RELEASE_KEY_ALIAS") ?: "ratracecard"
    val releaseStoreFile = File(projectDir, secret("RELEASE_STORE_FILE") ?: "app.keystore")
    val hasReleaseSigning = releaseStorePassword != null &&
            releaseKeyPassword != null &&
            releaseStoreFile.exists()

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
            }
        }
    }
    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            signingConfig = signingConfigs.getByName("debug")
            manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher_debug"
            isMinifyEnabled = false
            isShrinkResources = false
        }
        getByName("release") {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher"
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

compose.desktop {
    application {
        mainClass = "MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "ua.vald_zx.game.rat.race.card"
            packageVersion = "1.0.0"
        }
    }
}

fun gitOutput(vararg args: String): Provider<String> = providers.provider {
    val value = runCatching {
        providers.exec {
            commandLine("git", *args)
            isIgnoreExitValue = true
        }.standardOutput.asText.get().trim()
    }.getOrDefault("").ifEmpty { "unknown" }
    "\"$value\""
}

buildConfig {
    // https://github.com/gmazzo/gradle-buildconfig-plugin#usage-in-kts
    packageName("ua.vald_zx.game.rat.race.card")
    val cardOnly = (project.findProperty("cardOnly") as String?)?.toBoolean() ?: false
    val localApiUrl = (project.findProperty("localApiUrl") as String?).orEmpty()
    sourceSets.maybeCreate("commonMain").apply {
        className("BuildConfig")
        buildConfigField("Boolean", "CARD_ONLY_MODE", cardOnly.toString())
        buildConfigField("String", "APP_VERSION", "\"${project.version}\"")
        buildConfigField("String", "BUILD_COMMIT", gitOutput("rev-parse", "--short", "HEAD"))
        buildConfigField("String", "BUILD_TIME", gitOutput("show", "-s", "--format=%cI", "HEAD"))
        buildConfigField("String", "LOCAL_API_URL", "\"$localApiUrl\"")
    }
}

kotlin.sourceSets.commonMain {
    kotlin.srcDir(tasks.named("generateCommonMainBuildConfigClasses"))
}

val exportDesktopRuntimeClasspath by tasks.registering {
    val jvmMain = kotlin.jvm().compilations.getByName("main")
    val runtimeClasspath = jvmMain.output.allOutputs + jvmMain.runtimeDependencyFiles
    val classpathFile = layout.buildDirectory.file("desktop-runtime-classpath.txt")
    dependsOn(runtimeClasspath)
    outputs.file(classpathFile)
    doLast {
        classpathFile.get().asFile.writeText(runtimeClasspath.files.joinToString(File.pathSeparator))
    }
}

