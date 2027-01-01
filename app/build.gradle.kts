import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing: put your own keystore + key.properties (storeFile, storePassword, keyAlias, keyPassword)
// in the project root. They are not in the repository; without them the release build is signed with the
// debug key so `./gradlew assembleRelease` still works from a fresh clone.
val keyPropsFile = rootProject.file("key.properties")
val keyProps = Properties().apply {
    if (keyPropsFile.exists()) keyPropsFile.inputStream().use { load(it) }
}
val hasReleaseKey = keyPropsFile.exists() && keyProps.getProperty("storeFile") != null

android {
    namespace = "com.neondialer.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.neondialer.app"
        minSdk = 24
        targetSdk = 37
        versionCode = 20
        versionName = "1.6.0"
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        create("release") {
            if (hasReleaseKey) {
                storeFile = file(keyProps.getProperty("storeFile"))
                storePassword = keyProps.getProperty("storePassword")
                keyAlias = keyProps.getProperty("keyAlias")
                keyPassword = keyProps.getProperty("keyPassword")
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (hasReleaseKey) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        // 1.3.0: java.time (Recents day groups, Jalali dates) on Android 7.x (API 24-25).
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    androidResources {
        localeFilters += listOf("en", "fa", "de", "ar", "hi", "zh-rCN", "ko", "fr", "ja", "ur", "ps", "tr")
    }

    // In-app language switch: keep every language in the base APK when shipped as an App Bundle.
    bundle {
        language { enableSplit = false }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "DebugProbesKt.bin", "META-INF/*.version")
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "2g"
                it.systemProperty("robolectric.graphicsMode", "NATIVE")
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                it.systemProperty("roborazzi.test.record", "true")
                // CI: make failed unit tests readable (assertion message + stack) without the XML artifact
                it.testLogging {
                    events("failed")
                    exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                }
            }
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        warningsAsErrors = false
        // BidiSpoofing: lint 9.3 hangs (endless PSI walk) on Kotlin files full of Persian string literals.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi", "BidiSpoofing")
    }
}


dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("dev.chrisbanes.haze:haze-blur:2.2.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    debugImplementation("androidx.compose.ui:ui-tooling")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    testImplementation("junit:junit:4.13.2")
    testImplementation(composeBom)
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("androidx.test.ext:junit:1.3.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.81.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.81.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-junit-rule:1.81.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
// AGP's optimizeReleaseResources step silently produces no output with the
// community-built aarch64 aapt2, which would package an APK with no manifest
// or resources. If that happens, fall back to the linked (unoptimized)
// resources so packaging always gets a complete resource archive.
tasks.matching { it.name == "optimizeReleaseResources" }.configureEach {
    doLast {
        val outDirs = outputs.files.files.filter { it.isDirectory || !it.name.contains('.') }
        val linked = inputs.files.files.flatMap { f ->
            if (f.isDirectory) f.walkTopDown().filter { it.name.endsWith(".ap_") }.toList()
            else if (f.name.endsWith(".ap_")) listOf(f) else emptyList()
        }.firstOrNull()
        outDirs.forEach { dir ->
            val target = File(dir, "resources-release-optimize.ap_")
            if (!target.exists() && linked != null) {
                dir.mkdirs()
                linked.copyTo(target, overwrite = true)
                logger.lifecycle("optimizeReleaseResources produced nothing; using ${linked.name}")
            }
        }
    }
}
