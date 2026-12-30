import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.dagger.hilt)
    alias(libs.plugins.devtools.ksp)
    alias(libs.plugins.androidx.room)
}

val authDiagnostics = providers.gradleProperty("sloukaAuthDiagnostics")
    .map { it.toBooleanStrict() }
    .orElse(false)

val apiDiagnostics = providers.gradleProperty("sloukaApiDiagnostics")
    .map { it.toBooleanStrict() }
    .orElse(false)

val debugApiBaseUrl = providers.gradleProperty("sloukaDebugApiBaseUrl").orNull

android {
    namespace = "com.slouka.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.slouka.app"
        minSdk = 23
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        buildConfigField("boolean", "AUTH_DIAGNOSTICS", "false")
        buildConfigField("boolean", "API_DIAGNOSTICS", "false")
        buildConfigField("String", "DEBUG_API_BASE_URL", "\"\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            if (debugApiBaseUrl != null) {
                require(Regex("""https?://(localhost|127\.0\.0\.1|10\.0\.2\.2)(:[0-9]{1,5})?/api/v1/""").matches(debugApiBaseUrl) &&
                    URI(debugApiBaseUrl).port.let { it == -1 || it in 1..65535 }) {
                    "Use a local API URL, e.g. http://10.0.2.2:8000/api/v1/"
                }
                // A local install must never reuse a session from the hosted API.
                applicationIdSuffix = ".local"
                buildConfigField("String", "DEBUG_API_BASE_URL", "\"$debugApiBaseUrl\"")
            }
        }
        release {
            buildConfigField("boolean", "AUTH_DIAGNOSTICS", authDiagnostics.get().toString())
            buildConfigField("boolean", "API_DIAGNOSTICS", apiDiagnostics.get().toString())
            proguardFiles("proguard-rules.pro")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }

        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }

    sourceSets.getByName("androidTest").assets.directories.add("$projectDir/schemas")
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.window.core)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.icons)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.hilt.android)
    implementation(libs.androidx.hilt.navigation)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    implementation(libs.squareup.retrofit)
    implementation(libs.squareup.retrofit.serialization)
    implementation(libs.kotlinx.serialization.json)

    ksp(libs.androidx.hilt.compiler)
    ksp(libs.androidx.room.compiler)
    ksp(libs.androidx.hilt.work.compiler)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
