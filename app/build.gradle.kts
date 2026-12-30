plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.sololeveling"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.sololeveling"
        minSdk = 26
        targetSdk = 34
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
}

// Separate immutable packs from Kotlin sources. Loose resources still work in src/main/res.
val gameArt = tasks.register<Sync>("unpackGameArt") {
    val packs = rootProject.fileTree("art") { include("graphics-*.zip") }
    for (pack in packs.files.sortedBy { it.name }) {
        from(zipTree(pack)) {
            include("drawable-nodpi/*.webp", "drawable-nodpi/*.png")
        }
    }
    duplicatesStrategy = DuplicatesStrategy.FAIL
    into(layout.buildDirectory.dir("generated/gameArt/res"))
}
android.sourceSets.getByName("main").res.srcDir(gameArt)
tasks.named("preBuild").configure { dependsOn(gameArt) }
