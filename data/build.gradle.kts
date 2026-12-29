plugins {
    alias(libs.plugins.qello.android.library)
    alias(libs.plugins.qello.android.hilt)
    alias(libs.plugins.qello.android.network)
    alias(libs.plugins.qello.android.dataStore)
    alias(libs.plugins.qello.android.room)
    alias(libs.plugins.qello.android.paging)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.secrets.gradle.plugin)
}

android {
    namespace = "com.qello.data"

    buildFeatures {
        buildConfig = true
    }
}

secrets {
    propertiesFileName = "local.properties"
    defaultPropertiesFileName = "secrets.defaults.properties"
}

dependencies {
    implementation(project(":domain"))

    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.aboutlibraries.core)

    testImplementation(libs.ktor.client.mock)
}
