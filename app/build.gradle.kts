plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.upng.android.compose)
    alias(libs.plugins.upng.hilt)
    alias(libs.plugins.kotlin.serialization)
}

// Firebase is optional until the project exists: the Google Services and Crashlytics plugins
// are applied only when app/google-services.json is present. Without it the app builds and
// runs normally: Crashlytics stays inactive and push notifications are switched off.
// See docs/firebase-setup.md.
val hasFirebaseConfig = file("google-services.json").exists()
if (hasFirebaseConfig) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
    apply(plugin = libs.plugins.firebase.crashlytics.get().pluginId)
} else {
    logger.lifecycle("app/google-services.json not found: building without Firebase (see docs/firebase-setup.md)")
}

val contentBaseUrl: String = providers.gradleProperty("upng.contentBaseUrl").orNull.orEmpty()

android {
    namespace = "app.upnghub"
    compileSdk {
        // Compose 1.13 requires compileSdk 37.1 or later.
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "app.upnghub"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "0.2.0"
        buildConfigField("String", "CONTENT_BASE_URL", "\"$contentBaseUrl\"")
        buildConfigField("boolean", "FIREBASE_CONFIGURED", hasFirebaseConfig.toString())
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Signing for Play is configured outside the repository (Play App Signing + upload key).
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":feature:home"))
    implementation(project(":feature:explore"))
    implementation(project(":feature:guide"))
    implementation(project(":feature:faq"))
    implementation(project(":feature:search"))
    implementation(project(":feature:surveys"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:notices"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
}
