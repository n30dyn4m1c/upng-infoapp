plugins {
    alias(libs.plugins.upng.android.library)
    alias(libs.plugins.upng.android.compose)
}

android {
    namespace = "app.upnghub.core.designsystem"
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material.icons.extended)
}
