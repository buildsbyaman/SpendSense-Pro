import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystorePropertiesFile.inputStream().use { keystoreProperties.load(it) }
}

val requiredSigningProperties = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
fun signingPropertyValue(name: String): String? =
    keystoreProperties.getProperty(name)?.takeUnless { it.isBlank() || it.startsWith("REPLACE_WITH_") }
val hasCompleteReleaseSigning = requiredSigningProperties.all { signingPropertyValue(it) != null }

android {
    namespace = "com.buildsbyaman.spendsense"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.buildsbyaman.spendsense"
        minSdk = 29
        targetSdk = 37
        versionCode = 12
        versionName = "2.0.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (hasCompleteReleaseSigning) {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
            proguardFiles("proguard-rules.pro")
            ndk {
                debugSymbolLevel = "FULL"
            }
            if (hasCompleteReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

val releaseSigningTasks = setOf(
    "bundleRelease",
    "assembleRelease",
    "packageRelease",
    "packageReleaseBundle",
)
val requestedTaskNames = gradle.startParameter.taskNames.map { it.substringAfterLast(':') }

if (requestedTaskNames.any { it in releaseSigningTasks }) {
    if (!keystorePropertiesFile.exists()) {
        error("Missing keystore.properties. Copy keystore.properties.example and fill storeFile, storePassword, keyAlias, keyPassword to build a signed release.")
    }
    val missing = requiredSigningProperties.filter { signingPropertyValue(it) == null }
    if (missing.isNotEmpty()) {
        error("keystore.properties is missing usable values for: ${missing.joinToString(", ")}")
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigationevent)
    implementation(libs.androidx.navigationevent.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}