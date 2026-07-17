plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.proxioid.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.proxioid.app"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            storeFile = file("release.keystore")
            storePassword = System.getenv("KEYSTORE_PASSWORD") ?: "proxioid123"
            keyAlias = System.getenv("KEY_ALIAS") ?: "proxioid"
            keyPassword = System.getenv("KEY_PASSWORD") ?: "proxioid123"
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    // Miuix UI
    implementation("top.yukonga.miuix.kmp:miuix-ui:0.9.3")
    // Optional: Add miuix-icons for more icons
    implementation("top.yukonga.miuix.kmp:miuix-icons:0.9.3")
    // Optional: Add miuix-blur for blur effects
    implementation("top.yukonga.miuix.kmp:miuix-blur:0.9.3")
    // Optional: Add miuix-squircle for squircle (smooth rounded corner) shapes
    implementation("top.yukonga.miuix.kmp:miuix-squircle:0.9.3")
    // Optional: Add miuix-navigation3-ui for navigation3 support
    implementation("top.yukonga.miuix.kmp:miuix-navigation3-ui:0.9.3")
    implementation("androidx.navigation3:navigation3-runtime:1.1.4")
    implementation("androidx.navigationevent:navigationevent-compose-android:1.1.2")
    // Optional: Add miuix-preference for preference components
    implementation("top.yukonga.miuix.kmp:miuix-preference:0.9.3")


    // Compose BOM
    implementation(platform("androidx.compose:compose-bom:2026.06.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")

    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")

    // Activity Compose
    implementation("androidx.activity:activity-compose:1.13.0")

    // Core
    implementation("androidx.core:core-ktx:1.19.0")

    // libsu - root shell
    implementation("com.github.topjohnwu.libsu:core:6.0.0")

    // XXPermissions - permission request framework
    implementation("com.github.getActivity:XXPermissions:28.3")

    // libxposed API 102 (compile-only — provided by LSPosed at runtime)
    compileOnly("io.github.libxposed:api:102.0.0")
    // libxposed service — needed for XposedServiceHelper
    implementation("io.github.libxposed:service:102.0.0")

    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.06.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
