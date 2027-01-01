import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.BuiltArtifactsLoader
import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.File
import java.util.Base64
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.aetherclash.vqrkzm"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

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
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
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
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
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
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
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
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  // androidTestImplementation(platform(libs.androidx.compose.bom))
  // androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  // androidTestImplementation(libs.androidx.espresso.core)
  // androidTestImplementation(libs.androidx.junit)
  // androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

@DisableCachingByDefault(because = "Decodes root debug.keystore locally only when absent")
abstract class DecodeDebugKeystoreTask : DefaultTask() {
  @get:Optional
  @get:InputFile
  @get:PathSensitive(PathSensitivity.NONE)
  abstract val encodedKeystore: RegularFileProperty

  @get:OutputFile
  abstract val decodedKeystore: RegularFileProperty

  @TaskAction
  fun decode() {
    val output = decodedKeystore.get().asFile
    if (output.exists()) return
    val input = encodedKeystore.orNull?.asFile ?: return
    if (!input.isFile) return
    val bytes = Base64.getMimeDecoder().decode(input.readBytes())
    output.parentFile?.mkdirs()
    output.writeBytes(bytes)
  }
}

val decodeDebugKeystore = tasks.register<DecodeDebugKeystoreTask>("decodeDebugKeystore") {
  group = "build setup"
  description = "Decodes root debug.keystore.base64 into debug.keystore when absent."
  encodedKeystore.set(layout.projectDirectory.file("../debug.keystore.base64"))
  decodedKeystore.set(layout.projectDirectory.file("../debug.keystore"))
  onlyIf("debug.keystore is absent and debug.keystore.base64 exists") { task ->
    val decodeTask = task as DecodeDebugKeystoreTask
    val outputMissing = !decodeTask.decodedKeystore.get().asFile.exists()
    val inputPresent = decodeTask.encodedKeystore.orNull?.asFile?.isFile == true
    outputMissing && inputPresent
  }
}

tasks.matching {
  it.name in setOf(
    "preDebugBuild",
    "validateSigningDebug",
    "packageDebug",
    "validateSigningDebugAndroidTest",
    "packageDebugAndroidTest"
  )
}.configureEach {
  dependsOn(decodeDebugKeystore)
}

@DisableCachingByDefault(because = "Copies built APK into root 'use this app' folder")
abstract class CopyApkToUseThisAppTask : DefaultTask() {
  @get:InputDirectory
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val apkFolder: DirectoryProperty

  @get:Internal
  abstract val builtArtifactsLoader: Property<BuiltArtifactsLoader>

  @get:Input
  abstract val variantName: Property<String>

  @get:OutputFile
  abstract val outputApk: RegularFileProperty

  @TaskAction
  fun copyApk() {
    val builtArtifacts = builtArtifactsLoader.get().load(apkFolder.get())
      ?: throw GradleException("No APK metadata found in ${apkFolder.get().asFile.absolutePath}")
    val artifacts = builtArtifacts.elements
    if (artifacts.isEmpty()) {
      throw GradleException("No APK artifacts found for variant '${variantName.get()}'")
    }
    val targetFile = outputApk.get().asFile
    targetFile.parentFile?.mkdirs()
    val sourceFile = File(artifacts.first().outputFile)
    sourceFile.copyTo(targetFile, overwrite = true)
    logger.lifecycle("Copied ${variantName.get()} APK to ${targetFile.absolutePath} (${targetFile.length()} bytes)")
  }
}

androidComponents {
  onVariants { variant ->
    val capName = variant.name.replaceFirstChar { it.uppercaseChar() }
    val copyTask = tasks.register<CopyApkToUseThisAppTask>("copy${capName}ApkToUseThisApp") {
      group = "build"
      description = "Copies the generated ${variant.name} APK into the root 'use this app' directory."
      apkFolder.set(variant.artifacts.get(SingleArtifact.APK))
      builtArtifactsLoader.set(variant.artifacts.getBuiltArtifactsLoader())
      variantName.set(variant.name)
      outputApk.set(rootProject.layout.projectDirectory.file("use this app/Aether-Clash-${variant.name}.apk"))
    }
    tasks.matching { it.name == "assemble$capName" }.configureEach {
      finalizedBy(copyTask)
    }
  }
}
