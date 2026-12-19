// Imports must come before the plugins block in a .kts build script.
// `java.util.Properties()` cannot be written inline here: inside build.gradle.kts
// the name `java` resolves to the Java plugin extension, which shadows the
// java.* package.
import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("androidx.room")
}

// Release signing credentials, kept out of version control. If the file is
// absent (fresh clone, CI) the release build simply falls back to debug signing
// rather than failing outright.
val keystoreProperties = Properties().apply {
    val propsFile = rootProject.file("keystore.properties")
    if (propsFile.exists()) FileInputStream(propsFile).use { load(it) }
}
val hasReleaseKeystore = keystoreProperties.getProperty("storeFile") != null

// Room writes each schema version here; migrations are written against it.
room {
    schemaDirectory("$projectDir/schemas")
}

android {
    namespace = "com.devansh.cadence"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.devansh.cadence"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "2.0"
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.0")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // JSON snapshots for Drive sync
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // Google Sign-In (Credential Manager) + incremental Drive authorization
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.google.android.gms:play-services-auth:21.2.0")

    // Drive REST calls go over plain OkHttp rather than the heavyweight
    // google-api-client stack, which pulls in conflicting HTTP libraries.
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Profile photos
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Nightly Drive backup
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Real backdrop blur. Uses RenderEffect on API 31+; below that it degrades
    // to a translucent scrim automatically.
    //
    // Pinned to 1.2.2 deliberately. Later Haze releases are built against
    // Compose 1.9/1.10, which drag activity, core and navigation forward and
    // then demand AGP 8.9+ with compileSdk 36. 1.2.2 targets Compose 1.7.6,
    // matching the BOM below, and has the same hazeSource/hazeEffect API.
    // Only raise this once the AGP/compileSdk upgrade is done.
    implementation("dev.chrisbanes.haze:haze:1.2.2")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
