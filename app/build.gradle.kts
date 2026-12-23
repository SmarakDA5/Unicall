plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}
android {
    namespace = "com.smarak.unicall"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.smarak.unicall"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(project(":core:common"))
    implementation(project(":core:communication"))
    implementation(project(":core:datastore"))
    implementation(project(":core:design"))
    implementation(project(":core:permissions"))
    implementation(project(":core:rust"))
    implementation(project(":feature:dialer"))
    implementation(project(":feature:contacts"))
    implementation(project(":feature:calllog"))
    implementation(project(":feature:incall"))
}
