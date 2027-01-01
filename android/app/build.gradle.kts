plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}
// google-services.json comes from a GitHub secret; the app still builds and runs without it.
if (file("google-services.json").exists()) apply(plugin = "com.google.gms.google-services")

android {
    namespace = "com.jjhaonen.yemennews"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.jjhaonen.yemennews"
        minSdk = 24
        targetSdk = 35
        // Release builds take both from the git tag.
        versionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 5
        versionName = System.getenv("VERSION_NAME") ?: "0.5.1"
        resourceConfigurations += listOf("ar", "en")
        buildConfigField("String", "FEED_URL", "\"https://jjhaonen-ux.github.io/yemen-redsea-news/feed.json\"")
    }
    signingConfigs {
        create("release") {
            System.getenv("RELEASE_KEYSTORE")?.let {
                storeFile = file(it)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = "release"
                keyPassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
            }
        }
        // A fixed debug key (from a secret) lets each new test APK install over the previous one.
        getByName("debug") {
            System.getenv("DEBUG_KEYSTORE")?.takeIf { file(it).exists() }?.let {
                storeFile = file(it)
                storePassword = System.getenv("DEBUG_KEYSTORE_PASSWORD")
                keyAlias = "debug"
                keyPassword = System.getenv("DEBUG_KEYSTORE_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    val compose = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(compose)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.browser:browser:1.8.0")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-messaging")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.glance:glance-appwidget:1.1.1")
}
