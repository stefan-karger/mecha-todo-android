plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// package.json is the single version source (IDEA section 14): versionName is its semantic version,
// versionCode = major × 1,000,000 + minor × 1,000 + patch.
val appVersion = Regex(""""version"\s*:\s*"(\d+)\.(\d+)\.(\d+)"""")
    .find(rootProject.file("package.json").readText())
    ?: error("package.json has no x.y.z version")
val (versionMajor, versionMinor, versionPatch) = appVersion.destructured.toList().map { it.toInt() }

// Release signing comes only from the environment, which the release workflow fills from GitHub
// secrets. Without it a local release build is signed with the debug key, for smoke tests only.
val releaseKeystore = providers.environmentVariable("MECHA_KEYSTORE_FILE").orNull

android {
    namespace = "stefankarger.mechatodo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "stefankarger.mechatodo"
        minSdk = 26
        targetSdk = 37
        versionCode = versionMajor * 1_000_000 + versionMinor * 1_000 + versionPatch
        versionName = "$versionMajor.$versionMinor.$versionPatch"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = providers.environmentVariable("MECHA_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("MECHA_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("MECHA_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
            signingConfig = signingConfigs.getByName(if (releaseKeystore != null) "release" else "debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    androidResources {
        generateLocaleConfig = true
    }
    sourceSets {
        // The Web progression fixture also runs on the device, to check ART's floating point.
        getByName("androidTest").resources.directories.add("src/test/resources")
    }
    lint {
        error += "MissingTranslation"
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    kspAndroidTest(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
