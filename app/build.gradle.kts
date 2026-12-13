plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.upng.android.compose)
    alias(libs.plugins.upng.hilt)
    alias(libs.plugins.kotlin.serialization)
}

// Firebase is optional until the project exists: the Google Services and Crashlytics plugins
// are applied only when app/google-services.json is present. Without it the app builds and
// runs normally, and Crashlytics stays inactive. See docs/firebase-setup.md.
val hasFirebaseConfig = file("google-services.json").exists()
if (hasFirebaseConfig) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
    apply(plugin = libs.plugins.firebase.crashlytics.get().pluginId)
} else {
    logger.lifecycle("app/google-services.json not found: building without Firebase (see docs/firebase-setup.md)")
}

val contentBaseUrl: String = providers.gradleProperty("upng.contentBaseUrl").orNull.orEmpty()
// Where "Report a problem" sends email. Blank opens UPNG's Contact Us page instead.
val feedbackEmail: String = providers.gradleProperty("upng.feedbackEmail").orNull.orEmpty()
// Optional host of the web app (for example ict.upng.ac.pg). When set, https://<host>/guides/{slug}/
// and the other key web routes open in the app as verified Android App Links.
val webHost: String = providers.gradleProperty("upng.webHost").orNull.orEmpty()
    .removePrefix("https://").removeSuffix("/")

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
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "CONTENT_BASE_URL", "\"$contentBaseUrl\"")
        buildConfigField("String", "FEEDBACK_EMAIL", "\"$feedbackEmail\"")
        buildConfigField("boolean", "FIREBASE_CONFIGURED", hasFirebaseConfig.toString())
        buildConfigField("String", "WEB_HOST", "\"$webHost\"")
        manifestPlaceholders["webHost"] = webHost
    }

    // The App Links intent filter (src/applinks/AndroidManifest.xml) is merged only when a web
    // host is configured, so builds without one never declare an unverifiable https filter.
    if (webHost.isNotBlank()) {
        sourceSets.getByName("debug").manifest.srcFile("src/applinks/AndroidManifest.xml")
        sourceSets.getByName("release").manifest.srcFile("src/applinks/AndroidManifest.xml")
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
    implementation(project(":feature:help"))
    implementation(project(":feature:dates"))
    implementation(project(":feature:saved"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:troubleshoot"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)

    testImplementation(libs.junit)
}
