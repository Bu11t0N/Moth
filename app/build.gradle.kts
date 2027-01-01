plugins { id("com.android.application"); kotlin("android"); kotlin("plugin.compose") }
val versionSuffix = (project.findProperty("versionSuffix") as String?)?.trim().orEmpty()
require(versionSuffix.matches(Regex("[A-Za-z0-9.-]*"))) { "versionSuffix: letters, digits, . and - only" }
android {
    namespace = "org.mothvpn.android"
    compileSdk = 36
    defaultConfig { applicationId = "org.mothvpn.android"; minSdk = 26; targetSdk = 34; versionCode = 117; versionName = "1.0.5${versionSuffix.ifEmpty { "-beta.3" }}"; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
        // versionCode: every build that can be offered as an update must exceed the previous one (0.4.7 beta.1 = 17, beta.2 = 18, beta.3 = 19, beta.4 = 20, beta.5 = 21, beta.6 = 22, stable 0.4.7 = 23, 0.5.0 beta.1 = 24, beta.2 = 25, beta.3 = 26, beta.4 = 27, beta.5 = 28, stable 0.5.0 = 29, 0.5.1 beta.1 = 30, 0.5.1 beta.2 = 31, beta.3 = 32, beta.4 = 33, stable 0.5.1 = 34, 0.5.2 (licenses) = 35, 0.5.2 beta.1 = 36, stable 0.5.2 = 37, 0.5.3 beta.1 = 38, 0.5.3 beta.2 = 39, stable 0.5.3 = 40, 0.5.4 beta.1 = 41, beta.2 = 42, 0.6.0 beta.1 = 43, beta.2 = 44, stable 0.6.0 = 45, 0.6.1 beta.1 = 46, beta.2 = 47, stable 0.6.1 = 48, 0.6.2 beta.1 = 49, stable 0.6.2 = 50, stable 0.6.3 = 51, stable 0.6.4 = 52, stable 0.6.5 = 53, 0.7.0 beta.1 = 54, beta.2 = 55, beta.3 = 56, beta.4 = 57, beta.5 = 58, beta.6 = 59, beta.7 = 60, beta.8 = 61, stable 0.7.0 = 62, 0.7.1 beta.1 = 63, beta.2 = 64, beta.3 = 65, stable 0.7.1 = 66, 0.7.2 beta.1 = 67, stable 0.7.2 = 68, 0.7.3 beta.1 = 69, stable 0.7.3 = 70, 0.7.4 beta.1 = 71, stable 0.7.4 = 72, 0.8.0 beta.1 = 73 (abandoned), stable 0.7.5 = 74, 0.7.6 beta.1 = 75, stable 0.7.6 = 76, 0.8.0 beta.1 = 77, 0.8.0 beta.2 = 78, beta.3 = 79, beta.4 = 80, beta.5 = 81, beta.6 = 82, beta.7 = 83, beta.8 = 84, beta.9 = 85, beta.10 = 86, beta.11 = 87, beta.12 = 88, stable 0.8.0 = 89, 1.0.0 beta.1 = 90, beta.2 = 91, beta.3 = 92, beta.4 = 93, beta.5 = 94, beta.6 = 95, beta.7 = 96, beta.8 = 97, beta.9 = 98, beta.10 = 99, stable 1.0.0 = 100, 1.0.1 beta.1 = 101, beta.2 = 102, stable 1.0.1 = 103, 1.0.2 beta.1 = 104, beta.2 = 105, beta.3 = 106, stable 1.0.2 = 107, 1.0.3 beta.1 = 108, beta.2 = 109, stable 1.0.3 = 110, 1.0.4 beta.1 = 111, beta.2 = 112, beta.3 = 113, stable 1.0.4 = 114, 1.0.5 beta.1 = 115, beta.2 = 116, beta.3 = 117).
        // Test builds: -PversionSuffix=-beta.1 gives 1.0.4-beta.1; the default is 1.0.5-beta.2.
    buildTypes {
        getByName("release") {
            signingConfig = if (providers.gradleProperty("unsignedValidation").orNull == "true") null else signingConfigs.create("mothRelease") {
                storeFile = file(System.getenv("MOTH_KEYSTORE_FILE") ?: "../moth-release.p12")
                storePassword = System.getenv("MOTH_KEYSTORE_PASSWORD")
                keyAlias = "moth"
                keyPassword = System.getenv("MOTH_KEYSTORE_PASSWORD")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    splits { abi { isEnable = true; reset(); include("arm64-v8a", "armeabi-v7a", "x86_64", "x86"); isUniversalApk = false } }
    bundle { language { enableSplit = false } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true; buildConfig = true }
    sourceSets.getByName("main").assets.srcDir("../licenses")
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"; jniLibs.useLegacyPackaging = true }
}
dependencies {
    implementation(project(":core")) { exclude(group = "org.json", module = "json") }
    implementation(files("../libbox.aar"))
    implementation(platform("androidx.compose:compose-bom:2026.06.01"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0") { isTransitive = false }
    implementation("com.google.zxing:core:3.5.4")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.4.0")
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
