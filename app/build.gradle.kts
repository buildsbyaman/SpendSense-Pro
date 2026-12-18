import java.io.File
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
        versionCode = 13
        versionName = "2.0.2"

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

abstract class SyncBrandLogoTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val svgFile: RegularFileProperty

    @get:OutputFile
    abstract val backgroundXml: RegularFileProperty

    @get:OutputFile
    abstract val foregroundXml: RegularFileProperty

    @get:OutputFile
    abstract val monochromeXml: RegularFileProperty

    @get:OutputFile
    abstract val shortcutXml: RegularFileProperty

    @get:OutputFile
    abstract val notificationXml: RegularFileProperty

    @TaskAction
    fun sync() {
        val svg = svgFile.get().asFile.readText()
        val rectTag = Regex("""<rect\b[^>]*>""").find(svg)?.value
            ?: error("Missing <rect> in ${svgFile.get().asFile}")
        val bgColor = Regex("""\bfill="([^"]+)"""").find(rectTag)?.groupValues?.get(1)
            ?: error("Missing fill on <rect> in ${svgFile.get().asFile}")
        val pathTag = Regex("""<path\b[^>]*>""").find(svg)?.value
            ?: error("Missing <path> in ${svgFile.get().asFile}")
        val fgColor = Regex("""\bfill="([^"]+)"""").find(pathTag)?.groupValues?.get(1)
            ?: error("Missing fill on <path> in ${svgFile.get().asFile}")
        val pathData = Regex("""\bd="([^"]+)"""").find(pathTag)?.groupValues?.get(1)
            ?: error("Missing d on <path> in ${svgFile.get().asFile}")

        fun writeIfChanged(file: File, content: String) {
            file.parentFile?.mkdirs()
            if (!file.isFile || file.readText() != content) {
                file.writeText(content)
            }
        }

        writeIfChanged(
            backgroundXml.get().asFile,
            """
            <?xml version="1.0" encoding="utf-8"?>
            <shape xmlns:android="http://schemas.android.com/apk/res/android"
                android:shape="rectangle">
                <solid android:color="$bgColor" />
            </shape>
            """.trimIndent() + "\n",
        )

        fun scaledForegroundVector(widthDp: Int, scale: String): String =
            """
            <?xml version="1.0" encoding="utf-8"?>
            <vector xmlns:android="http://schemas.android.com/apk/res/android"
                android:width="${widthDp}dp"
                android:height="${widthDp}dp"
                android:viewportWidth="512"
                android:viewportHeight="512">
                <group
                    android:pivotX="256"
                    android:pivotY="256"
                    android:scaleX="$scale"
                    android:scaleY="$scale">
                    <path
                        android:fillColor="$fgColor"
                        android:pathData="$pathData" />
                </group>
            </vector>
            """.trimIndent() + "\n"

        val launcherVector = scaledForegroundVector(widthDp = 108, scale = "0.78")
        writeIfChanged(foregroundXml.get().asFile, launcherVector)
        writeIfChanged(monochromeXml.get().asFile, launcherVector)
        writeIfChanged(notificationXml.get().asFile, scaledForegroundVector(widthDp = 24, scale = "1.25"))
        writeIfChanged(
            shortcutXml.get().asFile,
            """
            <?xml version="1.0" encoding="utf-8"?>
            <vector xmlns:android="http://schemas.android.com/apk/res/android"
                android:width="48dp"
                android:height="48dp"
                android:viewportWidth="512"
                android:viewportHeight="512">
                <path
                    android:fillColor="$bgColor"
                    android:pathData="M256,16 A240,240 0 1,0 256,496 A240,240 0 1,0 256,16 Z" />
                <group
                    android:pivotX="256"
                    android:pivotY="256"
                    android:scaleX="0.82"
                    android:scaleY="0.82">
                    <path
                        android:fillColor="$fgColor"
                        android:pathData="$pathData" />
                </group>
            </vector>
            """.trimIndent() + "\n",
        )
    }
}

val syncBrandLogo = tasks.register<SyncBrandLogoTask>("syncBrandLogo") {
    group = "build"
    description = "Generates Android vector logo drawables from brand/spendsense-rupee.svg"
    svgFile.set(rootProject.layout.projectDirectory.file("brand/spendsense-rupee.svg"))
    val resDrawable = layout.projectDirectory.dir("src/main/res/drawable")
    backgroundXml.set(resDrawable.file("ic_launcher_background.xml"))
    foregroundXml.set(resDrawable.file("ic_launcher_foreground.xml"))
    monochromeXml.set(resDrawable.file("ic_launcher_monochrome.xml"))
    shortcutXml.set(resDrawable.file("ic_shortcut_logo.xml"))
    notificationXml.set(resDrawable.file("ic_notification.xml"))
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(syncBrandLogo)
}