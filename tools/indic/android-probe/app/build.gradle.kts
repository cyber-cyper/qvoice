plugins { id("com.android.application") version "9.2.1" }
android {
    namespace = "com.riniso.qvoice.indicprobe"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.riniso.qvoice.indicprobe"
        minSdk = 26
        targetSdk = 36
        versionCode = 1 // Separate disposable research APK; not QVoice's version.
        versionName = "0.1"
        ndk { abiFilters += "arm64-v8a" }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    androidResources { noCompress += listOf("onnx", "f32") }
}
dependencies { implementation("com.microsoft.onnxruntime:onnxruntime-android:1.23.2") }
