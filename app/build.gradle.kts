import java.io.FileInputStream
import java.io.IOException
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.android)
}


android {
  namespace = "com.example.credmancoffee"
  compileSdk {
    version = release(36)
  }

  defaultConfig {
    applicationId = "com.example.credmancoffee"
    minSdk = 35
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }
  kotlinOptions {
    jvmTarget = "21"
  }
  buildToolsVersion = "35.0.0"
}

dependencies {
  val properties = Properties()

// Get the local.properties file from the root project
  val propertiesFile: File = rootProject.file("local.properties")

// Load the properties from the file if it exists
  if (propertiesFile.exists()) {
    try {
      FileInputStream(propertiesFile).use { fis ->
        properties.load(fis)
      }
      // Now you can use the properties object, e.g.:
      // val someValue = properties.getProperty("some_key")
      println("Successfully loaded properties from ${propertiesFile.absolutePath}")
    } catch (e: IOException) {
      println("Error loading properties from ${propertiesFile.absolutePath}: ${e.message}")
    }
  } else {
    println("${propertiesFile.absolutePath} not found.")
  }
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.appcompat)
  implementation("androidx.activity:activity-ktx:1.9.0")
  implementation(libs.material)
  testImplementation(libs.junit)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.espresso.core)
  implementation(libs.androidx.constraintlayout)
  implementation(libs.androidx.lifecycle.viewmodel.ktx)
  implementation(libs.androidx.credentials)
  implementation("androidx.credentials:credentials-play-services-auth:1.6.0.beta03")
  implementation("com.google.android.gms:play-services-wallet:19.4.0")
// Optional: for JSON manipulation
  implementation(libs.gson)
}