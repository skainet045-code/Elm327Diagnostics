import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseSigningProperties = Properties().apply {
    val propertiesFile = rootProject.file("keystore.properties")
    if (propertiesFile.isFile) propertiesFile.inputStream().use { load(it) }
}

fun releaseSigningValue(environmentName: String, propertyName: String): String? =
    System.getenv(environmentName)?.takeIf { it.isNotBlank() }
        ?: releaseSigningProperties.getProperty(propertyName)?.takeIf { it.isNotBlank() }

val releaseStorePath = releaseSigningValue("RUSTORE_KEYSTORE_PATH", "storeFile")
val releaseStorePassword = releaseSigningValue("RUSTORE_KEYSTORE_PASSWORD", "storePassword")
val releaseKeyAlias = releaseSigningValue("RUSTORE_KEY_ALIAS", "keyAlias")
val releaseKeyPassword = releaseSigningValue("RUSTORE_KEY_PASSWORD", "keyPassword")
android {
    namespace = "com.example.elmdiag"
    compileSdk = 37
    compileSdkMinor = 2
    defaultConfig {
        applicationId = "com.example.elmdiag"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "0.3.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true; buildConfig = true }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Signing is opt-in: local builds remain possible without private credentials.
            if (releaseStorePath != null && releaseStorePassword != null &&
                releaseKeyAlias != null && releaseKeyPassword != null
            ) {
                signingConfig = signingConfigs.create("releaseRuStore") {
                    storeFile = file(releaseStorePath)
                    storePassword = releaseStorePassword
                    keyAlias = releaseKeyAlias
                    keyPassword = releaseKeyPassword
                }
            }
            buildConfigField("boolean", "ENABLE_DIAGNOSTIC_LOGS", "false")
        }
        getByName("debug") {
            buildConfigField("boolean", "ENABLE_DIAGNOSTIC_LOGS", "true")
        }
    }
    // Use the canonical reference-library vectors directly in JVM unit tests.
    sourceSets.getByName("test").resources.srcDir("../library/obd2")
    sourceSets.getByName("test").resources.srcDir("../library/j1939")
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget("17")
    }
}

dependencies {
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.core:core:1.19.1")
    implementation("androidx.security:security-crypto:1.1.0")
    implementation("com.google.errorprone:error_prone_annotations:2.53.0")
    implementation("com.google.code.findbugs:jsr305:3.0.2")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.11.1")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("com.patrykandpatrick.vico:compose-m3:3.4.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("com.github.mik3y:usb-serial-for-android:3.12.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.12.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
