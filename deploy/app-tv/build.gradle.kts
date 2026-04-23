// App TV únicamente. Propiedades ottix.*: con raíz Gradle = tv-only/ → tv-only/gradle.properties (sin mezclar con :app).
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

fun org.gradle.api.Project.ottixBootstrapBaseUrl(): String {
    val resolved = when (val p = findProperty("ottix.bootstrapBaseUrl")) {
        null -> "http://45.228.172.218"
        is String -> p.trim()
        else -> p.toString().trim()
    }
    return resolved.replace("\\", "\\\\").replace("\"", "\\\"")
}

fun org.gradle.api.Project.ottixDefaultTenantSlug(): String {
    val resolved = when (val p = findProperty("ottix.defaultTenantSlug")) {
        null -> "veloox-plus"
        is String -> p.trim()
        else -> p.toString().trim()
    }
    return resolved.replace("\\", "\\\\").replace("\"", "\\\"")
}

/** Origen del portal para rutas `/tenant-media/...`. Vacío → se deriva de [ottixBootstrapBaseUrl]. */
fun org.gradle.api.Project.ottixTenantWebOrigin(): String {
    val resolved = when (val p = findProperty("ottix.tenantWebOrigin")) {
        null -> ""
        is String -> p.trim()
        else -> p.toString().trim()
    }
    return resolved.replace("\\", "\\\\").replace("\"", "\\\"")
}

android {
    namespace = "com.ottix.tv"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.ottix.tv"
        minSdk = 24
        targetSdk = 34
        versionCode = 28
        versionName = "2.2.0"
        val bootstrap = project.ottixBootstrapBaseUrl()
        val slug = project.ottixDefaultTenantSlug()
        val tenantWebOrigin = project.ottixTenantWebOrigin()
        buildConfigField("String", "BOOTSTRAP_BASE_URL", "\"$bootstrap\"")
        buildConfigField("String", "DEFAULT_TENANT_SLUG", "\"$slug\"")
        buildConfigField("String", "TENANT_WEB_ORIGIN", "\"$tenantWebOrigin\"")

    }

    flavorDimensions += "distribution"
    productFlavors {
        // Genérico multitenant: fondo neutro OTTix (colors.xml en main).
        create("ottix") {
            dimension = "distribution"
            isDefault = true
        }
        // White-label: src/veloox/res/… — applicationIdSuffix evita caché del launcher (mismo com.ottix.tv).
        create("veloox") {
            dimension = "distribution"
            applicationIdSuffix = ".veloox"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core-network"))
    implementation(project(":data"))
    implementation(project(":domain"))

    implementation("androidx.core:core-ktx:1.10.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.2.1")
    implementation("androidx.tv:tv-foundation:1.0.0-alpha07")
    implementation("androidx.tv:tv-material:1.0.0-alpha07")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.activity:activity-compose:1.8.0")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("androidx.media3:media3-exoplayer:1.4.0")
    implementation("androidx.media3:media3-exoplayer-hls:1.4.0")
    implementation("androidx.media3:media3-ui:1.4.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.09.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}