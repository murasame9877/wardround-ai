import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

// ============ 从 local.properties 读取 API Keys（不入 git） ============
// local.properties 受 .gitignore 保护，真实密钥不会推送到任何仓库。
// 缺失字段使用空字符串作为兜底（运行期会因鉴权失败而走降级分支）。
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun prop(key: String): String = localProps.getProperty(key, "").trim()

android {
    namespace = "com.example.wardround"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.wardround"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "0.3.0"

        // 由 local.properties 注入的密钥（构建期固化到 BuildConfig.java）
        buildConfigField("String", "DEEPSEEK_API_KEY", "\"${prop("DEEPSEEK_API_KEY")}\"")
        buildConfigField("String", "VIAIM_API_KEY",    "\"${prop("VIAIM_API_KEY")}\"")
        buildConfigField("String", "VIAIM_APP_KEY",    "\"${prop("VIAIM_APP_KEY")}\"")
        // 讯飞云端 ASR（语音听写）—— 独立于耳机 SDK，用于手机麦克风录音时的实时转写
        buildConfigField("String", "IFLYTEK_ASR_APP_ID",     "\"${prop("IFLYTEK_ASR_APP_ID")}\"")
        buildConfigField("String", "IFLYTEK_ASR_API_KEY",    "\"${prop("IFLYTEK_ASR_API_KEY")}\"")
        buildConfigField("String", "IFLYTEK_ASR_API_SECRET", "\"${prop("IFLYTEK_ASR_API_SECRET")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        // 启用 BuildConfig 生成（AGP 8+ 默认关闭）
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

    androidResources {
        noCompress += listOf("tflite", "onnx")
    }
}

dependencies {
    // SDK
    implementation(files("libs/VisionHeadsetOpen-v1.1.0.aar"))
    implementation(files("libs/SparkChain.aar"))
    implementation(files("libs/Codec.aar"))

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    debugImplementation(libs.compose.ui.tooling)

    // Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    // Navigation
    implementation(libs.navigation.compose)

    // Lifecycle
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Viaim SDK dependencies
    implementation(libs.okhttp)
    implementation(libs.rxjava2)
    implementation(libs.rxandroid)

    // TFLite (YAMNet)
    implementation(libs.tflite)

    // ONNX Runtime for emotion2vec
    implementation(libs.onnxruntime.android)
    implementation(libs.rxandroidble)
    implementation(libs.gson)
    implementation(libs.jna) {
        artifact { type = "aar" }
    }
}