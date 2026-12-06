plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.pictool.privacywatermark"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pictool.privacywatermark"
        minSdk = 29
        targetSdk = 34
        versionCode = 8
        versionName = "1.7"
    }

    buildTypes {
        release {
            // R8：删除无用代码并混淆，显著缩小体积
            isMinifyEnabled = true
            // 删除未被引用的资源（大量 AndroidX 多语言字符串会被清掉）
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // TODO: 正式发布前替换为自己的 release 签名配置
            signingConfig = signingConfigs.getByName("debug")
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

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/*.version"
            excludes += "/META-INF/*.kotlin_module"
            excludes += "/DebugProbesKt.bin"
            excludes += "/kotlin/**"
        }
    }

    // 本应用只有简体中文界面，只保留中文和英文资源，减少多语言资源体积
    defaultConfig {
        resourceConfigurations += listOf("zh", "en")
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.activity:activity-compose:1.8.2")

    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")

    implementation("androidx.exifinterface:exifinterface:1.3.6")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
