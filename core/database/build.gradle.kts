plugins {
    alias(libs.plugins.upng.android.library)
    alias(libs.plugins.upng.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "app.upnghub.core.database"
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    api(libs.androidx.room.runtime)
    api(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
}
