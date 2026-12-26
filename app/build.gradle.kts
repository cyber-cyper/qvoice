plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// ---------------------------------------------------------------------------
// GPL-3.0 guard. The sherpa-onnx native library compiles in espeak-ng
// (GPL-3.0-or-later), so a distributed QVoice binary is a GPL combined work
// and must point users at its complete source. Refuse to produce a release
// artifact until gradle.properties names that source repository. Debug
// builds (and Android Studio sync) are unaffected.
// ---------------------------------------------------------------------------
val sourceUrl: String = providers.gradleProperty("qvoice.sourceUrl").orNull?.trim().orEmpty()
val buildingRelease = gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }
if (buildingRelease && sourceUrl.isEmpty()) {
    throw GradleException(
        "qvoice.sourceUrl is empty in gradle.properties. Publish the QVoice source " +
            "(e.g. a public GitHub repo) and set its URL before building a release: " +
            "the app bundles GPL-3.0 code (espeak-ng) and must offer its source.",
    )
}

// ---------------------------------------------------------------------------
// Binary files are kept out of the source, zip and git alike (~110 MB that
// comes from its publishers and rarely changes); tools/get-binaries.ps1
// fetches them and checks each one's SHA-256. Fail with a clear message
// instead of a cryptic "could not resolve", a missing-asset crash at
// runtime, or a bloated APK.
// ---------------------------------------------------------------------------
val builtInVoice = "src/main/assets/bundled/kitten-nano-en"
// Path -> exact size in bytes (null: any size, for files the script checks
// by other means, and text files whose line endings a copy may change).
val requiredBinaries: Map<String, Long?> = mapOf(
    "libs/sherpa-onnx-1.13.8.aar" to null,
    "src/main/assets/bundled/espeak-ng-data.zip" to null,
    // The built-in voice, read straight from the APK since 1.0.0. Put there by
    // tools/get-binaries.ps1, which checks every file's SHA-256. The
    // sizes catch a truncated copy: sherpa-onnx has no error handling when it
    // reads from the APK, so a damaged model would crash the app, not fail.
    "$builtInVoice/model.fp32.onnx" to 56_768_002L,
    "$builtInVoice/voices.bin" to 3_276_800L,
    "$builtInVoice/tokens.txt" to null,
    "$builtInVoice/LICENSE" to null,
    // ONNX Runtime's Java layer, for voices sherpa-onnx doesn't run (D-062).
    "libs/onnxruntime-java-1.28.2.jar" to 121_358L,
    "src/main/jniLibs/arm64-v8a/libonnxruntime4j_jni.so" to 116_544L,
    "src/main/jniLibs/armeabi-v7a/libonnxruntime4j_jni.so" to 83_844L,
    "src/main/jniLibs/x86_64/libonnxruntime4j_jni.so" to 102_848L,
)
val badBinaries = requiredBinaries.filter { (path, size) ->
    val f = file(path)
    !f.isFile || (size != null && f.length() != size)
}.keys
// Zips of the built-in voice from earlier slices: the build would pack them
// into the APK unused (55 MB). The script deletes them.
val obsoleteBinaries = listOf(
    "src/main/assets/bundled/kitten-nano-en-v0_8-fp32.zip",
    "src/main/assets/bundled/kitten-nano-en-v0_8-int8.zip",
).filter { file(it).exists() }
if (badBinaries.isNotEmpty() || obsoleteBinaries.isNotEmpty()) {
    throw GradleException(
        buildString {
            if (badBinaries.isNotEmpty()) append("Missing or damaged binary file(s) under app/: $badBinaries. ")
            if (obsoleteBinaries.isNotEmpty()) append("Obsolete file(s) under app/ that would bloat the APK: $obsoleteBinaries. ")
            append("See README.md, section 'Binary files'. To put them all in place, run from the project folder: ")
            append("powershell -ExecutionPolicy Bypass -File tools\\get-binaries.ps1")
        },
    )
}

