// AI assistance was used for implementation support.
// Code used by both the Android app and the iOS app. Screens move here in stages.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinCompose)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
}

kotlin {
    android {
        namespace = "com.swent.roamigo.shared"
        compileSdk = 37
        minSdk = 28
        // Without this the library's compose resources are left out of the Android app.
        androidResources { enable = true }
        compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    // Timestamp and SignInCredential are expected classes: the libraries' own on Android, plain ones
    // on iOS.
    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }

    sourceSets {
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.common)
            // SignInCredential is Credential Manager's own class on Android.
            api(libs.androidx.credentials)
            implementation(libs.coil.compose)
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            api(libs.kotlinx.datetime)
            api(libs.jetbrains.lifecycle.viewmodel.compose)
            api(libs.jetbrains.lifecycle.runtime.compose)
            api(libs.jetbrains.navigation.compose)
            // Repository interfaces expose flows; this is the version the app already locks.
            api("org.jetbrains.kotlinx:kotlinx-coroutines-core:${libs.versions.coroutines.get()}")
        }
        // Only iOS: the Android app keeps its own image loader, so none of its locked versions move.
        iosMain.dependencies {
            implementation(libs.coil3.compose)
            implementation(libs.coil3.network.ktor)
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources { packageOfResClass = "com.swent.roamigo.shared.resources" }
