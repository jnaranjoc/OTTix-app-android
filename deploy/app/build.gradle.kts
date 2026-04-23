import org.gradle.api.Project

// App móvil (:app) únicamente. ottix.* en gradle.properties de esta raíz; el APK TV vive en el proyecto tv-only/.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

/** URL mínima para el primer request (descubrimiento de tenant). `ottix.bootstrapBaseUrl` en gradle.properties. */
fun Project.ottixBootstrapBaseUrl(): String {
    val resolved = when (val p = findProperty("ottix.bootstrapBaseUrl")) {
        null -> "http://45.228.172.218"
        is String -> p.trim()
        else -> p.toString().trim()
    }
    return resolved
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
}

/**
 * Slug del tenant empaquetado en el APK. Vacío → arranque manual (pantalla tenant).
 * `ottix.defaultTenantSlug=` en gradle.properties para override.
 */
fun Project.ottixDefaultTenantSlug(): String {
    val resolved = when (val p = findProperty("ottix.defaultTenantSlug")) {
        null -> "veloox-plus"
        is String -> p.trim()
        else -> p.toString().trim()
    }
    return resolved
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
}

/** Host HTTPS de los enlaces del correo de recuperación (App Links). Vacío → placeholder que no abrirá la app hasta configurar. */
fun Project.ottixPasswordResetLinkHost(): String {
    val resolved = when (val p = findProperty("ottix.passwordResetLinkHost")) {
        null -> ""
        is String -> p.trim()
        else -> p.toString().trim()
    }
    return resolved
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
}

/** Origen del portal (scheme://host:port) para `/tenant-media/...`. Vacío → se deriva de bootstrap. `ottix.tenantWebOrigin` en gradle.properties. */
fun Project.ottixTenantWebOrigin(): String {
    val resolved = when (val p = findProperty("ottix.tenantWebOrigin")) {
        null -> ""
        is String -> p.trim()
        else -> p.toString().trim()
    }
    return resolved
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
}

android {
    namespace = "com.ottix.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.ottix.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 28
        versionName = "1.2.8"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Login manual: sin autocompletar ni auto-envío (solo usuario y contraseña).
        buildConfigField("String", "DEFAULT_LOGIN_EMAIL", "\"\"")
        buildConfigField("String", "DEFAULT_LOGIN_PASSWORD", "\"\"")
    }

    buildTypes {
        debug {
            val bootstrap = project.ottixBootstrapBaseUrl()
            val slug = project.ottixDefaultTenantSlug()
            val passResetHost = project.ottixPasswordResetLinkHost()
            val tenantWebOrigin = project.ottixTenantWebOrigin()
            buildConfigField("String", "BOOTSTRAP_BASE_URL", "\"$bootstrap\"")
            // Alias documental: la base API efectiva tras bootstrap está en AppConfigStore.
            buildConfigField("String", "BASE_URL", "\"$bootstrap\"")
            buildConfigField("String", "DEFAULT_TENANT_SLUG", "\"$slug\"")
            // Compat pruebas existentes
            buildConfigField("String", "QA_AUTO_TENANT_SLUG", "\"$slug\"")
            buildConfigField("String", "PASSWORD_RESET_LINK_HOST", "\"$passResetHost\"")
            buildConfigField("String", "TENANT_WEB_ORIGIN", "\"$tenantWebOrigin\"")
            manifestPlaceholders["PASSWORD_RESET_LINK_HOST"] =
                if (passResetHost.isNotBlank()) passResetHost else "deeplink-placeholder.invalid"
        }
        release {
            isMinifyEnabled = false
            val bootstrap = project.ottixBootstrapBaseUrl()
            val slug = project.ottixDefaultTenantSlug()
            val passResetHost = project.ottixPasswordResetLinkHost()
            val tenantWebOrigin = project.ottixTenantWebOrigin()
            buildConfigField("String", "BOOTSTRAP_BASE_URL", "\"$bootstrap\"")
            buildConfigField("String", "BASE_URL", "\"$bootstrap\"")
            buildConfigField("String", "DEFAULT_TENANT_SLUG", "\"$slug\"")
            buildConfigField("String", "QA_AUTO_TENANT_SLUG", "\"$slug\"")
            buildConfigField("String", "PASSWORD_RESET_LINK_HOST", "\"$passResetHost\"")
            buildConfigField("String", "TENANT_WEB_ORIGIN", "\"$tenantWebOrigin\"")
            manifestPlaceholders["PASSWORD_RESET_LINK_HOST"] =
                if (passResetHost.isNotBlank()) passResetHost else "deeplink-placeholder.invalid"
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":core-network"))
    implementation(project(":core-ui-theme"))
    implementation(project(":data"))
    implementation(project(":domain"))
    implementation(project(":presentation"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:tenant"))
    implementation(project(":feature:home"))
    implementation(project(":feature:live"))
    implementation(project(":feature:favorites"))
    implementation(project(":feature:account"))

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.compose.material3:material3:1.2.1")
    implementation("androidx.compose.ui:ui:1.6.8")
    implementation("androidx.compose.ui:ui-tooling-preview:1.6.8")
    debugImplementation("androidx.compose.ui:ui-tooling:1.6.8")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
}
