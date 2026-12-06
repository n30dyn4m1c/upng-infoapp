plugins {
    alias(libs.plugins.upng.android.library)
    alias(libs.plugins.upng.android.compose)
}

android {
    namespace = "app.upnghub.core.ui"
}

dependencies {
    api(project(":core:model"))
    api(project(":core:designsystem"))
    implementation(libs.androidx.browser)
    implementation(libs.markdown.renderer.m3)
}
