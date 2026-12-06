plugins {
    alias(libs.plugins.upng.android.feature)
}

android {
    namespace = "app.upnghub.feature.notices"
}

dependencies {
    // Runtime permission request (Android 13+ notifications) and notification settings checks.
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
}
