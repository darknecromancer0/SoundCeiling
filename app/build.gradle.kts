plugins { id("com.android.application") }
android { namespace="dev.soundceiling.app"; compileSdk=35
 defaultConfig {
  applicationId="dev.soundceiling.app"; minSdk=29; targetSdk=35; versionCode=49; versionName="0.11.9"
  testInstrumentationRunner="androidx.test.runner.AndroidJUnitRunner"
 }
 buildFeatures { buildConfig = true }
 sourceSets.getByName("test").java.srcDir(rootProject.file("tests/metronome"))
 signingConfigs {
  create("soundCeilingDev") {
   storeFile = rootProject.file("ci/soundceiling-dev.keystore")
   storePassword = "soundceiling-dev-only"
   keyAlias = "soundceiling-dev"
   keyPassword = "soundceiling-dev-only"
  }
 }
 buildTypes {
  getByName("debug") { signingConfig = signingConfigs.getByName("soundCeilingDev") }
  release { isMinifyEnabled=false; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"),"proguard-rules.pro") }
 }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
}

dependencies {
 implementation("androidx.core:core:1.16.0")
 testImplementation("junit:junit:4.13.2")
 androidTestImplementation("androidx.test:runner:1.6.2")
 androidTestImplementation("junit:junit:4.13.2")
}
