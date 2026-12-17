plugins {
 alias(libs.plugins.android.application)
 alias(libs.plugins.kotlin.android)
 alias(libs.plugins.kotlin.compose)
 alias(libs.plugins.hilt)
 alias(libs.plugins.ksp)
}
android {
 namespace="com.bootscreen.debtnote"
 compileSdk=36
 defaultConfig {
  applicationId="com.bootscreen.debtnote"
  minSdk=26
  targetSdk=36
  versionCode=1
  versionName="0.2.0"
  testInstrumentationRunner="androidx.test.runner.AndroidJUnitRunner"
 }
 buildTypes {
  debug { applicationIdSuffix=".debug" }
  release {
   isMinifyEnabled=true
   proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"),"proguard-rules.pro")
  }
 }
 compileOptions {
  sourceCompatibility=JavaVersion.VERSION_17
  targetCompatibility=JavaVersion.VERSION_17
  isCoreLibraryDesugaringEnabled=true
 }
 kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 } }
 buildFeatures {
  compose = true
  buildConfig = true
 }
 packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}
dependencies {
 implementation(platform(libs.androidx.compose.bom))
 implementation(libs.androidx.core.ktx)
 implementation(libs.androidx.core.splashscreen)
 implementation(libs.androidx.biometric)
 implementation(libs.androidx.activity.compose)
 implementation(libs.androidx.lifecycle.runtime.ktx)
 implementation(libs.androidx.lifecycle.runtime.compose)
 implementation(libs.androidx.compose.ui)
 implementation(libs.androidx.compose.ui.tooling.preview)
 implementation(libs.androidx.compose.material3)
 implementation(libs.androidx.compose.material.icons)
 implementation(libs.androidx.navigation.compose)
 implementation(libs.androidx.hilt.navigation.compose)
 implementation(libs.androidx.room.runtime)
 implementation(libs.androidx.room.ktx)
 implementation(libs.androidx.sqlite.ktx)
 implementation(libs.sqlcipher.android)
 implementation(libs.androidx.datastore.preferences)
 implementation(libs.kotlinx.coroutines.android)
 implementation(libs.kotlinx.datetime)
 implementation(libs.hilt.android)
 ksp(libs.androidx.room.compiler)
 ksp(libs.hilt.compiler)
 coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
 debugImplementation(libs.androidx.compose.ui.tooling)
 debugImplementation(libs.androidx.compose.ui.test.manifest)
 testImplementation(libs.junit)
 androidTestImplementation(platform(libs.androidx.compose.bom))
 androidTestImplementation(libs.androidx.junit)
 androidTestImplementation(libs.androidx.compose.ui.test.junit4)
 androidTestImplementation(libs.espresso.core)
}

tasks.register("verifyNoNetworkPermissions") {
    dependsOn("processDebugMainManifest")
    doLast {
        val mergedManifests = fileTree(layout.buildDirectory.dir("intermediates/merged_manifest/debug"))
            .matching { include("**/AndroidManifest.xml") }.files
        check(mergedManifests.size == 1) { "Could not locate the merged debug manifest for the privacy check." }
        val manifestText = mergedManifests.single().readText()
        val forbidden = listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE")
        val found = forbidden.filter { it in manifestText }
        logger.lifecycle("Merged manifest network-permission scan: ${found.joinToString().ifEmpty { "none" }}")
        check(found.isEmpty()) {
            "Privacy violation: network permission(s) present: ${found.joinToString()}"
        }
    }
}
