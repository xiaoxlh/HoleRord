import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.cnwearoverlay)
    alias(libs.plugins.roborazzi)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use(::load)
}

fun localProp(key: String): String =
    (localProps.getProperty(key) ?: System.getenv(key) ?: "")
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")

fun propOrEnv(key: String): String =
    (localProps.getProperty(key) ?: System.getenv(key) ?: "").trim()

val releaseStoreFile = propOrEnv("RELEASE_STORE_FILE")
val releaseStorePassword = propOrEnv("RELEASE_STORE_PASSWORD")
val releaseKeyAlias = propOrEnv("RELEASE_KEY_ALIAS")
val releaseKeyPassword = propOrEnv("RELEASE_KEY_PASSWORD")
val hasReleaseSigning = releaseStoreFile.isNotEmpty() &&
    releaseStorePassword.isNotEmpty() &&
    releaseKeyAlias.isNotEmpty() &&
    releaseKeyPassword.isNotEmpty() &&
    file(releaseStoreFile).exists()

android {
    namespace = "com.xiaoxlh.holerord"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.xiaoxlh.holerord"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "1.0.1-preview.1"
        buildConfigField("String", "OUTLOOK_OAUTH_CLIENT_ID", "\"${localProp("OUTLOOK_OAUTH_CLIENT_ID")}\"")
        buildConfigField("String", "GMAIL_OAUTH_CLIENT_ID", "\"${localProp("GMAIL_OAUTH_CLIENT_ID")}\"")
        manifestPlaceholders["oauthRedirectScheme"] = "com.xiaoxlh.holerord"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            // Public release ships Outlook OAuth Client ID only; Gmail uses App Passwords.
            buildConfigField("String", "GMAIL_OAUTH_CLIENT_ID", "\"\"")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            manifestPlaceholders["oauthRedirectScheme"] = "com.xiaoxlh.holerord.debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.jvmArgs("--add-opens=java.base/java.nio=ALL-UNNAMED")
            }
        }
    }

    packaging {
        resources {
            excludes += listOf(
                "META-INF/NOTICE.md",
                "META-INF/LICENSE.md",
                "META-INF/NOTICE.txt",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/LICENSE",
                "META-INF/DEPENDENCIES",
                "META-INF/*.kotlin_module"
            )
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)

    // Wear Compose Material 3 (WearM3 1.7.2) - do NOT mix with legacy compose-material or mobile material3
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Direct IMAP/SMTP mail engine (no GMS/Play Services required)
    implementation(libs.android.mail)
    implementation(libs.android.activation)

    // Pure-Java QR code generator for Outlook Device Code login (no network/GMS)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
}

roborazzi {
    outputDir.set(file("src/test/snapshots"))
    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    separateOutputDirs.set(true)
}
