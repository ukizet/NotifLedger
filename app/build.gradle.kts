plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val robolectricVersion = "4.11.1"
val robolectricSdkJar = "14-robolectric-10818077-i4" // what $robolectricVersion uses for SDK 34

android {
    namespace = "org.notifledger.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "org.notifledger.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Shared fakes (the in-memory journal provider) used by both the JVM
    // Robolectric tests and the instrumented tests.
    sourceSets {
        getByName("test") { java.srcDir("src/sharedTest/java") }
        getByName("androidTest") { java.srcDir("src/sharedTest/java") }
    }

    testOptions {
        unitTests {
            // Robolectric needs the merged resources and manifest.
            isIncludeAndroidResources = true
        }
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }

    signingConfigs {
        create("release") {
            // Signing material comes from env vars so no keystore or password lives in the repo.
            val keystorePath = System.getenv("RELEASE_KEYSTORE_PATH")
            if (!keystorePath.isNullOrBlank()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (!System.getenv("RELEASE_KEYSTORE_PATH").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

/**
 * Robolectric downloads its Android runtime jar through a Maven client that
 * locks a file in the user's home directory and caches into ~/.m2. The dev
 * sandbox only allows writes inside the repo, so resolve that exact jar
 * through Gradle and run Robolectric offline against it. The version has to
 * match what Robolectric [robolectricVersion] expects for SDK 34.
 */
val robolectricRuntime by configurations.creating

dependencies {
    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2024.01.00")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Activity & Lifecycle
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.7.6")

    // DataStore (for settings)
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // YAML parsing
    implementation("org.yaml:snakeyaml:2.0") {
        // Exclude unnecessary dependencies to keep APK small
        because("kotlin reflection and scripting not needed for simple YAML config files")
    }

    // Core
    implementation("androidx.core:core-ktx:1.12.0")

    // Lucide icons for Compose
    implementation("com.composables:icons-lucide-android:1.1.0")

    // JVM unit tests
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.yaml:snakeyaml:2.0")
    testImplementation("io.kotest:kotest-property:5.8.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")

    // Robolectric: Android framework classes in JVM tests
    testImplementation("org.robolectric:robolectric:$robolectricVersion")
    testImplementation("androidx.test:core-ktx:1.5.0")
    testImplementation("androidx.test.ext:junit-ktx:1.1.5")

    // Compose behavior tests (JVM under Robolectric and on-device instrumented tests)
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")

    // Instrumented tests
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test:runner:1.5.2")
    androidTestImplementation("androidx.test:rules:1.5.0")

    // Provides the ComponentActivity that createComposeRule() hosts when the
    // app under test has no launcher activity of its own.
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Robolectric's Android runtime jar, resolved by Gradle instead of by
    // Robolectric's own Maven client (see the Test task setup below).
    robolectricRuntime("org.robolectric:android-all-instrumented:$robolectricSdkJar")
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    // Robolectric intercepts FileDescriptor and reflects into java.io, which
    // JDK 17 refuses to open by default.
    jvmArgs("--add-opens=java.base/java.io=ALL-UNNAMED")

    doFirst {
        systemProperty("robolectric.offline", "true")
        systemProperty("robolectric.dependency.dir", robolectricRuntime.singleFile.parentFile.absolutePath)
    }
}
