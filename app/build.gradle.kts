import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.cnwearoverlay)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use(::load)
}

fun localProp(key: String): String =
    (localProps.getProperty(key) ?: "").replace("\\", "\\\\").replace("\"", "\\\"")

android {
    namespace = "com.xiaoxlh.holerord"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.xiaoxlh.holerord"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "OUTLOOK_OAUTH_CLIENT_ID", "\"${localProp("OUTLOOK_OAUTH_CLIENT_ID")}\"")
        buildConfigField("String", "GMAIL_OAUTH_CLIENT_ID", "\"${localProp("GMAIL_OAUTH_CLIENT_ID")}\"")
        manifestPlaceholders["oauthRedirectScheme"] = "com.xiaoxlh.holerord"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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

    testImplementation(libs.junit)
}
