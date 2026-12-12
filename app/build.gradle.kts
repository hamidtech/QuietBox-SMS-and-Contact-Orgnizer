plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.androidx.room)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.kotlin.serialization)
}

val playDistribution = providers.gradleProperty("quietboxDistribution").orElse("github").map {
  require(it == "github" || it == "play") { "quietboxDistribution must be github or play." }
  it == "play"
}.get()

val previewVersion = providers.gradleProperty("quietboxPreview").map { it.toBooleanStrict() }.orElse(false).get()
val developmentVersion = providers.gradleProperty("quietboxDevelopment").map { it.toBooleanStrict() }.orElse(false).get()
require(!(previewVersion && developmentVersion) && (!(previewVersion || developmentVersion) || !playDistribution)) {
  "Select one GitHub-only candidate version."
}

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  defaultConfig {
    applicationId = "com.aistudio.quietbox.mvtqrw"
    minSdk = 24
    targetSdk = 36
    versionCode = when { developmentVersion -> 28; previewVersion -> 27; else -> 19 }
    versionName = when { developmentVersion -> "3.0.0-alpha.1"; previewVersion -> "2.9.0-rc.8"; else -> "2.8.1" }
    buildConfigField("boolean", "PLAY_DISTRIBUTION", playDistribution.toString())

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    // AI Studio supplies its own debug keystore. On clean checkouts, use Android's default.
    if (rootProject.file("debug.keystore").isFile) {
      getByName("debug") {
        storeFile = rootProject.file("debug.keystore")
      }
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      optimization {
        enable = true
      }
      proguardFiles("proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release").takeIf {
        it.storeFile?.isFile == true && it.storePassword != null && it.keyPassword != null
      }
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

room {
  schemaDirectory("$projectDir/schemas")
}

dependencies {
  implementation("com.google.re2j:re2j:1.8")
  implementation("com.airbnb.android:lottie-compose:6.7.1")
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.work)
  implementation(libs.androidx.room.runtime)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.serialization.json)
  testImplementation(libs.androidx.core)
  testImplementation(libs.junit)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation("androidx.compose.ui:ui-test-junit4")
  debugImplementation("androidx.compose.ui:ui-test-manifest")
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  androidTestImplementation(libs.kotlinx.coroutines.test)
  "ksp"(libs.androidx.room.compiler)
}
