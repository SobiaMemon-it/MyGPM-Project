import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val localProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) localFile.inputStream().use(::load)
}

fun localSetting(name: String): String =
    providers.gradleProperty(name).orNull
        ?: localProperties.getProperty(name)
        ?: ""

fun String.asBuildConfigValue(): String =
    "\"${replace("\\", "\\\\").replace("\"", "\\\"")}\""

android {
    namespace = "com.example.mygpmadmin"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.mygpmadmin"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        buildConfigField(
            "String",
            "MYGPM_SUPABASE_URL",
            localSetting("MYGPM_SUPABASE_URL").asBuildConfigValue()
        )
        buildConfigField(
            "String",
            "MYGPM_SUPABASE_PUBLISHABLE_KEY",
            localSetting("MYGPM_SUPABASE_PUBLISHABLE_KEY").asBuildConfigValue()
        )

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            // Credentials come from local.properties, which is gitignored. Deliberately the
            // same keystore as the student app: they ship together, so sharing one signing
            // identity means one password to protect and one certificate to trust.
            // Without this the release build was unsigned and could not be installed.
            val storePath = localSetting("MYGPM_KEYSTORE_PATH")
            if (storePath.isNotEmpty()) {
                storeFile = rootProject.file(storePath)
                storePassword = localSetting("MYGPM_KEYSTORE_PASSWORD")
                keyAlias = localSetting("MYGPM_KEY_ALIAS")
                keyPassword = localSetting("MYGPM_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            optimization {
                // Left off deliberately. kotlinx.serialization resolves serializers
                // reflectively, so shrinking would need keep rules for every @Serializable
                // type; the APK size is not worth a runtime crash class in a live
                // attendance session.
                enable = false
            }
        }
        debug {
            // Keeps the debug build installable alongside the signed release build, which
            // otherwise silently replaces it because they share an applicationId.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        disable += "PropertyEscape"
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.storage)
    implementation(libs.ktor.client.android)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.storage)
    implementation(libs.ktor.client.android)
}