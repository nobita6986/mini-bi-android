import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  val envProps = Properties().apply {
    val envFile = rootProject.file(".env")
    if (envFile.isFile) {
      envFile.inputStream().use { stream -> load(stream) }
    }
  }
  val explicitServerUrl = (project.findProperty("MINI_BI_SERVER_URL") as? String)?.trim()?.takeIf { it.isNotEmpty() }
    ?: System.getenv("MINI_BI_SERVER_URL")?.trim()?.takeIf { it.isNotEmpty() }
    ?: envProps.getProperty("MINI_BI_SERVER_URL")?.trim()?.takeIf { it.isNotEmpty() }
  val releaseServerUrl = explicitServerUrl ?: "https://bi.hrpartner.vn"
  val debugServerUrl = explicitServerUrl ?: "https://bi.hrpvietnam.com"
  val explicitPublicJobsUrl = (project.findProperty("MINI_BI_PUBLIC_JOBS_URL") as? String)?.trim()?.takeIf { it.isNotEmpty() }
    ?: System.getenv("MINI_BI_PUBLIC_JOBS_URL")?.trim()?.takeIf { it.isNotEmpty() }
    ?: envProps.getProperty("MINI_BI_PUBLIC_JOBS_URL")?.trim()?.takeIf { it.isNotEmpty() }
  val publicJobsPortalUrl = explicitPublicJobsUrl ?: "https://hrpartner.vn"
  val releaseAppName = "HRP BI"
  val debugAppName = if (debugServerUrl.contains("x-ai.click", ignoreCase = true)) {
    "HRP BI UAT"
  } else {
    "HRP BI"
  }

  defaultConfig {
    applicationId = "vn.hrpartner.bi"
    minSdk = 24
    targetSdk = 36
    versionCode = 77
    versionName = "1.0.1.28122026"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    manifestPlaceholders["appName"] = releaseAppName
    buildConfigField("String", "DEFAULT_SERVER_URL", "\"$releaseServerUrl\"")
    buildConfigField("String", "PUBLIC_JOBS_PORTAL_URL", "\"$publicJobsPortalUrl\"")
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
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      ndk {
        debugSymbolLevel = "FULL"
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      manifestPlaceholders["appName"] = releaseAppName
      buildConfigField("String", "DEFAULT_SERVER_URL", "\"$releaseServerUrl\"")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      manifestPlaceholders["appName"] = debugAppName
      buildConfigField("String", "DEFAULT_SERVER_URL", "\"$debugServerUrl\"")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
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
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all { testTask ->
        testTask.systemProperty(
          "robolectric.dependency.repo.url",
          "https://maven-central.storage-download.googleapis.com/maven2"
        )
        testTask.testLogging {
          events("failed")
          exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
          showExceptions = true
          showCauses = true
          showStackTraces = true
        }
      }
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Ensure pre-stripped third-party JNI libraries (ML Kit, CameraX, DataStore, Compose Graphics)
// still emit valid ELF debug metadata (.so.dbg with matching GNU Build ID) so Google Play Console
// receives complete BUNDLE-METADATA/com.android.tools.build.debugsymbols entries.
val configuredSdkDirPath: String? = Properties().apply {
  val localProps = rootProject.file("local.properties")
  if (localProps.isFile) {
    localProps.inputStream().use { load(it) }
  }
}.getProperty("sdk.dir") ?: System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")

tasks.matching { it.name == "extractReleaseNativeDebugMetadata" }.configureEach {
  val sdkDirSnapshot = configuredSdkDirPath
  val mergedNativeLibsDirProvider = layout.buildDirectory
    .dir("intermediates/merged_native_libs/release/mergeReleaseNativeLibs/out/lib")
  val metadataOutDirProvider = layout.buildDirectory
    .dir("intermediates/native_debug_metadata/release/extractReleaseNativeDebugMetadata/out")
  doLast {
    val mergedNativeLibsDir = mergedNativeLibsDirProvider.get().asFile
    val metadataOutDir = metadataOutDirProvider.get().asFile
    if (!mergedNativeLibsDir.isDirectory) return@doLast

    val ndkRoot = sdkDirSnapshot?.let { File(it, "ndk") }
    val objcopyExe = ndkRoot
      ?.listFiles()
      ?.filter { it.isDirectory }
      ?.sortedByDescending { it.name }
      ?.firstNotNullOfOrNull { ndkVerDir ->
        val prebuiltRoot = File(ndkVerDir, "toolchains/llvm/prebuilt")
        prebuiltRoot.listFiles()?.firstNotNullOfOrNull { hostDir ->
          listOf("llvm-objcopy.exe", "llvm-objcopy")
            .map { File(hostDir, "bin/$it") }
            .firstOrNull { it.isFile }
        }
      } ?: return@doLast

    mergedNativeLibsDir.walkTopDown()
      .filter { it.isFile && it.extension.equals("so", ignoreCase = true) }
      .forEach { soFile ->
        val abi = soFile.parentFile.name
        val outAbiDir = File(metadataOutDir, abi).apply { mkdirs() }
        val dbgFile = File(outAbiDir, "${soFile.name}.dbg")
        val symFile = File(outAbiDir, "${soFile.name}.sym")
        if (!dbgFile.exists() && !symFile.exists()) {
          val proc = ProcessBuilder(
            objcopyExe.absolutePath,
            "--only-keep-debug",
            soFile.absolutePath,
            dbgFile.absolutePath
          ).redirectErrorStream(true).start()
          proc.inputStream.bufferedReader().readText()
          if (proc.waitFor() != 0 || !dbgFile.isFile) {
            soFile.copyTo(dbgFile, overwrite = true)
          }
        }
      }
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  constraints {
    implementation(libs.androidx.fragment) {
      because("Upgrade transitive androidx.fragment:1.1.0 from play-services-basement to satisfy Google Play SDK Index (1.2.1+)")
    }
  }
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.messaging)
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.browser)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.coil.compose)
  implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  implementation(libs.play.services.location)
  implementation(libs.retrofit)
  implementation(libs.zxing.core)
  implementation(libs.mlkit.barcode.scanning)
  implementation(libs.play.services.mlkit.text.recognition)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.mockwebserver)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}
