plugins { id("com.android.application"); kotlin("android") }
android {
    namespace = "edu.hitsz.aircraftwar"
    compileSdk = 35
    defaultConfig {
        applicationId = "edu.hitsz.aircraftwar"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isIncludeAndroidResources = true }
    // 演示签名仅用于本地练习；正式发布用自己的密钥。
    buildTypes { getByName("release") { signingConfig = signingConfigs.getByName("debug") } }
}
dependencies {
    implementation(project(":core"))
    implementation(project(":network"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
