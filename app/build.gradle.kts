import java.awt.AlphaComposite
import java.awt.Graphics2D
import java.awt.Image
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Properties
import javax.imageio.ImageIO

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
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.buildsbyaman.spendsense"
        minSdk = 29
        targetSdk = 37
        versionCode = 15
        versionName = "2.2.0"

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
    implementation(libs.play.billing)
    constraints {
        implementation("androidx.fragment:fragment:1.8.9") {
            because("Play services requests an old Fragment version incompatible with Activity Result APIs")
        }
    }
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
    abstract val logoFile: RegularFileProperty

    @get:Internal
    abstract val staleDrawableDir: DirectoryProperty

    @get:OutputFile
    abstract val backgroundXml: RegularFileProperty

    @get:OutputFile
    abstract val foregroundPng: RegularFileProperty

    @get:OutputFile
    abstract val monochromePng: RegularFileProperty

    @get:OutputFile
    abstract val shortcutPng: RegularFileProperty

    @get:OutputFile
    abstract val notificationPng: RegularFileProperty

    @TaskAction
    fun sync() {
        val staleDir = staleDrawableDir.get().asFile
        listOf(
            "ic_launcher_foreground.xml",
            "ic_launcher_monochrome.xml",
            "ic_shortcut_logo.xml",
            "ic_notification.xml",
        ).forEach { name ->
            val staleFile = File(staleDir, name)
            if (staleFile.isFile) staleFile.delete()
        }

        val source = ImageIO.read(logoFile.get().asFile)
            ?: error("Unable to read image ${logoFile.get().asFile}")
        val side = maxOf(source.width, source.height)
        val square = BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB)
        val padLeft = (side - source.width) / 2
        val padTop = (side - source.height) / 2

        for (y in 0 until side) {
            val srcY = (y - padTop).coerceIn(0, source.height - 1)
            for (x in 0 until side) {
                val srcX = (x - padLeft).coerceIn(0, source.width - 1)
                square.setRGB(x, y, source.getRGB(srcX, srcY))
            }
        }

        fun hexRgb(rgb: Int): String = String.format("#%06X", rgb and 0xFFFFFF)

        val topColor = hexRgb(square.getRGB(0, 0))
        val bottomColor = hexRgb(square.getRGB(0, side - 1))

        fun writeTextIfChanged(file: File, content: String) {
            file.parentFile?.mkdirs()
            if (!file.isFile || file.readText() != content) {
                file.writeText(content)
            }
        }

        fun writePngIfChanged(file: File, image: BufferedImage) {
            val out = ByteArrayOutputStream()
            ImageIO.write(image, "PNG", out)
            val bytes = out.toByteArray()
            file.parentFile?.mkdirs()
            if (!file.isFile || !file.readBytes().contentEquals(bytes)) {
                file.writeBytes(bytes)
            }
        }

        fun resize(image: BufferedImage, targetWidth: Int, targetHeight: Int): BufferedImage {
            val scaled = image.getScaledInstance(targetWidth, targetHeight, Image.SCALE_AREA_AVERAGING)
            val result = BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB)
            val g = result.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.drawImage(scaled, 0, 0, null)
            g.dispose()
            return result
        }

        fun clipCircle(image: BufferedImage, insetPx: Double): BufferedImage {
            val size = image.width
            val result = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
            val g: Graphics2D = result.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.fill(Ellipse2D.Double(insetPx, insetPx, size - insetPx * 2.0, size - insetPx * 2.0))
            g.composite = AlphaComposite.SrcIn
            g.drawImage(image, 0, 0, null)
            g.dispose()
            return result
        }

        writeTextIfChanged(
            backgroundXml.get().asFile,
            """
            <?xml version="1.0" encoding="utf-8"?>
            <shape xmlns:android="http://schemas.android.com/apk/res/android"
                android:shape="rectangle">
                <gradient
                    android:angle="270"
                    android:startColor="$topColor"
                    android:endColor="$bottomColor"
                    android:type="linear" />
            </shape>
            """.trimIndent() + "\n",
        )

        writePngIfChanged(foregroundPng.get().asFile, resize(square, 512, 512))
        writePngIfChanged(shortcutPng.get().asFile, clipCircle(resize(square, 192, 192), insetPx = 6.0))

        // Extract bright emblem (white coin with inner cutout) for monochrome & notification icons.
        val mask = BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB)
        val xMinAllowed = (side * 0.18).toInt()
        val xMaxAllowed = (side * 0.82).toInt()
        val yMaxAllowed = (side * 0.64).toInt()
        var maskMinX = side
        var maskMinY = side
        var maskMaxX = -1
        var maskMaxY = -1

        for (y in 0 until side) {
            val bg = square.getRGB(0, y)
            val bgRG = (((bg ushr 16) and 0xFF) + ((bg ushr 8) and 0xFF)) / 2.0
            for (x in 0 until side) {
                if (y > yMaxAllowed || x !in xMinAllowed..xMaxAllowed) continue
                val rgb = square.getRGB(x, y)
                val r = (rgb ushr 16) and 0xFF
                val g = (rgb ushr 8) and 0xFF
                val rg = (r + g) / 2.0
                val delta = rg - bgRG
                val alpha = (((delta - 36.0) / 110.0) * 255.0).toInt().coerceIn(0, 255)
                if (alpha > 0) {
                    mask.setRGB(x, y, (alpha shl 24) or 0xFFFFFF)
                    if (alpha > 48) {
                        if (x < maskMinX) maskMinX = x
                        if (y < maskMinY) maskMinY = y
                        if (x > maskMaxX) maskMaxX = x
                        if (y > maskMaxY) maskMaxY = y
                    }
                }
            }
        }

        writePngIfChanged(monochromePng.get().asFile, resize(mask, 512, 512))

        val notificationSource = if (maskMaxX > maskMinX && maskMaxY > maskMinY) {
            val emblemW = maskMaxX - maskMinX + 1
            val emblemH = maskMaxY - maskMinY + 1
            val cropSide = ((maxOf(emblemW, emblemH)) * 1.24).toInt().coerceAtLeast(1)
            val cx = (maskMinX + maskMaxX) / 2
            val cy = (maskMinY + maskMaxY) / 2
            val cropped = BufferedImage(cropSide, cropSide, BufferedImage.TYPE_INT_ARGB)
            val g = cropped.createGraphics()
            val dx = cropSide / 2 - cx
            val dy = cropSide / 2 - cy
            g.drawImage(mask, dx, dy, null)
            g.dispose()
            cropped
        } else {
            mask
        }
        writePngIfChanged(notificationPng.get().asFile, resize(notificationSource, 96, 96))
    }
}

val syncBrandLogo = tasks.register<SyncBrandLogoTask>("syncBrandLogo") {
    group = "build"
    description = "Generates Android logo drawables from brand/logo.png"
    logoFile.set(rootProject.layout.projectDirectory.file("brand/logo.png"))
    val resDrawable = layout.projectDirectory.dir("src/main/res/drawable")
    val resDrawableNodpi = layout.projectDirectory.dir("src/main/res/drawable-nodpi")
    staleDrawableDir.set(resDrawable)
    backgroundXml.set(resDrawable.file("ic_launcher_background.xml"))
    foregroundPng.set(resDrawableNodpi.file("ic_launcher_foreground.png"))
    monochromePng.set(resDrawableNodpi.file("ic_launcher_monochrome.png"))
    shortcutPng.set(resDrawableNodpi.file("ic_shortcut_logo.png"))
    notificationPng.set(resDrawableNodpi.file("ic_notification.png"))
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(syncBrandLogo)
}