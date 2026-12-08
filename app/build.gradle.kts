plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.kadan.systemdown"
    compileSdk = 35
    defaultConfig { applicationId = "com.kadan.systemdown"; minSdk = 24; targetSdk = 35; versionCode = 1; versionName = "1.0" }
    defaultConfig.testInstrumentationRunner = "com.kadan.systemdown.ShiftQaRunner"
    if (providers.gradleProperty("qa").isPresent) buildTypes.getByName("debug").applicationIdSuffix = ".qa"
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}

dependencies { implementation("androidx.fragment:fragment:1.8.6") }

