import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

// Logic shared by the Android app and the iOS app (StreamWatch): pure Kotlin without UI.
// iOS targets only build on macOS (GitHub runner); on Windows Gradle skips them.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
}

kotlin {
    android {
        namespace = "com.iptvplayer.shared"
        compileSdk = 37
        minSdk = 26
        // commonTest also runs on the JVM, so the shared logic is tested on Windows too.
        withHostTestBuilder {}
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
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
