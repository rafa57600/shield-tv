import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("kotlin-android")
    id("dev.flutter.flutter-gradle-plugin")
}

val signingProperties = Properties()
val signingPropertiesFile = rootProject.file("key.properties")
if (signingPropertiesFile.exists()) {
    FileInputStream(signingPropertiesFile).use { signingProperties.load(it) }
}

android {
    namespace = "com.adblocktv.adblock_tv"
    compileSdk = flutter.compileSdkVersion
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions { jvmTarget = JavaVersion.VERSION_11.toString() }

    defaultConfig {
        applicationId = "com.adblocktv.adblock_tv"
        minSdk = 24
        targetSdk = flutter.targetSdkVersion
        versionCode = flutter.versionCode
        versionName = flutter.versionName
    }

    buildTypes {
        release {
            val storePath = signingProperties.getProperty("storeFile")
            val alias = signingProperties.getProperty("keyAlias")
            val storePassword = signingProperties.getProperty("storePassword")
            val keyPassword = signingProperties.getProperty("keyPassword")
            check(!storePath.isNullOrBlank() && !alias.isNullOrBlank() && !storePassword.isNullOrBlank() && !keyPassword.isNullOrBlank()) {
                "Missing android/key.properties. Configure a release keystore before building a release APK."
            }
            signingConfig = signingConfigs.create("release") {
                keyAlias = alias
                this.keyPassword = keyPassword
                storeFile = rootProject.file(storePath)
                this.storePassword = storePassword
            }
        }
    }
}

dependencies { testImplementation("junit:junit:4.13.2") }

dependencies { implementation(files("libs/tunnel.aar")) }

flutter { source = "../.." }
