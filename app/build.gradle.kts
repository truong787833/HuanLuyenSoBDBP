plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "vn.bdbp.huanluyenso"
    compileSdk = 34

    defaultConfig {
        applicationId = "vn.bdbp.huanluyenso"
        minSdk = 26
        targetSdk = 34
        versionCode = 29
        versionName = "1.5.3"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    flavorDimensions += "role"
    productFlavors {
        create("admin") {
            dimension = "role"
            buildConfigField("boolean", "IS_MASTER_ADMIN", "true")
            manifestPlaceholders["appLabel"] = "Huấn Luyện Số BĐBP"
        }
        create("unit") {
            dimension = "role"
            applicationIdSuffix = ".unit"
            buildConfigField("boolean", "IS_MASTER_ADMIN", "false")
            manifestPlaceholders["appLabel"] = "Huấn Luyện Số - Đơn Vị"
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.webkit:webkit:1.12.1")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("org.nanohttpd:nanohttpd:2.3.1")
    implementation("com.google.zxing:core:3.5.3")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
