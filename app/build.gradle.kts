import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.boooqd.app"
    minSdk = 24
    targetSdk = 36
    val resolvedVersionCode = (project.findProperty("VERSION_CODE") as? String)
      ?.toIntOrNull()
      ?: System.getenv("VERSION_CODE")?.toIntOrNull()
      ?: 1
    val resolvedVersionName = (project.findProperty("VERSION_NAME") as? String)
      ?.takeIf { it.isNotBlank() }
      ?: System.getenv("VERSION_NAME")?.takeIf { it.isNotBlank() }
      ?: "1.0"

    versionCode = resolvedVersionCode
    versionName = resolvedVersionName

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    val customWebClientId = (project.findProperty("GOOGLE_WEB_CLIENT_ID") as? String)
      ?: System.getenv("GOOGLE_WEB_CLIENT_ID")
      ?: ""
    buildConfigField(
      "String",
      "GOOGLE_WEB_CLIENT_ID_OVERRIDE",
      "\"${customWebClientId.trim().replace("\"", "\\\"")}\"",
    )

    val updateRepo = (project.findProperty("GITHUB_REPOSITORY") as? String)
      ?.takeIf { it.isNotBlank() }
      ?: System.getenv("GITHUB_REPOSITORY")?.takeIf { it.isNotBlank() }
      ?: "AmbiguityLabs/Boooqd-app"
    buildConfigField(
      "String",
      "UPDATE_REPO",
      "\"${updateRepo.trim().replace("\"", "\\\"")}\"",
    )

    val updateFeedUrl = (project.findProperty("UPDATE_FEED_URL") as? String)
      ?.takeIf { it.isNotBlank() }
      ?: System.getenv("UPDATE_FEED_URL")?.takeIf { it.isNotBlank() }
      ?: ""
    buildConfigField(
      "String",
      "UPDATE_FEED_URL",
      "\"${updateFeedUrl.trim().replace("\"", "\\\"")}\"",
    )

    val nativeAppKey = (project.findProperty("NATIVE_APP_KEY") as? String)
      ?.takeIf { it.isNotBlank() }
      ?: System.getenv("NATIVE_APP_KEY")?.takeIf { it.isNotBlank() }
      ?: run {
        val envFile = rootProject.file(".env")
        if (envFile.exists()) {
          envFile.readLines()
            .firstOrNull { it.trimStart().startsWith("NATIVE_APP_KEY=") }
            ?.substringAfter("=")
            ?.trim()
            ?.trim('"')
            ?.trim('\'')
        } else {
          null
        }
      }
      ?: ""
    buildConfigField(
      "String",
      "NATIVE_APP_KEY",
      "\"${nativeAppKey.trim().replace("\\", "\\\\").replace("\"", "\\\"")}\"",
    )
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      isShrinkResources = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
  ignoreList.add("MAX_ACTIVE_UPLOADS")
  ignoreList.add("NATIVE_APP_KEY")
  ignoreList.add("PROXY_ALLOWED_HOSTS")
  ignoreList.add("PROXY_ENFORCE")
  ignoreList.add("VITE_GOOGLE_CLIENT_ID")
  ignoreList.add("VITE_PWA_DEV")
  ignoreList.add("VITE_SUPABASE_ANON_KEY")
  ignoreList.add("VITE_SUPABASE_URL")
  ignoreList.add("VITE_TURNSTILE_SITEKEY")
  ignoreList.add("VITE_WORKER_URL")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // implementation(libs.firebase.firestore)
  // implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  implementation(libs.androidx.work.runtime.ktx)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