android {
    namespace = "com.riniso.qvoice"
    compileSdk = 36
    // For libqvoice-espeak.so (app/src/main/cpp, the Basic voices, D-070):
    // AGP 9.2's own default NDK, pinned so every machine builds the same code
    // (and, from r28 on, 16 KB-aligned, which Play requires). The plugin
    // installs this NDK and CMake on the first build if they are missing.
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "com.riniso.qvoice"
        minSdk = 26
        targetSdk = 36
        // One more for every upload to Play, on the owner's go-ahead (D-037):
        // Play refuses a code it has seen. 1 = 1.0.0, the first upload (closed
        // testing, 6 Oct 2026, built from slice 20). 2 (1.0.1) may or may not
        // have been uploaded, so the next release takes 3: Play only needs
        // the number to go up, and a skipped number is harmless. 3 = 1.1.0
        // (18 Dec 2026), 4 = 1.1.1 (the Kokoro hotfix, branch hotfix-1.1.1),
        // 5 = 1.2.0 (24 Dec 2026), 6 = 1.3.0 (more languages, prepared 26 Dec 2026), released inside 7
        // = 1.4.0 (language recognition, uploaded 26 Dec 2026), so this is 8.
        // It also keeps a debug build of
        // this branch installable over the 1.1.1 one (Android refuses a lower
        // code: INSTALL_FAILED_VERSION_DOWNGRADE).
        versionCode = 8
        // What Play and the About screen show; its last number goes up with
        // every upload, so testers and feedback emails tell builds apart.
        // 1.1.0, not 1.0.2: slices 21-33 are a major update (reader, Quick
        // Settings tile, voice search, previews, safer installs).
        // Debug builds add the slice (buildTypes.debug below).
        // 1.2.0: pronunciation, Save as audio, more languages (slices 37-42).
        // 1.3.0: natural voices for 21 more languages (slice 65).
        // 1.4.0: the reader recognises a text's language (slice 67).
        // 1.5.0: fast voices for 19 languages, natural ones for 6 more (slice 68).
        versionName = "1.5.0"

        buildConfigField("String", "SOURCE_CODE_URL", "\"$sourceUrl\"")

        // 32-bit x86 is dropped on purpose: it only exists on very old
        // emulators and costs ~31 MB of native code per universal APK.
        // x86_64 stays so the app still runs on current emulators/Chromebooks.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
    }

    buildTypes {
        debug {
            // Which development slice a test build is ("1.1.0-slice33");
            // release builds show the versionName alone.
            versionNameSuffix = "-slice68"
            // Voice families still on trial (Indic Tiny Tamil, roadmap R4-R6):
            // listed in debug builds only (D-063).
            buildConfigField("boolean", "EXPERIMENTAL_VOICES", "true")
            // A separate app (com.riniso.qvoice.debug, "QVoice debug"), so test
            // builds install next to the version from Google Play instead of
            // clashing with it: different signing keys can't update each other,
            // and swapping would mean uninstalling, which deletes downloaded
            // voices every time. Its own copy of the launcher shortcuts names
            // this package (src/debug/res/xml/shortcuts.xml).
            applicationIdSuffix = ".debug"
        }
        release {
            buildConfigField("boolean", "EXPERIMENTAL_VOICES", "false")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        // The release build for the owner's phone checks (slice 60): shrunk by
        // R8 and not debuggable, exactly like the upload to Play, but signed
        // with the debug key and named like the debug app, so it installs over
        // "QVoice debug" and keeps its downloaded voices. Problems only R8 or
        // a release build has (a class native code looks up by name) then show
        // before Play. Never upload it: Play wouldn't take its package name.
        create("releaseCheck") {
            initWith(getByName("release"))
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-slice68-release"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }

    // The debug app's name, engine label and shortcuts, which name its package.
    sourceSets.getByName("releaseCheck").res.directories.add("src/debug/res")

    compileOptions {
        // Built-in Kotlin takes its JVM target from targetCompatibility.
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        // Stored in the APK as they are, not deflated:
        // - .onnx, .bin: the built-in voice's model and speaker table, which
        //   sherpa-onnx reads from the APK at every load. Stored, they are
        //   copied straight out of the memory-mapped APK; deflated, each load
        //   would first inflate them in full (57 MB more memory, and a delay
        //   before the first word). Costs 5 MB of APK size (fp32 weights barely
        //   compress) and nothing in download size (Play compresses downloads).
        // - .zip: the eSpeak NG data, already compressed.
        // AGP applies the same list to app bundles.
        noCompress += listOf("onnx", "bin", "zip")
    }

    packaging {
        jniLibs {
            // The sherpa-onnx AAR carries its C and C++ API libraries too.
            // Only libsherpa-onnx-jni.so is loaded (System.loadLibrary in
            // OfflineTts), and it links nothing but libonnxruntime.so
            // (checked with readelf). Dropping them saves ~4.9 MB per ABI.
            excludes += setOf("**/libsherpa-onnx-c-api.so", "**/libsherpa-onnx-cxx-api.so")
        }
        resources {
            // Commons Compress, IO, Lang and Codec each carry a Java 9 module
            // descriptor at this path; four copies collide when the APK's Java
            // resources are merged, and ART never reads them.
            excludes += "META-INF/versions/9/module-info.class"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
}

dependencies {
    // sherpa-onnx 1.13.8 (Apache-2.0; statically contains espeak-ng GPL-3.0
    // and ONNX Runtime MIT). Vendored because it is not on Maven Central.
    // Upstream: https://github.com/k2-fsa/sherpa-onnx/releases/tag/v1.13.8
    // sha256 633c24321e06b1fe79feafa03ea16cbc0f8a286641e2da3559bac91bdb13bd96
    implementation(files("libs/sherpa-onnx-1.13.8.aar"))
    // ONNX Runtime's Java API (D-062). Its native core is the sherpa-onnx
    // AAR's libonnxruntime.so (byte-identical to this release's); only the
    // JNI library comes with it, from src/main/jniLibs.
    implementation(files("libs/onnxruntime-java-1.28.2.jar"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.commons.compress)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    // android.jar's org.json is a stub on the JVM; tests need the real one.
    testImplementation(libs.org.json)
}
