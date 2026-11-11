plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "pk.gov.pbs.tds_dev"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "pk.gov.pbs.tds_dev"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    // training: no login, dummy assignments (own app id, so it installs beside production)
    // production: real login and assignments
    flavorDimensions += "mode"
    productFlavors {
        create("training") {
            dimension = "mode"
            applicationIdSuffix = ".training"
            buildConfigField("boolean", "TRAINING_MODE", "true")
        }
        create("production") {
            dimension = "mode"
            buildConfigField("boolean", "TRAINING_MODE", "false")
        }
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(project(":TDS"))
    implementation(libs.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}