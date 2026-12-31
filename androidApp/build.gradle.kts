import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose.compiler)
}

android {
    namespace = "com.quranapp.android"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.quranapp.android"
        minSdk = 24
        targetSdk = 36

        versionCode = providers.gradleProperty("quranapp.versionCode").get().toInt()
        versionName = providers.gradleProperty("quranapp.versionName").get()

        resValue("string", "app_name", "QuranApp")
        buildConfigField("boolean", "IS_PLAY_BUILD", "false")

        // Rasterizing vectors during the build is not reproducible.
        vectorDrawables.generatedDensities()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // On-device LFM3 / OCC-RAG via llama.cpp. 32-bit devices still install; local models are just unavailable.
        externalNativeBuild {
            cmake {
                abiFilters("arm64-v8a", "x86_64")
                arguments += listOf(
                    "-DCMAKE_BUILD_TYPE=Release", "-DBUILD_SHARED_LIBS=ON", "-DLLAMA_BUILD_COMMON=ON",
                    "-DLLAMA_BUILD_APP=OFF", "-DLLAMA_BUILD_TESTS=OFF", "-DLLAMA_BUILD_EXAMPLES=OFF",
                    "-DLLAMA_BUILD_TOOLS=OFF", "-DLLAMA_BUILD_SERVER=OFF", "-DLLAMA_OPENSSL=OFF", "-DLLAMA_CURL=OFF",
                    "-DGGML_NATIVE=OFF", "-DGGML_BACKEND_DL=ON", "-DGGML_CPU_ALL_VARIANTS=ON", "-DGGML_LLAMAFILE=OFF",
                )
            }
        }
    }

    ndkVersion = "30.0.14904198"
    externalNativeBuild {
        cmake {
            path("src/main/cpp/CMakeLists.txt")
            version = "3.31.6"
        }
    }
    packaging {
        jniLibs.useLegacyPackaging = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    val keystorePath = System.getenv("QURANAPP_KEYSTORE_FILE")
        ?: (project.findProperty("QURANAPP_KEYSTORE_FILE") as String?)
    val releaseStorePassword = System.getenv("QURANAPP_KEYSTORE_PASSWORD")
        ?: (project.findProperty("QURANAPP_KEYSTORE_PASSWORD") as String?)
    val releaseKeyAlias = System.getenv("QURANAPP_KEY_ALIAS")
        ?: (project.findProperty("QURANAPP_KEY_ALIAS") as String?)
    val releaseKeyPassword = System.getenv("QURANAPP_KEY_PASSWORD")
        ?: (project.findProperty("QURANAPP_KEY_PASSWORD") as String?)

    val keystoreFile = keystorePath?.let { rootProject.file(it) }

    val canSignRelease = keystoreFile != null
            && keystoreFile.exists()
            && !releaseStorePassword.isNullOrBlank()
            && !releaseKeyAlias.isNullOrBlank()
            && !releaseKeyPassword.isNullOrBlank()

    signingConfigs {
        if (canSignRelease) {
            create("release") {
                storeFile = keystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            isMinifyEnabled = false
            isShrinkResources = false

            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"

            resValue("string", "app_name", "QuranApp Debug")

            /* ---------------------------------------------------------------- */
            resValue("string", "cleartextTrafficPermitted", "true")
        }

        release {
            isDebuggable = false

            // Code shrinking, resource shrinking, and R8 optimization.
            // Default Android keep rules (proguard-android-optimize.txt) are included.
            // Obfuscation stays off so GitHub/IzzyOnDroid APKs remain reproducible.
            optimization {
                enable = true
            }

            isShrinkResources = true

            isCrunchPngs = false

            // Commit id in META-INF/version-control-info.textproto, for failed RB diffs.
            vcsInfo.include = true

            if (canSignRelease) {
                signingConfig = signingConfigs.getByName("release")
            }

            proguardFiles("proguard-rules.pro", "proguard-rules-reproducible.pro")

            /* ---------------------------------------------------------------- */
            resValue("string", "cleartextTrafficPermitted", "false")
        }

        // Play Store build: same as release, plus R8 obfuscation for DEX vitals.
        create("play") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            // initWith copies release ProGuard files, including -dontobfuscate.
            setProguardFiles(listOf(file("proguard-rules.pro")))
            buildConfigField("boolean", "IS_PLAY_BUILD", "true")
        }
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            output.outputFileName.set(
                output.versionName.map { versionName ->
                    if (variant.buildType == "play") {
                        "QuranApp-$versionName-play.apk"
                    } else {
                        "QuranApp-$versionName.apk"
                    }
                },
            )
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("com.google.mlkit:genai-prompt:1.0.0")
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.21.0")
    implementation(project(":shared"))
    implementation(libs.multiplatform.markdown.renderer.m3)
    testImplementation("org.json:json:20251224")

    implementation(libs.glance)
    implementation(libs.glance.appwidget)

    coreLibraryDesugaring(libs.desugaring)

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
}
