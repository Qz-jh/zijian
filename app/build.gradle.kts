plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "zijian.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "zijian.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 26
        versionName = "1.13.0"
    }

    signingConfigs {
        // release 复用 debug 签名：可与现有 debug 包同签名覆盖安装，便于直接体验 release 性能
        create("release") {
            initWith(getByName("debug"))
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            // 之前只跑 debug 包（无 R8、可调试、Compose 慢速路径），release 打开压缩与资源收缩
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    // 基线配置安装器：Compose 各库在 AAR 里自带 baseline-prof.txt，装上后由它写入
    // assets/dexopt/baseline.prof，ART 会对启动与滚动路径预编译。
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
