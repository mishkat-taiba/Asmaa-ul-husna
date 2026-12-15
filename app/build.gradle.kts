plugins {
    id("com.android.application")
}

android {
    namespace = "com.hameduddin.asmaulhusna"
    compileSdk = 36

    defaultConfig {
        // The Play Store app ID. It is PERMANENT after the first upload to Google Play,
        // so set your final choice here before that (e.g. "com.yourchannel.asmaulhusna").
        applicationId = "com.hameduddin.asmaulhusna"
        minSdk = 26
        targetSdk = 36
        // Increase versionCode by 1 for every upload to Google Play.
        versionCode = 62
        versionName = "2.9.14"
    }

    // The release (Play Store) build is signed with your upload key.
    // The key and passwords come from GitHub secrets, never from files in the project.
    val keystorePath = System.getenv("UPLOAD_KEYSTORE_PATH")
    signingConfigs {
        // Fixed key for TEST builds only, so each new test version installs over the last one.
        // (Play Store builds use your private upload key below.)
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (keystorePath != null) {
            create("upload") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("UPLOAD_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystorePath != null) signingConfig = signingConfigs.getByName("upload")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = false
        textReport = true
        textOutput = file("build/reports/lint-results.txt")
    }
}

dependencies {
    // Unit tests only (app/src/test). Nothing is added to the app itself.
    testImplementation("junit:junit:4.13.2")
}
