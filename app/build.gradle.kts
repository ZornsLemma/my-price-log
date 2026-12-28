plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    //alias(libs.plugins.kotlin.parcelize)
    id("kotlin-parcelize")
    id("com.google.devtools.ksp") version "2.2.21-2.0.4"
    id("com.diffplug.spotless") version "8.1.0"
    id("com.google.protobuf") version "0.9.5"
}

spotless {
    kotlin {
        target("**/*.kt")
        // ktfmt() // Google style, no config
        ktfmt().kotlinlangStyle() // 4-space indents
    }
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:4.27.1"
    }
    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                create("java") { option("lite") }
            }
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "app.zornslemma.mypricelog"
    compileSdk = 36

    dependenciesInfo {
        includeInApk = false
    }

    defaultConfig {
        applicationId = "app.zornslemma.mypricelog"
        // minSdk could almost be 24 but because we use VACUUM INTO for the sqlite backup we need
        // minSdk 30 to have a sqlite version supporting it. There are rather faffy workarounds
        // which could perhaps allow lowering this later on, but for now let's just accept this.
        // I've disabled desugaring now we have minSdk 30 by commenting out the relevant lines; if
        // we revert to minSdk 24 later on, these may need re-enabling.
        minSdk = 30
        targetSdk = 36
        versionCode = 9
        versionName = "0.4"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // isDebuggable = true
            isMinifyEnabled = true
            isShrinkResources = true

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // We use the debug key for the release build. This allows us to switch between debug
            // and release builds freely during development. This would *not* be correct for a true
            // public release, but those are performed manually using the Build->Generate Signed...
            // option in Android Studio anyway and need the keystore password to be entered
            // manually.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        // isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        // The pure-Kotlin domain logic under test calls myRequire()/myCheck(), which log via
        // android.util.Log before throwing. Without this, the "not mocked" stub exception would
        // mask the real IllegalArgumentException/IllegalStateException the tests assert on.
        unitTests.isReturnDefaultValues = true
    }

    androidResources {
        generateLocaleConfig = true
    }
}

dependencies {
    // coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.compose.foundation)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.lifecycle.livedata)
    implementation(libs.lifecycle.livedata.ktx)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.runtime.livedata)
    implementation(libs.androidx.runtime.saveable)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.datastore.preferences)
    ksp(libs.room.compiler.ksp)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.datastore.core)
    implementation(libs.google.protobuf.javalite)
    implementation(libs.androidx.appcompat)
}
