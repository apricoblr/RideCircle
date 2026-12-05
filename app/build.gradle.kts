import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.zip.ZipFile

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

  defaultConfig {
    applicationId = "com.aistudio.ridecircle.kxvqpm"
    minSdk = 24
    targetSdk = 36
    versionCode = 57
    versionName = "2.4.20"

    ndk {
      abiFilters += listOf("arm64-v8a", "x86_64")
    }

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      isMinifyEnabled = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
  packaging {
    dex {
      useLegacyPackaging = true
    }
    jniLibs {
      useLegacyPackaging = true
    }
    resources {
      excludes += setOf(
        "/META-INF/{AL2.0,LGPL2.1}",
        "/META-INF/INDEX.LIST",
        "/META-INF/DEPENDENCIES",
        "DebugProbesKt.bin"
      )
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
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.mlkit.barcode.scanning)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  // implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  // debugImplementation(libs.androidx.compose.ui.test.manifest)
  // debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

abstract class CopyArtifactToRootTask : DefaultTask() {
  @get:Optional
  @get:InputDirectory
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val artifactInputDir: DirectoryProperty

  @get:Input
  abstract val variantSuffix: Property<String>

  @get:Input
  abstract val fileExtension: Property<String>

  @get:OutputFile
  abstract val outputArtifactFile: RegularFileProperty

  @TaskAction
  fun copyArtifact() {
    val inputDir = artifactInputDir.orNull?.asFile ?: return
    if (!inputDir.exists()) return
    val ext = fileExtension.get()
    val artifactFile =
      inputDir
        .listFiles()
        ?.firstOrNull { it.isFile && it.extension.equals(ext, ignoreCase = true) }
        ?: return
    val targetFile = outputArtifactFile.get().asFile
    val rootFolder = targetFile.parentFile
    val suffix = "-${variantSuffix.get()}.$ext"
    rootFolder?.listFiles()?.forEach { existing ->
      if (
        existing.isFile &&
        existing != targetFile &&
        (existing.name == "app$suffix" ||
          (existing.name.startsWith("RideCircle-v") && existing.name.endsWith(suffix)))
      ) {
        existing.delete()
      }
    }
    artifactFile.copyTo(targetFile, overwrite = true)
    val buckets = linkedMapOf("dex" to 0L, "lib" to 0L, "res" to 0L, "other" to 0L)
    ZipFile(targetFile).use { zip ->
      zip.entries().asSequence().forEach { entry ->
        val sz = entry.compressedSize.coerceAtLeast(0L)
        val key = when {
          entry.name.endsWith(".dex") -> "dex"
          entry.name.startsWith("lib/") -> "lib"
          entry.name.startsWith("res/") -> "res"
          else -> "other"
        }
        buckets[key] = (buckets[key] ?: 0L) + sz
      }
    }
    val summary = buckets.entries.joinToString(", ") { (k, v) -> "$k=${"%.2f".format(v / (1024.0 * 1024.0))}MB" }
    logger.lifecycle(
      "Copied ${targetFile.name} to root folder (${"%.2f".format(targetFile.length() / (1024.0 * 1024.0))} MB) [$summary]"
    )
  }
}

val appVersionName = android.defaultConfig.versionName ?: "1.0.0"
val appVersionCode = android.defaultConfig.versionCode ?: 1

val copyDebugApkToRoot =
  tasks.register<CopyArtifactToRootTask>("copyDebugApkToRoot") {
    artifactInputDir.set(layout.buildDirectory.dir("outputs/apk/debug"))
    variantSuffix.set("debug")
    fileExtension.set("apk")
    outputArtifactFile.set(
      rootProject.layout.projectDirectory.file(
        "RideCircle-v${appVersionName}-build${appVersionCode}-debug.apk"
      )
    )
  }

val copyReleaseApkToRoot =
  tasks.register<CopyArtifactToRootTask>("copyReleaseApkToRoot") {
    artifactInputDir.set(layout.buildDirectory.dir("outputs/apk/release"))
    variantSuffix.set("release")
    fileExtension.set("apk")
    outputArtifactFile.set(
      rootProject.layout.projectDirectory.file(
        "RideCircle-v${appVersionName}-build${appVersionCode}-release.apk"
      )
    )
  }

val copyReleaseAabToRoot =
  tasks.register<CopyArtifactToRootTask>("copyReleaseAabToRoot") {
    artifactInputDir.set(layout.buildDirectory.dir("outputs/bundle/release"))
    variantSuffix.set("release")
    fileExtension.set("aab")
    outputArtifactFile.set(
      rootProject.layout.projectDirectory.file(
        "RideCircle-v${appVersionName}-build${appVersionCode}-release.aab"
      )
    )
  }

val releaseKeystorePath =
  providers.environmentVariable("KEYSTORE_PATH").orElse("${rootDir}/my-upload-key.jks")
val hasReleaseSigning =
  file(releaseKeystorePath.get()).exists() &&
    !providers.environmentVariable("STORE_PASSWORD").orNull.isNullOrBlank() &&
    !providers.environmentVariable("KEY_PASSWORD").orNull.isNullOrBlank()

tasks.matching { it.name == "packageDebug" || it.name == "assembleDebug" }.configureEach {
  finalizedBy(copyDebugApkToRoot)
}

if (hasReleaseSigning) {
  tasks.matching { it.name == "assembleDebug" }.configureEach {
    finalizedBy("assembleRelease")
  }
}

tasks.matching { it.name == "packageRelease" || it.name == "assembleRelease" }.configureEach {
  finalizedBy(copyReleaseApkToRoot)
}

tasks.matching { it.name == "bundleRelease" }.configureEach {
  finalizedBy(copyReleaseAabToRoot)
}
