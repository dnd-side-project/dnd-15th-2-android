plugins {
    alias(libs.plugins.qello.android.application)
    alias(libs.plugins.qello.android.hilt)
    alias(libs.plugins.qello.android.coil)
    alias(libs.plugins.secrets.gradle.plugin)
    alias(libs.plugins.google.services)
    alias(libs.plugins.aboutlibraries.android)
}

android {
    namespace = "com.qello.app"

    buildFeatures {
        buildConfig = true
    }
}

secrets {
    propertiesFileName = "local.properties"
    defaultPropertiesFileName = "secrets.defaults.properties"
}

aboutLibraries {
    offlineMode = true
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":data"))
    implementation(project(":presentation"))

    implementation(libs.bundles.mapbox)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
}
