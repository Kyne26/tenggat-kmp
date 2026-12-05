import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

// Kunci penandatangan rilis: dari keystore.properties (lokal) atau variabel lingkungan (CI).
val ks = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun sign(key: String, env: String): String? = ks.getProperty(key) ?: System.getenv(env)

kotlin {
    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_11) }
    }
    // Mac Intel: tambahkan juga iosX64()
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
        }
        commonMain.dependencies {
        implementation(compose.runtime)
        implementation(compose.foundation)
        implementation(compose.material3)
        implementation(compose.materialIconsExtended)   // <- tambah ini
        implementation(compose.ui)
        implementation(libs.kotlinx.serialization.json)
        implementation(libs.multiplatform.settings.no.arg)
        }
    }
}

android {
    namespace = "id.tenggat.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "id.tenggat.app"
        minSdk = 26 // ikon adaptif & kanal notifikasi tanpa cabang khusus; mencakup >95% perangkat
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
    signingConfigs {
        create("release") {
            sign("storeFile", "KS_FILE")?.let { storeFile = rootProject.file(it) }
            storePassword = sign("storePassword", "KS_PASSWORD")
            keyAlias = sign("keyAlias", "KS_ALIAS")
            keyPassword = sign("keyPassword", "KS_KEY_PASSWORD")
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // tanpa kunci rilis, build tetap jalan (untuk tes) tetapi APK-nya tidak ditandatangani rilis
            if (sign("storeFile", "KS_FILE") != null) signingConfig = signingConfigs.getByName("release")
        }
        // "fast": secepat rilis (R8 aktif, tanpa debug) tapi ditandatangani kunci debug, jadi bisa dipasang tanpa keystore.
        // Dipakai untuk merasakan kecepatan asli aplikasi di emulator/HP: ./gradlew :composeApp:installFast
        create("fast") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}