import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

// Code shared by the Android app and the iOS app (StreamWatch): logic and, step by step, the
// Compose UI (Compose Multiplatform), so both apps look and behave the same.
// iOS targets only build on macOS (GitHub runner); on Windows Gradle skips them.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    // expect/actual classes (portal building blocks per platform) without the beta warning.
    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
    android {
        namespace = "com.iptvplayer.shared"
        compileSdk = 37
        minSdk = 26
        // commonTest also runs on the JVM, so the shared logic is tested on Windows too.
        withHostTestBuilder {}
        // The shared texts (compose resources) are packed into the Android app as well.
        androidResources { enable = true }
    }
    // One XCFramework for the iOS app (device and simulator): assembleSharedReleaseXCFramework.
    val xcFramework = XCFramework("Shared")
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
            xcFramework.add(this)
        }
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.cmp.runtime)
            implementation(libs.cmp.foundation)
            implementation(libs.cmp.ui)
            implementation(libs.cmp.material3)
            api(libs.cmp.resources)
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

// The texts stay in one place: the app's strings.xml (all languages). They are copied for the
// shared code; Serbian in Latin script (b+sr+Latn) has no compose qualifier yet and is left out.
val appStrings = tasks.register<Sync>("syncAppStrings") {
    from(rootProject.file("app/src/main/res")) {
        include("values*/strings.xml")
        exclude("values-b+sr+Latn/**")
    }
    // Vector symbols (Android vector XML, which Compose Multiplatform reads as well).
    from(rootProject.file("app/src/main/res/drawable")) {
        include("*.xml")
        eachFile { if (!file.readText().contains("<vector")) exclude() }
        // Compose Multiplatform reads only literal colours, not Android colour references.
        filter { line -> line.replace("\"@android:color/white\"", "\"#FFFFFFFF\"").replace("\"@android:color/black\"", "\"#FF000000\"") }
        into("drawable")
    }
    into(layout.buildDirectory.dir("appStrings"))
}

compose.resources {
    packageOfResClass = "com.iptvplayer.shared.resources"
    publicResClass = true
    customDirectory("commonMain", layout.dir(appStrings.map { it.destinationDir }))
}
