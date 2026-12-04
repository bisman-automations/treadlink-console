plugins {
    id("com.android.application")
}

// Release signing comes from CI secrets (see README, "Releases"). Without
// them, release builds are signed with the debug key so they still install.
val keystorePath: String? = System.getenv("TREADLINK_KEYSTORE")

android {
    namespace = "com.bismanautomations.treadlink.console"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.bismanautomations.treadlink.console"
        // Treadmill consoles run old Android releases, but Shizuku (the control
        // feature) needs API 24+. Android 6 and older consoles are not supported.
        minSdk = 24
        targetSdk = 35
        versionCode = providers.gradleProperty("treadlink.versionCode").get().toInt()
        versionName = providers.gradleProperty("treadlink.versionName").get()
    }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("TREADLINK_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("TREADLINK_KEY_ALIAS")
                keyPassword = System.getenv("TREADLINK_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        buildConfig = true
        aidl = true
    }

    // Kotlin compiles for the same JVM target (built into the plugin).
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")

    // Shizuku: run shell-level commands (taps, tablet settings) without root, for
    // the optional Home Assistant control feature. Read-only operation uses neither.
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
}
