import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun secret(prop: String, env: String): String? =
    localProps.getProperty(prop)?.takeIf { it.isNotBlank() } ?: System.getenv(env)?.takeIf { it.isNotBlank() }

android {
    namespace = "com.dellanio.easyfileexplorer"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.dellanio.easyfileexplorer"
        minSdk = 30
        targetSdk = 36
        versionCode = 6
        versionName = "1.2.0"
    }

    // Signing comes from local.properties (efe.*) or EFE_* environment variables, never from this file.
    signingConfigs {
        create("personal") {
            val sf = secret("efe.storeFile", "EFE_STORE_FILE")
            if (sf != null) {
                storeFile = file(sf)
                storePassword = secret("efe.storePassword", "EFE_STORE_PASSWORD") ?: ""
                keyAlias = secret("efe.keyAlias", "EFE_KEY_ALIAS") ?: ""
                keyPassword = secret("efe.keyPassword", "EFE_KEY_PASSWORD") ?: ""
                storeType = if (sf.endsWith(".p12")) "pkcs12" else "jks"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val cfg = signingConfigs.getByName("personal")
            if (cfg.storeFile != null) signingConfig = cfg
        }
    }

    buildFeatures { compose = true; buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    androidResources {
        generateLocaleConfig = false
    }

    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.icons.extended)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime)
    implementation(libs.coil.compose)
    implementation(libs.coil.video)
    implementation(libs.telephoto.zoomable.coil3)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    constraints {
        // Media3 pulls in Guava 33.3.1, which has GHSA-xxph-c9ww-hj94; 33.7.2 is the fixed release.
        implementation(libs.guava) { because("GHSA-xxph-c9ww-hj94 is fixed in 33.7.2-android") }
    }
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

// Lint's own tool classpath (build time only, never in the APK) pulls libraries with known CVEs:
// Guava 33.4.0, commons-lang3 3.16.0, httpclient 4.5.6, BouncyCastle 1.80. Use fixed releases.
configurations.matching { it.name == "androidLintTool" }.configureEach {
    resolutionStrategy.force(
        "com.google.guava:guava:33.8.0-android",
        "org.apache.commons:commons-lang3:3.22.0",
        "org.apache.httpcomponents:httpclient:4.5.14",
        "org.bouncycastle:bcprov-jdk18on:1.87",
        "org.bouncycastle:bcpkix-jdk18on:1.87",
        "org.bouncycastle:bcutil-jdk18on:1.87",
    )
}
