plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
}

android {
    namespace = "com.contextos.app.data"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        minSdk = 30
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    // Room exportSchema JSON is committed for review (Fase 1) and doubles as the
    // asset source for MigrationTestHelper (Fase 3).
    sourceSets {
        getByName("test") {
            assets.srcDir("$projectDir/schemas")
        }
        getByName("androidTest") {
            assets.srcDir("$projectDir/schemas")
        }
    }

    testOptions {
        // Robolectric needs the merged resources/assets for MigrationTestHelper.
        unitTests {
            isIncludeAndroidResources = true
        }
        managedDevices {
            localDevices {
                create("api30") {
                    device = "Pixel 4"
                    apiLevel = 30
                    // ATD images are optimized for headless test runs (API 30 only).
                    systemImageSource = "aosp-atd"
                }
            }
        }
    }
}

// Exports the schema JSON into the repo for review (PLAN.md Fase 1 DoD).
room {
    schemaDirectory("$projectDir/schemas")
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:sync"))
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.sqlite)
    implementation(libs.sqlcipher.android)
    implementation(libs.kotlinx.serialization.json)

    // Robolectric tests run as JUnit4 classes on the JUnit Platform via the
    // vintage engine; kotest owns the platform for the property/spec suites.
    testImplementation(libs.kotest.runner.junit5)
    testImplementation(libs.junit4)
    testImplementation(libs.junit.vintage.engine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.kotest.assertions.core)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.kotest.assertions.core)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
