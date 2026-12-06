plugins {
    alias(libs.plugins.upng.jvm.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(libs.kotlinx.serialization.json)
    api(libs.okhttp)
    implementation(libs.javax.inject)
    implementation(libs.kotlinx.coroutines.core)
}
