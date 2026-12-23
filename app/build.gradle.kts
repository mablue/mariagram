import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example"
    compileSdk = 36

    defaultConfig {
        val versionPropsFile = rootProject.file("version.properties")
        val versionProps = Properties().apply {
            if (versionPropsFile.exists()) {
                versionPropsFile.inputStream().use { load(it) }
            }
        }
        val baseMajor = versionProps.getProperty("MAJOR", "1").trim()
        val baseMinor = versionProps.getProperty("MINOR", "0").trim()
        val baseVersionCode = versionProps.getProperty("BASE_VERSION_CODE", "1").trim().toIntOrNull() ?: 1
        val resolvedVersionCode = project.findProperty("appVersionCode")?.toString()?.toIntOrNull() ?: baseVersionCode
        val resolvedVersionName = project.findProperty("appVersionName")?.toString()?.takeIf { it.isNotBlank() }
            ?: "$baseMajor.$baseMinor.0"

        applicationId = "ir.masoudsoft.mariagram"
        minSdk = 26
        targetSdk = 36
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
    }

    val isBundleTask = gradle.startParameter.taskNames.any { it.contains("bundle", ignoreCase = true) }
    val isReleaseApkTask = gradle.startParameter.taskNames.any {
        it.contains("assembleRelease", ignoreCase = true) ||
            it.contains("packageRelease", ignoreCase = true)
    }
    val abiSplitsProp = project.findProperty("enableAbiSplits")?.toString()?.toBooleanStrictOrNull()
    val enableAbiSplits = !isBundleTask && (abiSplitsProp ?: isReleaseApkTask)

    if (enableAbiSplits) {
        splits {
            abi {
                isEnable = true
                reset()
                include("armeabi-v7a", "arm64-v8a")
                isUniversalApk = false
            }
        }
    }

    val enableNativeCore = project.findProperty("enableNativeCore")?.toString()?.toBooleanStrictOrNull() ?: false
    if (enableNativeCore) {
        externalNativeBuild {
            cmake {
                path = rootProject.file("core/CMakeLists.txt")
                version = "3.22.1"
            }
        }
        defaultConfig {
            externalNativeBuild {
                cmake {
                    arguments += listOf("-DMARIAGRAM_BUILD_CLI=OFF", "-DMARIAGRAM_BUILD_TESTS=OFF")
                    cppFlags += "-std=c++17"
                }
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    // implementation(libs.androidx.navigation.compose) // Unused: custom state routing in MainActivity
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.bouncycastle.bcprov)
    implementation(libs.stream.webrtc.android)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
