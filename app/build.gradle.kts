plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.openflow.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.openflow.android"
        minSdk = 26
        targetSdk = 35
        versionCode = 13
        versionName = "0.13"
        // Whisper on-device is only practical on 64-bit phones, which keeps the APK smaller too.
        ndk { abiFilters += "arm64-v8a" }
    }

    // The permanent release key is never stored in this repository. Releases are signed in GitHub Actions
    // from encrypted secrets; on your own machine, set these variables to sign with your own key. With none
    // set, the build falls back to the debug key, which is fine for trying things out.
    val keystoreFile = System.getenv("OPENFLOW_KEYSTORE_FILE")
    signingConfigs {
        if (keystoreFile != null && file(keystoreFile).exists()) {
            create("openflow") {
                storeFile = file(keystoreFile)
                storePassword = System.getenv("OPENFLOW_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("OPENFLOW_KEY_ALIAS")
                keyPassword = System.getenv("OPENFLOW_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("openflow") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // On-device speech recognition (Apache-2.0). Fetched by scripts/fetch-sherpa-onnx.sh, not committed.
    implementation(files("libs/sherpa-onnx-2.0.1.aar"))
    testImplementation("junit:junit:4.13.2")
    // Real org.json for JVM unit tests (Android's copy is only a stub there). Test-only, not in the app.
    testImplementation("org.json:json:20240303")
}

val fetchSherpaOnnx = tasks.register<Exec>("fetchSherpaOnnx") {
    description = "Downloads the pinned sherpa-onnx library if it is missing."
    onlyIf { !file("libs/sherpa-onnx-2.0.1.aar").exists() }
    commandLine("bash", "${rootProject.projectDir}/scripts/fetch-sherpa-onnx.sh")
}
tasks.named("preBuild") { dependsOn(fetchSherpaOnnx) }
