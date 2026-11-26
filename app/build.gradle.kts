plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.messenger"
    compileSdk = 35

    // Номер сборки GitHub Actions — каждая новая сборка получает номер версии больше прошлой
    val buildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

    defaultConfig {
        applicationId = "com.example.messenger"
        minSdk = 24
        targetSdk = 35
        versionCode = buildNumber
        versionName = "0.1.$buildNumber"
    }

    // Постоянный ключ подписи для тестовых сборок: благодаря ему каждая новая
    // версия ставится поверх старой, без удаления. Только для тестов, не для магазина.
    signingConfigs {
        getByName("debug") {
            storeFile = file("space-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        // Быстрая сборка для телефона: R8 сжимает и оптимизирует код, лишние ресурсы
        // выкидываются, отладка выключена — Compose в такой сборке работает в разы плавнее.
        // Подписана тем же тестовым ключом, поэтому ставится поверх прошлых версий.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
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
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")

    // Ставит готовые профили оптимизации Compose при установке APK — быстрее первый запуск
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")

    // Lottie — проигрывает анимацию из .tgs (Telegram-стикеры — это Lottie)
    implementation("com.airbnb.android:lottie-compose:6.5.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
