import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  id("com.android.application")
  id("org.jetbrains.kotlin.android")
  id("org.jetbrains.kotlin.plugin.serialization")
  id("com.google.devtools.ksp")
}

// The LLM gateway's address and key come from local.properties (gitignored), never from the repository.
// See local.properties.example. Without them the app builds, and analysis fails with a readable error.
val localProps = Properties().apply {
  val file = rootProject.file("local.properties")
  if (file.exists()) file.inputStream().use { load(it) }
}

android {
  namespace = "dev.gading.kaloriku"
  compileSdk = 36

  defaultConfig {
    applicationId = "dev.gading.kaloriku"
    minSdk = 26
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    buildConfigField("String", "NOUGATE_API_KEY", "\"${localProps.getProperty("nougate.key", "")}\"")
    buildConfigField("String", "NOUGATE_BASE_URL", "\"${localProps.getProperty("nougate.url", "https://llm.example.com/v1")}\"")
    buildConfigField("String", "NOUGATE_MODEL", "\"claudecode:claude-haiku-5-5\"")
  }

  buildTypes {
    debug {
      applicationIdSuffix = ".debug"
      versionNameSuffix = "-debug"
      resValue("string", "app_name", "KaloriKu Debug")
    }
    release {
      isMinifyEnabled = false
      resValue("string", "app_name", "KaloriKu")
    }
  }

  buildFeatures {
    buildConfig = true
    viewBinding = true
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  // UI tests live in sharedTest: the same Espresso tests run on the JVM (Robolectric) and on a phone.
  sourceSets {
    getByName("test").java.srcDir("src/sharedTest/java")
    getByName("androidTest").java.srcDir("src/sharedTest/java")
  }

  testOptions {
    // Espresso waits for an idle main thread; a spinner that never stops spinning would keep it waiting.
    animationsDisabled = true
    unitTests.isIncludeAndroidResources = true
    unitTests.all {
      it.systemProperty("robolectric.logging", "stdout")
      // Real bitmap decoding, so the gallery test can import an actual JPEG.
      it.systemProperty("robolectric.graphicsMode", "NATIVE")
      // The demo-photo tool (tools/DemoPhotoAnalysis) runs only when these are given.
      project.findProperty("demoPhotos")?.let { value -> it.systemProperty("kaloriku.demoPhotos", value) }
      project.findProperty("demoOut")?.let { value -> it.systemProperty("kaloriku.demoOut", value) }
    }
  }
}

kotlin {
  compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
  implementation("androidx.core:core-ktx:1.17.0")
  implementation("androidx.appcompat:appcompat:1.7.1")
  implementation("androidx.activity:activity-ktx:1.11.0")
  implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
  implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4")
  implementation("androidx.recyclerview:recyclerview:1.4.0")
  implementation("androidx.constraintlayout:constraintlayout:2.2.1")
  implementation("androidx.exifinterface:exifinterface:1.4.1")
  implementation("androidx.camera:camera-core:1.5.0")
  implementation("androidx.camera:camera-camera2:1.5.0")
  implementation("androidx.camera:camera-lifecycle:1.5.0")
  implementation("androidx.camera:camera-view:1.5.0")
  implementation("com.google.android.material:material:1.13.0")
  implementation("androidx.room:room-runtime:2.8.4")
  implementation("androidx.room:room-ktx:2.8.4")
  ksp("androidx.room:room-compiler:2.8.4")
  implementation("com.squareup.okhttp3:okhttp:4.12.0")
  implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
  implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
  implementation("io.coil-kt:coil:2.7.0")
  implementation("com.jakewharton.timber:timber:5.0.1")

  testImplementation("junit:junit:4.13.2")
  testImplementation("org.robolectric:robolectric:4.16")
  testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
  testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
  testImplementation("androidx.test:core-ktx:1.7.0")
  testImplementation("androidx.test:rules:1.7.0")
  testImplementation("androidx.test.ext:junit-ktx:1.3.0")
  testImplementation("androidx.test.espresso:espresso-core:3.7.0")
  testImplementation("androidx.test.espresso:espresso-intents:3.7.0")
  testImplementation("androidx.test.espresso:espresso-contrib:3.7.0")

  androidTestImplementation("androidx.test:core-ktx:1.7.0")
  androidTestImplementation("androidx.test:runner:1.7.0")
  androidTestImplementation("androidx.test:rules:1.7.0")
  androidTestImplementation("androidx.test.ext:junit-ktx:1.3.0")
  androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
  androidTestImplementation("androidx.test.espresso:espresso-intents:3.7.0")
  androidTestImplementation("androidx.test.espresso:espresso-contrib:3.7.0")
}
